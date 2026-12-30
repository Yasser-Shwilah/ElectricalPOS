using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Net;
using System.Security.Claims;
using System.Text;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize]
public sealed class SalesController(PosDbContext db) : ControllerBase
{
    [HttpGet]
    public async Task<ActionResult<List<SaleSummaryDto>>> GetSales([FromQuery] int take = 50)
    {
        var count = Math.Clamp(take, 1, 200);
        var list = await db.Sales.AsNoTracking()
            .Include(s => s.SaleItems)
            .ThenInclude(si => si.Product)
            .OrderByDescending(s => s.Date)
            .Take(count)
            .Select(s => new SaleSummaryDto(
                s.Id,
                s.InvoiceNumber,
                s.Date,
                s.TotalAmount,
                s.Discount,
                s.Profit,
                s.InvoiceCurrency,
                s.ExchangeRateAtSale,
                s.OriginalSYPTotal,
                s.CustomerName,
                s.CustomerPhone,
                s.SaleItems.Count,
                s.SaleItems.Select(i => new SaleItemDto(
                    i.ProductId,
                    i.Product.Name,
                    i.Quantity,
                    i.UnitPrice,
                    i.TotalPrice,
                    i.DiscountAmount,
                    i.OriginalSYPUnitPrice,
                    i.OriginalSYPTotalPrice,
                    i.OriginalSYPDiscountAmount)).ToList()))
            .ToListAsync();

        return Ok(list);
    }

    [HttpPost]
    public async Task<ActionResult<SaleSummaryDto>> CreateSale([FromBody] CreateSaleRequest request)
    {
        if (request.Items == null || request.Items.Count == 0)
            return BadRequest(new { message = "السلة فارغة — أضف منتجاً واحداً على الأقل" });

        var userId = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var uid) ? uid : 0;
        if (userId <= 0)
            return Unauthorized(new { message = "تعذر تحديد المستخدم الحالي" });

        var isSyp = string.Equals(request.InvoiceCurrency, "SYP", StringComparison.OrdinalIgnoreCase);
        var activeRate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync();

        if (isSyp && activeRate <= 0)
            return BadRequest(new { message = "يجب تحديد سعر الصرف أولاً قبل إصدار فاتورة بالليرة السورية" });

        await using var transaction = await db.Database.BeginTransactionAsync();

        var productIds = request.Items.Select(i => i.ProductId).Distinct().ToList();
        var products = await db.Products.Where(p => productIds.Contains(p.Id)).ToDictionaryAsync(p => p.Id);

        decimal subtotalUsd = 0m;
        decimal subtotalSyp = 0m;
        decimal itemsDiscountUsd = 0m;
        decimal itemsDiscountSyp = 0m;
        decimal totalCostUsd = 0m;
        var hasPerItemDiscounts = request.Items.Any(i => i.DiscountAmount > 0m);
        var saleItems = new List<SaleItemEntity>();

        foreach (var item in request.Items)
        {
            if (item.Quantity <= 0 || item.UnitPrice <= 0)
                return BadRequest(new { message = "الكمية والسعر يجب أن يكونا أكبر من صفر" });

            if (!products.TryGetValue(item.ProductId, out var product))
                return NotFound(new { message = $"المنتج رقم {item.ProductId} غير موجود" });

            if (item.Quantity > product.Quantity)
                return BadRequest(new { message = $"الكمية المتوفرة غير كافية للمنتج: {product.Name} (المتوفر: {product.Quantity})" });

            var displayLineTotal = decimal.Round(item.UnitPrice * item.Quantity, 2, MidpointRounding.AwayFromZero);
            var rawItemDiscount = item.DiscountAmount;
            if (rawItemDiscount < 0 || rawItemDiscount > displayLineTotal)
                return BadRequest(new { message = $"خصم {product.Name} يجب ألا يتجاوز إجمالي سعره." });

            var unitPriceUsd = isSyp ? decimal.Round(item.UnitPrice / activeRate, 2, MidpointRounding.AwayFromZero) : item.UnitPrice;
            var lineTotalUsd = decimal.Round(unitPriceUsd * item.Quantity, 2, MidpointRounding.AwayFromZero);
            var lineTotalSyp = isSyp ? displayLineTotal : (decimal?)null;
            var itemDiscountUsd = isSyp
                ? decimal.Round(rawItemDiscount / activeRate, 2, MidpointRounding.AwayFromZero)
                : decimal.Round(rawItemDiscount, 2, MidpointRounding.AwayFromZero);
            var itemDiscountSyp = isSyp ? decimal.Round(rawItemDiscount, 2, MidpointRounding.AwayFromZero) : (decimal?)null;

            subtotalUsd += lineTotalUsd;
            if (lineTotalSyp.HasValue) subtotalSyp += lineTotalSyp.Value;
            itemsDiscountUsd += itemDiscountUsd;
            if (itemDiscountSyp.HasValue) itemsDiscountSyp += itemDiscountSyp.Value;
            totalCostUsd += product.PurchasePrice * item.Quantity;

            product.Quantity -= item.Quantity;
            product.LastSaleDate = DateTime.Now;

            saleItems.Add(new SaleItemEntity
            {
                ProductId = product.Id,
                Quantity = item.Quantity,
                UnitPrice = unitPriceUsd,
                TotalPrice = lineTotalUsd,
                DiscountAmount = itemDiscountUsd,
                OriginalSYPUnitPrice = isSyp ? item.UnitPrice : null,
                OriginalSYPTotalPrice = lineTotalSyp,
                OriginalSYPDiscountAmount = itemDiscountSyp
            });
        }

        // Preserve backward compatibility: if client passes per-item discounts, sum them (matching desktop);
        // otherwise honor header-level request.Discount.
        var totalDiscountDisplay = hasPerItemDiscounts
            ? (isSyp ? itemsDiscountSyp : itemsDiscountUsd)
            : Math.Max(0m, request.Discount);
        var discountUsd = hasPerItemDiscounts
            ? itemsDiscountUsd
            : (isSyp ? decimal.Round(Math.Max(0m, request.Discount) / activeRate, 2, MidpointRounding.AwayFromZero) : Math.Max(0m, request.Discount));

        var finalUsd = Math.Max(0, decimal.Round(subtotalUsd - discountUsd, 2, MidpointRounding.AwayFromZero));
        var profitUsd = Math.Max(0, decimal.Round(finalUsd - totalCostUsd, 2, MidpointRounding.AwayFromZero));
        var todayPrefix = $"INV-{DateTime.Now:yyyyMMdd}-";
        var todaySeq = await db.Sales.CountAsync(s => s.InvoiceNumber.StartsWith(todayPrefix)) + 1;
        var invoiceNumber = $"{todayPrefix}{todaySeq:0000}";

        var sale = new SaleEntity
        {
            InvoiceNumber = invoiceNumber,
            Date = DateTime.Now,
            TotalAmount = finalUsd,
            Discount = discountUsd,
            Profit = profitUsd,
            AccountantId = userId,
            CustomerName = request.CustomerName?.Trim(),
            CustomerPhone = request.CustomerPhone?.Trim(),
            Notes = request.Notes?.Trim(),
            InvoiceCurrency = isSyp ? "SYP" : "USD",
            ExchangeRateAtSale = activeRate > 0 ? activeRate : null,
            OriginalSYPTotal = isSyp ? Math.Max(0, subtotalSyp - totalDiscountDisplay) : null,
            SaleItems = saleItems
        };

        db.Sales.Add(sale);
        await db.SaveChangesAsync();

        foreach (var si in saleItems)
        {
            db.StockMovements.Add(new StockMovementEntity
            {
                ProductId = si.ProductId,
                MovementType = "Sale",
                Quantity = -si.Quantity,
                Date = sale.Date,
                RelatedDocument = invoiceNumber
            });
        }

        db.CashTransactions.Add(new CashTransactionEntity
        {
            Date = sale.Date,
            Type = CashTransactionTypes.IncomeEn,
            Amount = finalUsd,
            Currency = sale.InvoiceCurrency,
            OriginalAmount = isSyp ? (sale.OriginalSYPTotal ?? finalUsd * activeRate) : finalUsd,
            ExchangeRateAtTransaction = activeRate > 0 ? activeRate : null,
            Description = $"مبيعات فاتورة {invoiceNumber}"
        });

        await db.SaveChangesAsync();
        await transaction.CommitAsync();

        var dto = new SaleSummaryDto(
            sale.Id, sale.InvoiceNumber, sale.Date, sale.TotalAmount, sale.Discount, sale.Profit,
            sale.InvoiceCurrency, sale.ExchangeRateAtSale, sale.OriginalSYPTotal,
            sale.CustomerName, sale.CustomerPhone, saleItems.Count,
            saleItems.Select(i => new SaleItemDto(
                i.ProductId,
                products[i.ProductId].Name,
                i.Quantity,
                i.UnitPrice,
                i.TotalPrice,
                i.DiscountAmount,
                i.OriginalSYPUnitPrice,
                i.OriginalSYPTotalPrice,
                i.OriginalSYPDiscountAmount)).ToList());

        return CreatedAtAction(nameof(GetSales), new { id = sale.Id }, dto);
    }

    [HttpDelete("{id:int}")]
    [Authorize(Roles = "Admin")]
    public async Task<IActionResult> DeleteSale(int id)
    {
        var sale = await db.Sales
            .Include(s => s.SaleItems)
            .FirstOrDefaultAsync(s => s.Id == id);
        if (sale == null)
            return NotFound(new { message = "الفاتورة غير موجودة" });

        await using var tx = await db.Database.BeginTransactionAsync();

        var productIds = sale.SaleItems.Select(i => i.ProductId).Distinct().ToList();
        var products = await db.Products.Where(p => productIds.Contains(p.Id)).ToDictionaryAsync(p => p.Id);

        foreach (var item in sale.SaleItems)
        {
            if (products.TryGetValue(item.ProductId, out var prod))
            {
                prod.Quantity += item.Quantity;
                db.StockMovements.Add(new StockMovementEntity
                {
                    ProductId = prod.Id,
                    MovementType = "Return",
                    Quantity = item.Quantity,
                    Date = DateTime.Now,
                    RelatedDocument = $"حذف {sale.InvoiceNumber}"
                });
            }
        }

        var cashRows = await db.CashTransactions
            .Where(t => t.Description.Contains(sale.InvoiceNumber))
            .ToListAsync();
        if (cashRows.Count > 0)
            db.CashTransactions.RemoveRange(cashRows);

        db.Sales.Remove(sale);
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return NoContent();
    }

    [HttpGet("{id:int}/payments")]
    public async Task<ActionResult<List<CustomerPaymentDto>>> GetSalePayments(int id)
    {
        var list = await db.CustomerPayments.AsNoTracking()
            .Include(p => p.Accountant)
            .Where(p => p.SaleId == id)
            .OrderByDescending(p => p.PaymentDate)
            .Select(p => new CustomerPaymentDto(
                p.Id, p.SaleId, p.OriginalAmount, p.PaymentCurrency,
                p.ExchangeRateAtPayment, p.AmountInUSD, p.PaymentDate,
                p.PaymentMethod, p.Accountant.FullName ?? p.Accountant.Username))
            .ToListAsync();
        return Ok(list);
    }

    [HttpPost("{id:int}/payments")]
    public async Task<ActionResult<CustomerPaymentDto>> AddSalePayment(int id, [FromBody] RecordCustomerPaymentRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "مبلغ الدفعة يجب أن يكون أكبر من صفر" });

        var sale = await db.Sales.FirstOrDefaultAsync(s => s.Id == id);
        if (sale == null)
            return NotFound(new { message = "الفاتورة غير موجودة" });

        var userId = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var uid) ? uid : 0;
        if (userId <= 0)
            return Unauthorized(new { message = "تعذر تحديد المستخدم الحالي" });

        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var rate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync();
        if (rate <= 0) rate = sale.ExchangeRateAtSale ?? 1m;

        var amountUsd = isSyp ? decimal.Round(request.Amount / rate, 2, MidpointRounding.AwayFromZero) : decimal.Round(request.Amount, 2);

        var payment = new CustomerPaymentEntity
        {
            SaleId = sale.Id,
            OriginalAmount = decimal.Round(request.Amount, 2),
            PaymentCurrency = isSyp ? "SYP" : "USD",
            ExchangeRateAtPayment = rate,
            AmountInUSD = amountUsd,
            PaymentDate = DateTime.Now,
            AccountantId = userId,
            PaymentMethod = string.IsNullOrWhiteSpace(request.PaymentMethod) ? "نقدي" : request.PaymentMethod.Trim()
        };

        db.CustomerPayments.Add(payment);
        db.CashTransactions.Add(new CashTransactionEntity
        {
            Date = payment.PaymentDate,
            Type = "Income",
            Amount = amountUsd,
            Currency = payment.PaymentCurrency,
            OriginalAmount = payment.OriginalAmount,
            ExchangeRateAtTransaction = rate,
            Description = $"دفعة على فاتورة {sale.InvoiceNumber}"
        });

        await db.SaveChangesAsync();
        var accName = User.FindFirstValue("fullName") ?? User.FindFirstValue(ClaimTypes.Name);
        return Ok(new CustomerPaymentDto(
            payment.Id, payment.SaleId, payment.OriginalAmount, payment.PaymentCurrency,
            payment.ExchangeRateAtPayment, payment.AmountInUSD, payment.PaymentDate,
            payment.PaymentMethod, accName));
    }

    [HttpGet("{id:int}/receipt-html")]
    [Produces("text/html")]
    public async Task<IActionResult> GetReceiptHtml(int id)
    {
        var sale = await db.Sales.AsNoTracking()
            .Include(s => s.SaleItems).ThenInclude(i => i.Product)
            .FirstOrDefaultAsync(s => s.Id == id);
        if (sale == null)
            return NotFound("الفاتورة غير موجودة");

        var sb = new StringBuilder();
        sb.Append("""<!doctype html><html dir="rtl" lang="ar"><head><meta charset="utf-8"><style>""");
        sb.Append("body{font-family:sans-serif;max-width:420px;margin:0 auto;padding:18px;color:#0B1F3A}");
        sb.Append("h2{margin:0 0 4px}table{width:100%;border-collapse:collapse;margin-top:12px}");
        sb.Append("th,td{border-bottom:1px solid #ddd;padding:6px 4px;text-align:right;font-size:13px}");
        sb.Append(".tot{font-size:16px;font-weight:700;margin-top:12px;text-align:left}");
        sb.Append("</style></head><body>");
        var isSyp = string.Equals(sale.InvoiceCurrency, "SYP", StringComparison.OrdinalIgnoreCase);
        var rate = sale.ExchangeRateAtSale ?? 0m;
        sb.Append($"<h2>الحاج حساني للتجارة</h2><div>فاتورة: {WebUtility.HtmlEncode(sale.InvoiceNumber)}</div>");
        sb.Append($"<div>التاريخ: {sale.Date:yyyy-MM-dd HH:mm}</div>");
        sb.Append($"<div>العميل: {WebUtility.HtmlEncode(sale.CustomerName ?? "زبون نقدي")}</div>");
        sb.Append("<table><thead><tr><th>الصنف</th><th>الكمية</th><th>السعر</th><th>الخصم</th><th>الصافي</th></tr></thead><tbody>");
        foreach (var item in sale.SaleItems)
        {
            var unitDisplay = isSyp && item.OriginalSYPUnitPrice.HasValue ? item.OriginalSYPUnitPrice.Value
                : isSyp && rate > 0 ? item.UnitPrice * rate : item.UnitPrice;
            var totalDisplay = isSyp && item.OriginalSYPTotalPrice.HasValue ? item.OriginalSYPTotalPrice.Value
                : isSyp && rate > 0 ? item.TotalPrice * rate : item.TotalPrice;
            var discountDisplay = isSyp && item.OriginalSYPDiscountAmount.HasValue ? item.OriginalSYPDiscountAmount.Value
                : isSyp && rate > 0 ? item.DiscountAmount * rate : item.DiscountAmount;
            var netDisplay = Math.Max(0m, totalDisplay - discountDisplay);
            var unitText = isSyp ? $"{unitDisplay:N0}" : $"${unitDisplay:F2}";
            var discText = discountDisplay > 0 ? (isSyp ? $"{discountDisplay:N0}" : $"${discountDisplay:F2}") : "-";
            var netText = isSyp ? $"{netDisplay:N0} ل.س" : $"${netDisplay:F2}";
            sb.Append($"<tr><td>{WebUtility.HtmlEncode(item.Product.Name)}</td><td>{item.Quantity}</td><td>{unitText}</td><td>{discText}</td><td>{netText}</td></tr>");
        }
        sb.Append("</tbody></table>");
        if (sale.Discount > 0)
            sb.Append($"<div>إجمالي الخصم: ${sale.Discount:F2}</div>");
        sb.Append($"<div class='tot'>الإجمالي: ${sale.TotalAmount:F2}</div>");
        if (sale.OriginalSYPTotal.HasValue)
            sb.Append($"<div class='tot'>{sale.OriginalSYPTotal:N0} ل.س</div>");
        sb.Append("</body></html>");
        return Content(sb.ToString(), "text/html; charset=utf-8");
    }
}

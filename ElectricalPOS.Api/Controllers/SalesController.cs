using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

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
                    i.ProductId, i.Product.Name, i.Quantity, i.UnitPrice, i.TotalPrice)).ToList()))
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
        decimal totalCostUsd = 0m;
        var saleItems = new List<SaleItemEntity>();

        foreach (var item in request.Items)
        {
            if (item.Quantity <= 0 || item.UnitPrice <= 0)
                return BadRequest(new { message = "الكمية والسعر يجب أن يكونا أكبر من صفر" });

            if (!products.TryGetValue(item.ProductId, out var product))
                return NotFound(new { message = $"المنتج رقم {item.ProductId} غير موجود" });

            if (item.Quantity > product.Quantity)
                return BadRequest(new { message = $"الكمية المتوفرة غير كافية للمنتج: {product.Name} (المتوفر: {product.Quantity})" });

            var unitPriceUsd = isSyp ? decimal.Round(item.UnitPrice / activeRate, 2, MidpointRounding.AwayFromZero) : item.UnitPrice;
            var lineTotalUsd = decimal.Round(unitPriceUsd * item.Quantity, 2, MidpointRounding.AwayFromZero);
            var lineTotalSyp = isSyp ? decimal.Round(item.UnitPrice * item.Quantity, 2, MidpointRounding.AwayFromZero) : (decimal?)null;

            subtotalUsd += lineTotalUsd;
            if (lineTotalSyp.HasValue) subtotalSyp += lineTotalSyp.Value;
            totalCostUsd += product.PurchasePrice * item.Quantity;

            product.Quantity -= item.Quantity;
            product.LastSaleDate = DateTime.Now;

            saleItems.Add(new SaleItemEntity
            {
                ProductId = product.Id,
                Quantity = item.Quantity,
                UnitPrice = unitPriceUsd,
                TotalPrice = lineTotalUsd,
                OriginalSYPUnitPrice = isSyp ? item.UnitPrice : null,
                OriginalSYPTotalPrice = lineTotalSyp
            });
        }

        var discountUsd = isSyp
            ? decimal.Round(request.Discount / activeRate, 2, MidpointRounding.AwayFromZero)
            : request.Discount;
        var finalUsd = Math.Max(0, decimal.Round(subtotalUsd - discountUsd, 2, MidpointRounding.AwayFromZero));
        var profitUsd = decimal.Round(finalUsd - totalCostUsd, 2, MidpointRounding.AwayFromZero);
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
            OriginalSYPTotal = isSyp ? Math.Max(0, subtotalSyp - request.Discount) : null,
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
            Type = "Income",
            Amount = finalUsd,
            Currency = sale.InvoiceCurrency,
            OriginalAmount = isSyp ? (sale.OriginalSYPTotal ?? finalUsd * activeRate) : finalUsd,
            ExchangeRateAtTransaction = activeRate > 0 ? activeRate : null,
            Description = $"مبيعات فاتورة {invoiceNumber} (تطبيق الجوال)"
        });

        await db.SaveChangesAsync();
        await transaction.CommitAsync();

        var dto = new SaleSummaryDto(
            sale.Id, sale.InvoiceNumber, sale.Date, sale.TotalAmount, sale.Discount, sale.Profit,
            sale.InvoiceCurrency, sale.ExchangeRateAtSale, sale.OriginalSYPTotal,
            sale.CustomerName, sale.CustomerPhone, saleItems.Count,
            saleItems.Select(i => new SaleItemDto(i.ProductId, products[i.ProductId].Name, i.Quantity, i.UnitPrice, i.TotalPrice)).ToList());

        return CreatedAtAction(nameof(GetSales), new { id = sale.Id }, dto);
    }
}

using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize(Roles = "Admin")]
public sealed class PurchasesController(PosDbContext db) : ControllerBase
{
    [HttpGet]
    public async Task<ActionResult<List<PurchaseDto>>> GetPurchases([FromQuery] int take = 80)
    {
        var count = Math.Clamp(take, 1, 200);
        var list = await db.Purchases.AsNoTracking()
            .Include(p => p.Supplier)
            .Include(p => p.PurchaseItems).ThenInclude(i => i.Product)
            .OrderByDescending(p => p.Date)
            .Take(count)
            .Select(p => new PurchaseDto(
                p.Id,
                p.Date,
                p.SupplierId,
                p.Supplier.Name,
                p.TotalAmount,
                p.PaidAmount,
                p.Debt,
                p.IsPaid == true || (p.Debt <= 0 && p.TotalAmount > 0),
                p.PurchaseItems.Count,
                p.PurchaseItems.Select(i => new PurchaseItemDto(
                    i.ProductId, i.Product.Name, i.Quantity, i.UnitPrice, i.TotalPrice)).ToList()))
            .ToListAsync();
        return Ok(list);
    }

    [HttpPost]
    public async Task<ActionResult<PurchaseDto>> CreatePurchase([FromBody] CreatePurchaseRequest request)
    {
        if (request.Items == null || request.Items.Count == 0)
            return BadRequest(new { message = "أضف منتجاً واحداً على الأقل لفاتورة الشراء" });

        var supplier = await db.Suppliers.FirstOrDefaultAsync(s => s.Id == request.SupplierId);
        if (supplier == null)
            return NotFound(new { message = "المورد غير موجود" });

        await using var tx = await db.Database.BeginTransactionAsync();

        var ids = request.Items.Select(i => i.ProductId).Distinct().ToList();
        var products = await db.Products.Where(p => ids.Contains(p.Id)).ToDictionaryAsync(p => p.Id);

        decimal total = 0m;
        var items = new List<PurchaseItemEntity>();
        foreach (var reqItem in request.Items)
        {
            if (reqItem.Quantity <= 0 || reqItem.UnitPrice < 0)
                return BadRequest(new { message = "الكمية والسعر غير صالحين" });
            if (!products.TryGetValue(reqItem.ProductId, out var prod))
                return NotFound(new { message = $"المنتج #{reqItem.ProductId} غير موجود" });

            var lineTotal = decimal.Round(reqItem.UnitPrice * reqItem.Quantity, 2);
            total += lineTotal;
            prod.Quantity += reqItem.Quantity;
            if (reqItem.UnitPrice > 0) prod.PurchasePrice = decimal.Round(reqItem.UnitPrice, 2);

            items.Add(new PurchaseItemEntity
            {
                ProductId = prod.Id,
                Quantity = reqItem.Quantity,
                UnitPrice = decimal.Round(reqItem.UnitPrice, 2),
                TotalPrice = lineTotal
            });
        }

        var paid = Math.Clamp(decimal.Round(request.PaidAmount, 2), 0m, total);
        var debt = Math.Max(0m, total - paid);

        var purchase = new PurchaseEntity
        {
            Date = DateTime.Now,
            SupplierId = supplier.Id,
            TotalAmount = total,
            PaidAmount = paid,
            Debt = debt,
            IsPaid = debt <= 0,
            PurchaseItems = items
        };

        db.Purchases.Add(purchase);
        supplier.TotalDebt += debt;
        await db.SaveChangesAsync();

        foreach (var it in items)
        {
            db.StockMovements.Add(new StockMovementEntity
            {
                ProductId = it.ProductId,
                MovementType = "Purchase",
                Quantity = it.Quantity,
                Date = purchase.Date,
                RelatedDocument = $"PUR-{purchase.Id}"
            });
        }

        if (paid > 0)
        {
            db.CashTransactions.Add(new CashTransactionEntity
            {
                Date = purchase.Date,
                Type = "Expense",
                Amount = paid,
                Currency = "USD",
                OriginalAmount = paid,
                Description = $"دفعة فاتورة شراء PUR-{purchase.Id} ({supplier.Name})"
            });
        }

        await db.SaveChangesAsync();
        await tx.CommitAsync();

        return Ok(new PurchaseDto(
            purchase.Id, purchase.Date, supplier.Id, supplier.Name,
            purchase.TotalAmount, purchase.PaidAmount, purchase.Debt,
            purchase.IsPaid == true, items.Count,
            items.Select(i => new PurchaseItemDto(i.ProductId, products[i.ProductId].Name, i.Quantity, i.UnitPrice, i.TotalPrice)).ToList()));
    }

    [HttpPost("{id:int}/pay")]
    public async Task<ActionResult<PurchaseDto>> PayPurchaseDebt(int id, [FromBody] PayPurchaseDebtRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "مبلغ الدفعة يجب أن يكون أكبر من صفر" });

        var purchase = await db.Purchases
            .Include(p => p.Supplier)
            .Include(p => p.PurchaseItems).ThenInclude(i => i.Product)
            .FirstOrDefaultAsync(p => p.Id == id);
        if (purchase == null)
            return NotFound(new { message = "فاتورة الشراء غير موجودة" });

        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var rate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync();
        if (isSyp && rate <= 0)
            return BadRequest(new { message = "يجب تحديد سعر الصرف أولاً للدفع بالليرة السورية" });

        var amountUsd = isSyp ? decimal.Round(request.Amount / rate, 2, MidpointRounding.AwayFromZero) : decimal.Round(request.Amount, 2);
        var applied = Math.Min(amountUsd, purchase.Debt);
        if (applied <= 0)
            return BadRequest(new { message = "هذه الفاتورة مدفوعة بالكامل مسبقاً" });

        purchase.PaidAmount += applied;
        purchase.Debt = Math.Max(0, purchase.Debt - applied);
        purchase.IsPaid = purchase.Debt <= 0;
        purchase.Supplier.TotalDebt = Math.Max(0, purchase.Supplier.TotalDebt - applied);

        db.CashTransactions.Add(new CashTransactionEntity
        {
            Date = DateTime.Now,
            Type = "Expense",
            Amount = applied,
            Currency = isSyp ? "SYP" : "USD",
            OriginalAmount = isSyp ? applied * rate : applied,
            ExchangeRateAtTransaction = rate > 0 ? rate : null,
            Description = string.IsNullOrWhiteSpace(request.Notes)
                ? $"سداد ذمة فاتورة شراء PUR-{purchase.Id} ({purchase.Supplier.Name})"
                : $"سداد PUR-{purchase.Id}: {request.Notes.Trim()}"
        });

        await db.SaveChangesAsync();
        return Ok(new PurchaseDto(
            purchase.Id, purchase.Date, purchase.SupplierId, purchase.Supplier.Name,
            purchase.TotalAmount, purchase.PaidAmount, purchase.Debt,
            purchase.IsPaid == true, purchase.PurchaseItems.Count,
            purchase.PurchaseItems.Select(i => new PurchaseItemDto(i.ProductId, i.Product.Name, i.Quantity, i.UnitPrice, i.TotalPrice)).ToList()));
    }

    [HttpDelete("{id:int}")]
    public async Task<IActionResult> DeletePurchase(int id)
    {
        var purchase = await db.Purchases
            .Include(p => p.Supplier)
            .Include(p => p.PurchaseItems)
            .FirstOrDefaultAsync(p => p.Id == id);
        if (purchase == null)
            return NotFound(new { message = "فاتورة الشراء غير موجودة" });

        await using var tx = await db.Database.BeginTransactionAsync();

        var ids = purchase.PurchaseItems.Select(i => i.ProductId).Distinct().ToList();
        var products = await db.Products.Where(p => ids.Contains(p.Id)).ToDictionaryAsync(p => p.Id);
        foreach (var item in purchase.PurchaseItems)
        {
            if (products.TryGetValue(item.ProductId, out var prod))
            {
                prod.Quantity = Math.Max(0, prod.Quantity - item.Quantity);
                db.StockMovements.Add(new StockMovementEntity
                {
                    ProductId = prod.Id,
                    MovementType = "Adjustment",
                    Quantity = -item.Quantity,
                    Date = DateTime.Now,
                    RelatedDocument = $"حذف PUR-{purchase.Id}"
                });
            }
        }

        purchase.Supplier.TotalDebt = Math.Max(0, purchase.Supplier.TotalDebt - purchase.Debt);
        var cashRows = await db.CashTransactions
            .Where(t => t.Description.Contains($"PUR-{purchase.Id}"))
            .ToListAsync();
        if (cashRows.Count > 0) db.CashTransactions.RemoveRange(cashRows);

        db.Purchases.Remove(purchase);
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return NoContent();
    }
}

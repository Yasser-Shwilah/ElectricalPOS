using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api")]
[Authorize(Roles = "Admin")]
public sealed class OperationsController(PosDbContext db) : ControllerBase
{
    private async Task<decimal> GetActiveRateAsync() => await db.ExchangeRates.AsNoTracking()
        .Where(r => r.IsActive)
        .OrderByDescending(r => r.EffectiveAt)
        .Select(r => r.USDToSYP)
        .FirstOrDefaultAsync();

    // ─── Customers CRUD & Debt Payments ───────────────────────────────────────

    [HttpGet("customers")]
    public async Task<ActionResult<List<PartnerDto>>> GetCustomers()
    {
        var items = await db.Customers.AsNoTracking()
            .OrderByDescending(c => c.TotalDebt)
            .ThenBy(c => c.Name)
            .Select(c => new PartnerDto(c.Id, c.Name, c.ContactInfo, c.TotalDebt))
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost("customers")]
    public async Task<ActionResult<PartnerDto>> CreateCustomer([FromBody] UpsertPartnerRequest request)
    {
        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم العميل مطلوب" });

        var entity = new CustomerEntity
        {
            Name = name,
            ContactInfo = request.ContactInfo?.Trim() ?? string.Empty,
            TotalDebt = Math.Max(0, decimal.Round(request.TotalDebt, 2))
        };
        db.Customers.Add(entity);
        await db.SaveChangesAsync();
        return Ok(new PartnerDto(entity.Id, entity.Name, entity.ContactInfo, entity.TotalDebt));
    }

    [HttpPut("customers/{id:int}")]
    public async Task<ActionResult<PartnerDto>> UpdateCustomer(int id, [FromBody] UpsertPartnerRequest request)
    {
        var entity = await db.Customers.FirstOrDefaultAsync(c => c.Id == id);
        if (entity == null)
            return NotFound(new { message = "العميل غير موجود" });

        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم العميل مطلوب" });

        entity.Name = name;
        entity.ContactInfo = request.ContactInfo?.Trim() ?? string.Empty;
        entity.TotalDebt = Math.Max(0, decimal.Round(request.TotalDebt, 2));
        await db.SaveChangesAsync();
        return Ok(new PartnerDto(entity.Id, entity.Name, entity.ContactInfo, entity.TotalDebt));
    }

    [HttpDelete("customers/{id:int}")]
    public async Task<IActionResult> DeleteCustomer(int id)
    {
        var entity = await db.Customers.FirstOrDefaultAsync(c => c.Id == id);
        if (entity == null)
            return NotFound(new { message = "العميل غير موجود" });

        db.Customers.Remove(entity);
        await db.SaveChangesAsync();
        return NoContent();
    }

    [HttpPost("customers/{id:int}/pay-debt")]
    public async Task<ActionResult<PartnerDto>> PayCustomerDebt(int id, [FromBody] RecordDebtPaymentRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "مبلغ الدفعة يجب أن يكون أكبر من صفر" });

        await using var tx = await db.Database.BeginTransactionAsync(System.Data.IsolationLevel.Serializable);

        var entity = await db.Customers.FirstOrDefaultAsync(c => c.Id == id);
        if (entity == null)
            return NotFound(new { message = "العميل غير موجود" });

        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var rate = await GetActiveRateAsync();
        if (isSyp && rate <= 0)
            return BadRequest(new { message = "يجب تحديد سعر الصرف أولاً للدفع بالليرة السورية" });

        var amountUsd = isSyp
            ? decimal.Round(request.Amount / rate, 2, MidpointRounding.AwayFromZero)
            : decimal.Round(request.Amount, 2, MidpointRounding.AwayFromZero);
        entity.TotalDebt = Math.Max(0m, decimal.Round(entity.TotalDebt - amountUsd, 2, MidpointRounding.AwayFromZero));

        db.CashTransactions.Add(new CashTransactionEntity
        {
            Date = DateTime.Now,
            Type = CashTransactionTypes.IncomeEn,
            Amount = amountUsd,
            Currency = isSyp ? "SYP" : "USD",
            OriginalAmount = decimal.Round(request.Amount, 2, MidpointRounding.AwayFromZero),
            ExchangeRateAtTransaction = rate > 0 ? rate : null,
            Description = string.IsNullOrWhiteSpace(request.Notes)
                ? $"تسديد ذمة من العميل: {entity.Name}"
                : $"دفعة عميل ({entity.Name}): {request.Notes.Trim()}"
        });

        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return Ok(new PartnerDto(entity.Id, entity.Name, entity.ContactInfo, entity.TotalDebt));
    }

    // ─── Suppliers CRUD & Debt Payments ───────────────────────────────────────

    [HttpGet("suppliers")]
    public async Task<ActionResult<List<PartnerDto>>> GetSuppliers()
    {
        var items = await db.Suppliers.AsNoTracking()
            .OrderByDescending(s => s.TotalDebt)
            .ThenBy(s => s.Name)
            .Select(s => new PartnerDto(s.Id, s.Name, s.ContactInfo, s.TotalDebt))
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost("suppliers")]
    public async Task<ActionResult<PartnerDto>> CreateSupplier([FromBody] UpsertPartnerRequest request)
    {
        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم المورد مطلوب" });

        var entity = new SupplierEntity
        {
            Name = name,
            ContactInfo = request.ContactInfo?.Trim() ?? string.Empty,
            TotalDebt = Math.Max(0m, decimal.Round(request.TotalDebt, 2, MidpointRounding.AwayFromZero))
        };
        db.Suppliers.Add(entity);
        await db.SaveChangesAsync();
        return Ok(new PartnerDto(entity.Id, entity.Name, entity.ContactInfo, entity.TotalDebt));
    }

    [HttpPut("suppliers/{id:int}")]
    public async Task<ActionResult<PartnerDto>> UpdateSupplier(int id, [FromBody] UpsertPartnerRequest request)
    {
        var entity = await db.Suppliers.FirstOrDefaultAsync(s => s.Id == id);
        if (entity == null)
            return NotFound(new { message = "المورد غير موجود" });

        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم المورد مطلوب" });

        entity.Name = name;
        entity.ContactInfo = request.ContactInfo?.Trim() ?? string.Empty;
        entity.TotalDebt = Math.Max(0m, decimal.Round(request.TotalDebt, 2, MidpointRounding.AwayFromZero));
        await db.SaveChangesAsync();
        return Ok(new PartnerDto(entity.Id, entity.Name, entity.ContactInfo, entity.TotalDebt));
    }

    [HttpDelete("suppliers/{id:int}")]
    public async Task<IActionResult> DeleteSupplier(int id)
    {
        var entity = await db.Suppliers.FirstOrDefaultAsync(s => s.Id == id);
        if (entity == null)
            return NotFound(new { message = "المورد غير موجود" });

        var hasPurchases = await db.Purchases.AnyAsync(p => p.SupplierId == id);
        if (hasPurchases)
            return BadRequest(new { message = "لا يمكن حذف المورد لأنه مرتبط بفواتير شراء" });

        db.Suppliers.Remove(entity);
        await db.SaveChangesAsync();
        return NoContent();
    }

    [HttpPost("suppliers/{id:int}/pay-debt")]
    public async Task<ActionResult<PartnerDto>> PaySupplierDebt(int id, [FromBody] RecordDebtPaymentRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "مبلغ الدفعة يجب أن يكون أكبر من صفر" });

        await using var tx = await db.Database.BeginTransactionAsync(System.Data.IsolationLevel.Serializable);

        var entity = await db.Suppliers.FirstOrDefaultAsync(s => s.Id == id);
        if (entity == null)
            return NotFound(new { message = "المورد غير موجود" });

        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var rate = await GetActiveRateAsync();
        if (isSyp && rate <= 0)
            return BadRequest(new { message = "يجب تحديد سعر الصرف أولاً للدفع بالليرة السورية" });

        var amountUsd = isSyp
            ? decimal.Round(request.Amount / rate, 2, MidpointRounding.AwayFromZero)
            : decimal.Round(request.Amount, 2, MidpointRounding.AwayFromZero);
        entity.TotalDebt = Math.Max(0m, decimal.Round(entity.TotalDebt - amountUsd, 2, MidpointRounding.AwayFromZero));

        db.CashTransactions.Add(new CashTransactionEntity
        {
            Date = DateTime.Now,
            Type = CashTransactionTypes.ExpenseEn,
            Amount = amountUsd,
            Currency = isSyp ? "SYP" : "USD",
            OriginalAmount = decimal.Round(request.Amount, 2, MidpointRounding.AwayFromZero),
            ExchangeRateAtTransaction = rate > 0 ? rate : null,
            Description = string.IsNullOrWhiteSpace(request.Notes)
                ? $"سداد ذمة للمورد: {entity.Name}"
                : $"دفعة مورد ({entity.Name}): {request.Notes.Trim()}"
        });

        await db.SaveChangesAsync();
        await tx.CommitAsync();
        return Ok(new PartnerDto(entity.Id, entity.Name, entity.ContactInfo, entity.TotalDebt));
    }

    // ─── Cashbook CRUD ────────────────────────────────────────────────────────

    [HttpGet("cash")]
    public async Task<ActionResult<List<CashTransactionDto>>> GetCashTransactions([FromQuery] int take = 60)
    {
        var count = Math.Clamp(take, 1, 250);
        var items = await db.CashTransactions.AsNoTracking()
            .Include(t => t.RecordedBy)
            .OrderByDescending(t => t.Date)
            .Take(count)
            .Select(t => new CashTransactionDto(
                t.Id,
                t.Date,
                CashTransactionTypes.IsExpense(t.Type) ? CashTransactionTypes.ExpenseEn : CashTransactionTypes.IncomeEn,
                t.Amount,
                t.Currency,
                t.OriginalAmount > 0 ? t.OriginalAmount : t.Amount,
                t.Description,
                t.ExpenseCategory,
                t.PaidTo,
                t.ReferenceNumber,
                t.RecordedBy != null ? (t.RecordedBy.FullName ?? t.RecordedBy.Username) : null,
                t.ExchangeRateAtTransaction))
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost("cash")]
    public async Task<ActionResult<CashTransactionDto>> AddCashTransaction([FromBody] CreateCashTransactionRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "المبلغ يجب أن يكون أكبر من صفر" });

        var isExpense = CashTransactionTypes.IsExpense(request.Type);
        var type = isExpense ? CashTransactionTypes.ExpenseEn : CashTransactionTypes.IncomeEn;
        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var activeRate = await GetActiveRateAsync();

        var amountUsd = isSyp && activeRate > 0
            ? decimal.Round(request.Amount / activeRate, 2, MidpointRounding.AwayFromZero)
            : request.Amount;

        var entity = new CashTransactionEntity
        {
            Date = DateTime.Now,
            Type = type,
            Amount = amountUsd,
            Currency = isSyp ? "SYP" : "USD",
            OriginalAmount = request.Amount,
            ExchangeRateAtTransaction = activeRate > 0 ? activeRate : null,
            Description = request.Description?.Trim() ?? string.Empty
        };

        db.CashTransactions.Add(entity);
        await db.SaveChangesAsync();

        return Ok(new CashTransactionDto(
            entity.Id, entity.Date, entity.Type, entity.Amount, entity.Currency,
            entity.OriginalAmount, entity.Description, entity.ExpenseCategory,
            entity.PaidTo, entity.ReferenceNumber, null, entity.ExchangeRateAtTransaction));
    }

    [HttpPut("cash/{id:int}")]
    public async Task<ActionResult<CashTransactionDto>> UpdateCashTransaction(int id, [FromBody] UpdateCashTransactionRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "المبلغ يجب أن يكون أكبر من صفر" });

        var entity = await db.CashTransactions.FirstOrDefaultAsync(t => t.Id == id);
        if (entity == null)
            return NotFound(new { message = "الحركة المالية غير موجودة" });

        var isExpense = CashTransactionTypes.IsExpense(request.Type);
        var type = isExpense ? CashTransactionTypes.ExpenseEn : CashTransactionTypes.IncomeEn;
        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var rate = entity.ExchangeRateAtTransaction ?? await GetActiveRateAsync();
        if (isSyp && rate <= 0)
            return BadRequest(new { message = "يجب تحديد سعر الصرف للتحويل من الليرة السورية" });

        entity.Type = type;
        entity.Currency = isSyp ? "SYP" : "USD";
        entity.OriginalAmount = decimal.Round(request.Amount, 2);
        entity.Amount = isSyp ? decimal.Round(request.Amount / rate, 2, MidpointRounding.AwayFromZero) : decimal.Round(request.Amount, 2);
        entity.ExchangeRateAtTransaction = rate > 0 ? rate : null;
        entity.Description = request.Description?.Trim() ?? string.Empty;

        await db.SaveChangesAsync();
        return Ok(new CashTransactionDto(
            entity.Id, entity.Date, entity.Type, entity.Amount, entity.Currency,
            entity.OriginalAmount, entity.Description, entity.ExpenseCategory,
            entity.PaidTo, entity.ReferenceNumber, null, entity.ExchangeRateAtTransaction));
    }

    [HttpDelete("cash/{id:int}")]
    public async Task<IActionResult> DeleteCashTransaction(int id)
    {
        var entity = await db.CashTransactions.FirstOrDefaultAsync(t => t.Id == id);
        if (entity == null)
            return NotFound(new { message = "الحركة المالية غير موجودة" });

        db.CashTransactions.Remove(entity);
        await db.SaveChangesAsync();
        return NoContent();
    }
}

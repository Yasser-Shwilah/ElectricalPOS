using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Data;
using System.Security.Claims;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize(Roles = "Admin")]
public sealed class ExpensesController(PosDbContext db) : ControllerBase
{
    public static readonly string[] DefaultCategories =
    [
        "إيجار المحل",
        "رواتب وأجور",
        "كهرباء ومياه",
        "اتصالات وإنترنت",
        "نقل ومواصلات",
        "صيانة وإصلاح",
        "مستلزمات وقرطاسية",
        "ضيافة ونظافة",
        "رسوم حكومية",
        "أخرى"
    ];

    [HttpGet("categories")]
    public ActionResult<string[]> GetCategories() => Ok(DefaultCategories);

    [HttpGet]
    public async Task<ActionResult<List<ShopExpenseDto>>> GetExpenses(
        [FromQuery] DateTime? startDate = null,
        [FromQuery] DateTime? endDate = null,
        [FromQuery] string? category = null,
        [FromQuery] int take = 150)
    {
        var count = Math.Clamp(take, 1, 500);
        var query = db.CashTransactions.AsNoTracking()
            .Include(ct => ct.RecordedBy)
            .Where(ct => (ct.Type == CashTransactionTypes.ExpenseAr || ct.Type == CashTransactionTypes.ExpenseEn)
                         && ct.ExpenseCategory != null);

        if (startDate.HasValue)
            query = query.Where(ct => ct.Date >= startDate.Value.Date);
        if (endDate.HasValue)
            query = query.Where(ct => ct.Date < endDate.Value.Date.AddDays(1));
        if (!string.IsNullOrWhiteSpace(category))
        {
            var cat = category.Trim();
            query = query.Where(ct => ct.ExpenseCategory == cat);
        }

        var list = await query
            .OrderByDescending(ct => ct.Date)
            .ThenByDescending(ct => ct.Id)
            .Take(count)
            .Select(ct => new ShopExpenseDto(
                ct.Id,
                ct.Date,
                ct.Amount,
                ct.OriginalAmount > 0 ? ct.OriginalAmount : ct.Amount,
                ct.Currency,
                ct.ExchangeRateAtTransaction,
                ct.ExpenseCategory ?? "أخرى",
                ct.Description,
                ct.PaidTo,
                ct.ReferenceNumber,
                ct.RecordedBy != null ? (ct.RecordedBy.FullName ?? ct.RecordedBy.Username) : null))
            .ToListAsync();

        return Ok(list);
    }

    [HttpGet("summary")]
    public async Task<ActionResult<ShopExpensesSummaryDto>> GetSummary(
        [FromQuery] DateTime? startDate = null,
        [FromQuery] DateTime? endDate = null)
    {
        var today = DateTime.Today;
        var monthStart = new DateTime(today.Year, today.Month, 1);
        var rangeStart = (startDate ?? today).Date;
        var rangeEndExclusive = (endDate ?? today).Date.AddDays(1);

        var activeRate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .ThenByDescending(r => r.Id)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync();

        var totalIncome = await db.CashTransactions.AsNoTracking()
            .Where(ct => ct.Type == CashTransactionTypes.IncomeEn || ct.Type == CashTransactionTypes.IncomeAr)
            .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        var totalExpenses = await db.CashTransactions.AsNoTracking()
            .Where(ct => ct.Type == CashTransactionTypes.ExpenseEn || ct.Type == CashTransactionTypes.ExpenseAr)
            .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        var currentBalance = totalIncome - totalExpenses;

        var shopExpensesQuery = db.CashTransactions.AsNoTracking()
            .Where(ct => (ct.Type == CashTransactionTypes.ExpenseAr || ct.Type == CashTransactionTypes.ExpenseEn)
                         && ct.ExpenseCategory != null);

        var tomorrow = today.AddDays(1);
        var minDate = rangeStart < monthStart ? rangeStart : monthStart;
        var maxDate = rangeEndExclusive > tomorrow ? rangeEndExclusive : tomorrow;

        // Only pull rows within the requested reporting window (never the entire historical ledger).
        var windowRows = await shopExpensesQuery
            .Where(ct => ct.Date >= minDate && ct.Date < maxDate)
            .Select(ct => new { ct.Date, ct.Amount, ct.Currency, ct.OriginalAmount })
            .ToListAsync();

        decimal ToSyp(decimal amount, string currency, decimal originalAmount) =>
            string.Equals(currency, "SYP", StringComparison.OrdinalIgnoreCase) && originalAmount > 0
                ? originalAmount
                : activeRate > 0 ? decimal.Round(amount * activeRate, 0, MidpointRounding.AwayFromZero) : 0m;

        var todayRows = windowRows.Where(ct => ct.Date >= today && ct.Date < tomorrow).ToList();
        var monthRows = windowRows.Where(ct => ct.Date >= monthStart && ct.Date < tomorrow).ToList();
        var filteredRows = windowRows.Where(ct => ct.Date >= rangeStart && ct.Date < rangeEndExclusive).ToList();

        return Ok(new ShopExpensesSummaryDto(
            CurrentBalanceUsd: decimal.Round(currentBalance, 2, MidpointRounding.AwayFromZero),
            TodayExpensesUsd: decimal.Round(todayRows.Sum(r => r.Amount), 2, MidpointRounding.AwayFromZero),
            TodayExpensesSyp: todayRows.Sum(r => ToSyp(r.Amount, r.Currency, r.OriginalAmount)),
            MonthExpensesUsd: decimal.Round(monthRows.Sum(r => r.Amount), 2, MidpointRounding.AwayFromZero),
            MonthExpensesSyp: monthRows.Sum(r => ToSyp(r.Amount, r.Currency, r.OriginalAmount)),
            FilteredExpensesUsd: decimal.Round(filteredRows.Sum(r => r.Amount), 2, MidpointRounding.AwayFromZero),
            FilteredExpensesSyp: filteredRows.Sum(r => ToSyp(r.Amount, r.Currency, r.OriginalAmount)),
            ActiveExchangeRate: activeRate,
            FilteredCount: filteredRows.Count));
    }

    [HttpPost]
    public async Task<ActionResult<ShopExpenseDto>> CreateExpense([FromBody] CreateShopExpenseRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "أدخل مبلغ مصروف صحيحاً أكبر من صفر." });
        if (string.IsNullOrWhiteSpace(request.Category))
            return BadRequest(new { message = "اختر تصنيف المصروف." });
        if (string.IsNullOrWhiteSpace(request.Description))
            return BadRequest(new { message = "أدخل وصفاً واضحاً للمصروف." });

        var currency = request.Currency?.Trim().ToUpperInvariant() ?? string.Empty;
        if (currency is not ("USD" or "SYP"))
            return BadRequest(new { message = "العملة المختارة غير مدعومة." });

        var date = (request.ExpenseDate ?? DateTime.Today).Date;
        if (date > DateTime.Today)
            return BadRequest(new { message = "لا يمكن تسجيل مصروف بتاريخ مستقبلي." });

        var userId = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var uid) ? uid : 0;
        if (userId <= 0)
            return Unauthorized(new { message = "تعذر تحديد المستخدم الحالي." });

        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable);

        decimal? rate = null;
        var amountInUsd = decimal.Round(request.Amount, 2, MidpointRounding.AwayFromZero);
        if (currency == "SYP")
        {
            var activeRate = await db.ExchangeRates
                .Where(r => r.IsActive)
                .OrderByDescending(r => r.EffectiveAt)
                .ThenByDescending(r => r.Id)
                .Select(r => r.USDToSYP)
                .FirstOrDefaultAsync();
            if (activeRate <= 0)
                return BadRequest(new { message = "لا يوجد سعر صرف نشط. حدّث سعر الصرف قبل تسجيل مصروف بالليرة." });

            rate = activeRate;
            amountInUsd = decimal.Round(request.Amount / activeRate, 2, MidpointRounding.AwayFromZero);
        }

        var totalIncome = await db.CashTransactions
            .Where(ct => ct.Type == CashTransactionTypes.IncomeEn || ct.Type == CashTransactionTypes.IncomeAr)
            .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        var totalExpenses = await db.CashTransactions
            .Where(ct => ct.Type == CashTransactionTypes.ExpenseEn || ct.Type == CashTransactionTypes.ExpenseAr)
            .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        var currentBalance = totalIncome - totalExpenses;
        if (amountInUsd > currentBalance)
            return BadRequest(new { message = $"رصيد الصندوق غير كافٍ. المتاح {currentBalance:N2} USD، وقيمة المصروف {amountInUsd:N2} USD." });

        var entity = new CashTransactionEntity
        {
            Date = date == DateTime.Today ? DateTime.Now : date,
            Type = CashTransactionTypes.ExpenseAr,
            Amount = amountInUsd,
            OriginalAmount = decimal.Round(request.Amount, 2, MidpointRounding.AwayFromZero),
            Currency = currency,
            ExchangeRateAtTransaction = rate,
            ExpenseCategory = request.Category.Trim(),
            PaidTo = string.IsNullOrWhiteSpace(request.PaidTo) ? null : request.PaidTo.Trim(),
            ReferenceNumber = string.IsNullOrWhiteSpace(request.ReferenceNumber) ? null : request.ReferenceNumber.Trim(),
            RecordedByUserId = userId,
            Description = request.Description.Trim()
        };

        db.CashTransactions.Add(entity);
        await db.SaveChangesAsync();
        await transaction.CommitAsync();

        var recorderName = User.FindFirstValue("fullName") ?? User.FindFirstValue(ClaimTypes.Name);
        var dto = new ShopExpenseDto(
            entity.Id,
            entity.Date,
            entity.Amount,
            entity.OriginalAmount,
            entity.Currency,
            entity.ExchangeRateAtTransaction,
            entity.ExpenseCategory!,
            entity.Description,
            entity.PaidTo,
            entity.ReferenceNumber,
            recorderName);

        return Ok(dto);
    }

    [HttpDelete("{id:int}")]
    public async Task<IActionResult> DeleteExpense(int id)
    {
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable);
        var expense = await db.CashTransactions.FirstOrDefaultAsync(ct =>
            ct.Id == id &&
            (ct.Type == CashTransactionTypes.ExpenseAr || ct.Type == CashTransactionTypes.ExpenseEn) &&
            ct.ExpenseCategory != null);

        if (expense == null)
            return NotFound(new { message = "المصروف غير موجود أو لا يمكن حذفه من هذا القسم." });

        db.CashTransactions.Remove(expense);
        await db.SaveChangesAsync();
        await transaction.CommitAsync();
        return NoContent();
    }
}

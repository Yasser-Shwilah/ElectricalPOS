using ElectricalPOS.Models;
using Microsoft.EntityFrameworkCore;
using System.Data;

namespace ElectricalPOS.Services
{
    public class CashTransactionService
    {
        public async Task<List<CashTransaction>> GetAllCashTransactionsAsync(int? year = null)
        {
            using var context = new ElectricalPOSContext();
            var query = context.CashTransactions.AsNoTracking().AsQueryable();
            if (year.HasValue)
            {
                var start = new DateTime(year.Value, 1, 1);
                var end = start.AddYears(1);
                query = query.Where(ct => ct.Date >= start && ct.Date < end);
            }
            return await query.OrderByDescending(ct => ct.Date).ToListAsync();
        }

        public async Task<List<CashTransaction>> GetCashTransactionsByDateRangeAsync(DateTime startDate, DateTime endDate)
        {
            using var context = new ElectricalPOSContext();
            var start = startDate.Date;
            var endExclusive = endDate.Date.AddDays(1);
            return await context.CashTransactions
                .AsNoTracking()
                .Where(ct => ct.Date >= start && ct.Date < endExclusive)
                .OrderByDescending(ct => ct.Date)
                .ToListAsync();
        }

        public async Task<List<CashTransaction>> GetShopExpensesAsync(DateTime startDate, DateTime endDate)
        {
            using var context = new ElectricalPOSContext();
            var start = startDate.Date;
            var endExclusive = endDate.Date.AddDays(1);
            return await context.CashTransactions
                .AsNoTracking()
                .Include(ct => ct.RecordedBy)
                .Where(ct => ct.Type == "مصروف"
                    && ct.ExpenseCategory != null
                    && ct.Date >= start
                    && ct.Date < endExclusive)
                .OrderByDescending(ct => ct.Date)
                .ThenByDescending(ct => ct.Id)
                .ToListAsync();
        }

        public async Task<(bool Success, string Message)> AddShopExpenseAsync(
            User administrator,
            decimal originalAmount,
            string currency,
            string category,
            string description,
            string? paidTo,
            string? referenceNumber,
            DateTime expenseDate)
        {
            if (!string.Equals(administrator.Role, "Admin", StringComparison.OrdinalIgnoreCase))
                return (false, "تسجيل مصروفات المحل متاح لمدير النظام فقط.");
            originalAmount = decimal.Round(originalAmount, 2, MidpointRounding.AwayFromZero);
            if (originalAmount <= 0)
                return (false, "يجب أن يكون مبلغ المصروف أكبر من صفر.");
            if (string.IsNullOrWhiteSpace(category) || string.IsNullOrWhiteSpace(description))
                return (false, "يرجى اختيار تصنيف المصروف وإدخال بيان واضح.");
            if (category.Trim().Length > 100 || description.Trim().Length > 500
                || (paidTo?.Trim().Length ?? 0) > 200 || (referenceNumber?.Trim().Length ?? 0) > 100)
                return (false, "تجاوز أحد الحقول الحد المسموح لطوله.");
            if (currency is not ("USD" or "SYP"))
                return (false, "العملة المختارة غير مدعومة.");
            if (expenseDate.Date > DateTime.Today)
                return (false, "لا يمكن تسجيل مصروف بتاريخ مستقبلي.");

            using var context = new ElectricalPOSContext();
            await using var transaction = await context.Database.BeginTransactionAsync(IsolationLevel.Serializable);

            decimal? rate = null;
            decimal amountInUsd = originalAmount;
            if (currency == "SYP")
            {
                var activeRate = await context.ExchangeRates
                    .Where(r => r.IsActive)
                    .OrderByDescending(r => r.EffectiveAt)
                    .ThenByDescending(r => r.Id)
                    .FirstOrDefaultAsync();
                if (activeRate == null || activeRate.USDToSYP <= 0)
                    return (false, "لا يوجد سعر صرف نشط. حدّث سعر الصرف قبل تسجيل مصروف بالليرة.");

                rate = activeRate.USDToSYP;
                amountInUsd = new CurrencyService().ConvertSypToUsd(originalAmount, rate.Value);
            }

            var totalIncome = await context.CashTransactions
                .Where(ct => ct.Type == "إيراد")
                .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
            var totalExpenses = await context.CashTransactions
                .Where(ct => ct.Type == "مصروف")
                .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
            var currentBalance = totalIncome - totalExpenses;
            if (amountInUsd > currentBalance)
                return (false, $"رصيد الصندوق غير كافٍ. المتاح {currentBalance:N2} USD، وقيمة المصروف {amountInUsd:N2} USD.");

            var now = DateTime.Now;
            context.CashTransactions.Add(new CashTransaction
            {
                Date = expenseDate.Date == DateTime.Today ? now : expenseDate.Date,
                Type = "مصروف",
                Amount = amountInUsd,
                OriginalAmount = decimal.Round(originalAmount, 2, MidpointRounding.AwayFromZero),
                Currency = currency,
                ExchangeRateAtTransaction = rate,
                ExpenseCategory = category.Trim(),
                PaidTo = string.IsNullOrWhiteSpace(paidTo) ? null : paidTo.Trim(),
                ReferenceNumber = string.IsNullOrWhiteSpace(referenceNumber) ? null : referenceNumber.Trim(),
                RecordedByUserId = administrator.Id,
                Description = description.Trim()
            });

            await context.SaveChangesAsync();
            await transaction.CommitAsync();
            return (true, "تم تسجيل المصروف وخصمه من رصيد الصندوق.");
        }

        public async Task<(bool Success, string Message)> DeleteShopExpenseAsync(int id, User administrator)
        {
            if (!string.Equals(administrator.Role, "Admin", StringComparison.OrdinalIgnoreCase))
                return (false, "حذف مصروفات المحل متاح لمدير النظام فقط.");

            using var context = new ElectricalPOSContext();
            await using var transaction = await context.Database.BeginTransactionAsync(IsolationLevel.Serializable);
            var expense = await context.CashTransactions.FirstOrDefaultAsync(ct =>
                ct.Id == id && ct.Type == "مصروف" && ct.ExpenseCategory != null);
            if (expense == null)
                return (false, "المصروف غير موجود أو لا يمكن حذفه من هذا القسم.");

            context.CashTransactions.Remove(expense);
            await context.SaveChangesAsync();
            await transaction.CommitAsync();
            return (true, "تم حذف المصروف وإعادة قيمته إلى رصيد الصندوق.");
        }

        public async Task<bool> AddCashTransactionAsync(CashTransaction transaction)
        {
            try
            {
                using var context = new ElectricalPOSContext();
                if (string.IsNullOrWhiteSpace(transaction.Currency))
                    transaction.Currency = "USD";
                if (transaction.OriginalAmount == 0)
                    transaction.OriginalAmount = transaction.Amount;
                if (transaction.Currency == "USD")
                    transaction.ExchangeRateAtTransaction = null;
                context.CashTransactions.Add(transaction);
                await context.SaveChangesAsync();
                return true;
            }
            catch
            {
                return false;
            }
        }

        public async Task<bool> DeleteCashTransactionAsync(int id)
        {
            try
            {
                using var context = new ElectricalPOSContext();
                var transaction = await context.CashTransactions.FindAsync(id);
                if (transaction != null)
                {
                    context.CashTransactions.Remove(transaction);
                    await context.SaveChangesAsync();
                    return true;
                }
                return false;
            }
            catch
            {
                return false;
            }
        }

        public async Task<decimal> GetTodayIncomeAsync(DateTime date)
        {
            using var context = new ElectricalPOSContext();
            var start = date.Date;
            var endExclusive = start.AddDays(1);
            return await context.CashTransactions
                .Where(ct => ct.Date >= start && ct.Date < endExclusive && ct.Type == "إيراد")
                .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        }

        public async Task<decimal> GetTotalIncomeAsync(DateTime? startDate = null, DateTime? endDate = null)
        {
            using var context = new ElectricalPOSContext();
            var query = context.CashTransactions.Where(ct => ct.Type == "إيراد");

            if (startDate.HasValue)
                query = query.Where(ct => ct.Date >= startDate.Value);
            if (endDate.HasValue)
                query = query.Where(ct => ct.Date <= endDate.Value);

            return await query.SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        }

        public async Task<decimal> GetTotalExpenseAsync(DateTime? startDate = null, DateTime? endDate = null)
        {
            using var context = new ElectricalPOSContext();
            var query = context.CashTransactions.Where(ct => ct.Type == "مصروف");

            if (startDate.HasValue)
                query = query.Where(ct => ct.Date >= startDate.Value);
            if (endDate.HasValue)
                query = query.Where(ct => ct.Date <= endDate.Value);

            return await query.SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        }

        public async Task<decimal> GetCurrentCashBalanceAsync()
        {
            using var context = new ElectricalPOSContext();
            var income = await context.CashTransactions
                .Where(t => t.Type == "إيراد")
                .SumAsync(t => (decimal?)t.Amount) ?? 0m;
            var expense = await context.CashTransactions
                .Where(t => t.Type == "مصروف")
                .SumAsync(t => (decimal?)t.Amount) ?? 0m;

            return income - expense;
        }

        public async Task<decimal> GetTodayExpenseAsync(DateTime date)
        {
            using var context = new ElectricalPOSContext();
            var start = date.Date;
            var endExclusive = start.AddDays(1);
            return await context.CashTransactions
                .Where(ct => ct.Date >= start && ct.Date < endExclusive && ct.Type == "مصروف")
                .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        }

        public async Task<decimal> GetMonthlyExpenseAsync(DateTime date)
        {
            using var context = new ElectricalPOSContext();
            var startOfMonth = new DateTime(date.Year, date.Month, 1);
            var startOfNextMonth = startOfMonth.AddMonths(1);
            return await context.CashTransactions
                .Where(ct => ct.Date >= startOfMonth && ct.Date < startOfNextMonth && ct.Type == "مصروف")
                .SumAsync(ct => (decimal?)ct.Amount) ?? 0m;
        }

        public async Task<decimal> GetYearlyIncomeAsync(DateTime date)
        {
            using var context = new ElectricalPOSContext();
            var startOfYear = new DateTime(date.Year, 1, 1);
            var startOfNextYear = startOfYear.AddYears(1);
            return await context.CashTransactions
                .Where(ct => ct.Date >= startOfYear && ct.Date < startOfNextYear && ct.Type == "إيراد")
                .SumAsync(ct => ct.Amount);
        }

        public async Task<decimal> GetYearlyExpenseAsync(DateTime date)
        {
            using var context = new ElectricalPOSContext();
            var startOfYear = new DateTime(date.Year, 1, 1);
            var startOfNextYear = startOfYear.AddYears(1);
            return await context.CashTransactions
                .Where(ct => ct.Date >= startOfYear && ct.Date < startOfNextYear && ct.Type == "مصروف")
                .SumAsync(ct => ct.Amount);
        }

        public async Task<decimal> GetYearlyProfitAsync(DateTime date)
        {
            using var context = new ElectricalPOSContext();
            var startOfYear = new DateTime(date.Year, 1, 1);
            var startOfNextYear = startOfYear.AddYears(1);
            return await context.Sales
                .Where(s => s.Date >= startOfYear && s.Date < startOfNextYear)
                .SumAsync(s => (decimal?)s.Profit) ?? 0m;
        }

        public async Task<Dictionary<string, decimal>> GetCashSummaryAsync()
        {
            var summary = new Dictionary<string, decimal>();
            var today = DateTime.Today;

            summary["TotalIncome"] = await GetYearlyIncomeAsync(today);
            summary["TotalExpense"] = await GetYearlyExpenseAsync(today);
            summary["CurrentBalance"] = await GetCurrentCashBalanceAsync();
            summary["TodayIncome"] = await GetTodayIncomeAsync(today);
            summary["TodayExpense"] = await GetTodayExpenseAsync(today);
            summary["MonthExpense"] = await GetMonthlyExpenseAsync(today);
            summary["YearlyProfit"] = await GetYearlyProfitAsync(today);

            return summary;
        }
    }
}

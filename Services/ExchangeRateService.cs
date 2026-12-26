using ElectricalPOS.Models;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Services
{
    public interface IExchangeRateService
    {
        Task<ExchangeRate?> GetActiveRateAsync();
        Task<List<ExchangeRate>> GetHistoryAsync();
        Task<(bool Success, string Message, ExchangeRate? Rate)> SetActiveRateAsync(User administrator, decimal rate, DateTime? effectiveAt = null);
    }

    public sealed class ExchangeRateService : IExchangeRateService
    {
        public async Task<ExchangeRate?> GetActiveRateAsync()
        {
            using var context = new ElectricalPOSContext();
            return await context.ExchangeRates
                .Include(r => r.CreatedBy)
                .Where(r => r.IsActive)
                .OrderByDescending(r => r.EffectiveAt)
                .ThenByDescending(r => r.Id)
                .FirstOrDefaultAsync();
        }

        public async Task<List<ExchangeRate>> GetHistoryAsync()
        {
            using var context = new ElectricalPOSContext();
            return await context.ExchangeRates
                .Include(r => r.CreatedBy)
                .OrderByDescending(r => r.EffectiveAt)
                .ThenByDescending(r => r.Id)
                .ToListAsync();
        }

        public async Task<(bool Success, string Message, ExchangeRate? Rate)> SetActiveRateAsync(
            User administrator,
            decimal rate,
            DateTime? effectiveAt = null)
        {
            if (!string.Equals(administrator.Role, "Admin", StringComparison.OrdinalIgnoreCase))
                return (false, "صلاحية تعديل سعر الصرف مخصصة لمدير النظام فقط.", null);
            if (rate <= 0)
                return (false, "سعر الصرف يجب أن يكون أكبر من صفر.", null);

            using var context = new ElectricalPOSContext();
            await using var transaction = await context.Database.BeginTransactionAsync();

            var activeRates = await context.ExchangeRates.Where(r => r.IsActive).ToListAsync();
            foreach (var active in activeRates)
                active.IsActive = false;

            var newRate = new ExchangeRate
            {
                USDToSYP = decimal.Round(rate, 6, MidpointRounding.AwayFromZero),
                EffectiveAt = effectiveAt ?? DateTime.Now,
                CreatedAt = DateTime.Now,
                CreatedByUserId = administrator.Id,
                IsActive = true
            };

            context.ExchangeRates.Add(newRate);
            await context.SaveChangesAsync();
            await transaction.CommitAsync();
            return (true, "تم تحديث سعر الصرف بنجاح.", newRate);
        }
    }
}

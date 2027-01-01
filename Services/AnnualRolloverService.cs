using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Services
{
    public sealed class AnnualRolloverService
    {
        private readonly StatisticsService _statisticsService = new();

        public async Task<(bool Success, string Message)> ProcessAtStartupAsync()
        {
            try
            {
                using var context = new Models.ElectricalPOSContext();
                await context.Database.CanConnectAsync();

                await _statisticsService.ArchiveCompletedYearsAsync();

                var prefs = UserPreferencesService.Load();
                var currentYear = DateTime.Today.Year;
                if (prefs.LastProcessedYear != currentYear)
                {
                    prefs.LastProcessedYear = currentYear;
                    UserPreferencesService.Save();
                }

                return (true, $"تم تجهيز سجل السنة الجديدة {currentYear} وتوفير أرشيف السنوات السابقة.");
            }
            catch (Exception ex)
            {
                return (false, $"تعذر تنفيذ التجهيز السنوي: {ex.Message}");
            }
        }
    }
}

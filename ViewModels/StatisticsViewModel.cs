using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Services;
using Newtonsoft.Json;
using Newtonsoft.Json.Linq;
using CommunityToolkit.Mvvm.Messaging;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class StatisticsViewModel : ObservableObject
    {
        private readonly StatisticsService _statisticsService = new();

        [ObservableProperty]
        private DashboardSummary? summary;

        [ObservableProperty]
        private bool isLoading = true;

        [ObservableProperty]
        private string selectedPeriod = "week";

        [ObservableProperty]
        private int selectedYear = DateTime.Today.Year;

        [ObservableProperty]
        private string availableYearsJson = "[]";

        [ObservableProperty]
        private string selectedDisplayCurrency;

        public List<string> Currencies { get; } = new() { "USD", "SYP" };

        private decimal? _displayRate;
        public decimal? DisplayRate => _displayRate;

        // Chart data as JSON strings for WebView2
        [ObservableProperty]
        private string last7DaysSalesJson = "[]";

        [ObservableProperty]
        private string last30DaysSalesJson = "[]";

        [ObservableProperty]
        private string last12MonthsSalesJson = "[]";

        [ObservableProperty]
        private string categorySalesJson = "[]";

        [ObservableProperty]
        private string profitByCategoryJson = "[]";

        [ObservableProperty]
        private string topSellingProductsJson = "[]";

        [ObservableProperty]
        private string topProfitableProductsJson = "[]";

        [ObservableProperty]
        private string inventoryStatusJson = "[]";

        public StatisticsViewModel()
        {
            var prefs = UserPreferencesService.Load();
            selectedDisplayCurrency = prefs.DisplayCurrency;
            _ = InitializeDisplayCurrencyAsync();
            _ = LoadDataAsync();
            // Register for reload messages
            WeakReferenceMessenger.Default.Register<ReloadStatisticsMessage>(this, (r, m) =>
            {
                // Reload asynchronously
                _ = LoadDataAsync();
            });
        }

        private async Task InitializeDisplayCurrencyAsync()
        {
            _displayRate = await new DisplayCurrencyService().GetActiveRateAsync();
        }

        partial void OnSelectedDisplayCurrencyChanged(string value)
        {
            UserPreferencesService.Save(displayCurrency: value);
        }

        [RelayCommand]
        private async Task LoadDataAsync()
        {
            try
            {
                IsLoading = true;

                var availableYears = await _statisticsService.GetAvailableYearsAsync();
                AvailableYearsJson = JsonConvert.SerializeObject(availableYears);

                if (!availableYears.Contains(SelectedYear))
                    SelectedYear = DateTime.Today.Year;

                if (SelectedYear != DateTime.Today.Year)
                {
                    var snapshotJson = await _statisticsService.GetYearSnapshotJsonAsync(SelectedYear);
                    if (string.IsNullOrWhiteSpace(snapshotJson))
                    {
                        await _statisticsService.ArchiveCompletedYearsAsync();
                        snapshotJson = await _statisticsService.GetYearSnapshotJsonAsync(SelectedYear);
                    }

                    if (!string.IsNullOrWhiteSpace(snapshotJson))
                    {
                        var snapshot = JObject.Parse(snapshotJson);
                        Summary = snapshot["summary"]?.ToObject<DashboardSummary>();

                        // Inventory indicators are always current; they are not yearly sales statistics.
                        var currentInventorySummaryTask = _statisticsService.GetDashboardSummaryAsync();
                        var currentInventoryByCategoryTask = _statisticsService.GetInventoryByCategoryAsync();
                        await Task.WhenAll(currentInventorySummaryTask, currentInventoryByCategoryTask);

                        if (Summary != null)
                        {
                            Summary.TotalProducts = currentInventorySummaryTask.Result.TotalProducts;
                            Summary.LowStockCount = currentInventorySummaryTask.Result.LowStockCount;
                            Summary.OutOfStockCount = currentInventorySummaryTask.Result.OutOfStockCount;
                        }

                        InventoryStatusJson = ConvertInventoryByCategoryToJson(currentInventoryByCategoryTask.Result);

                        Last7DaysSalesJson = snapshot["last7DaysSales"]?.ToString(Formatting.None) ?? "[]";
                        Last12MonthsSalesJson = snapshot["last12MonthsSales"]?.ToString(Formatting.None) ?? "[]";
                        CategorySalesJson = snapshot["categorySales"]?.ToString(Formatting.None) ?? "[]";
                        ProfitByCategoryJson = snapshot["profitByCategory"]?.ToString(Formatting.None) ?? "[]";
                        TopSellingProductsJson = snapshot["topSellingProducts"]?.ToString(Formatting.None) ?? "[]";
                        TopProfitableProductsJson = snapshot["topProfitableProducts"]?.ToString(Formatting.None) ?? "[]";
                        return;
                    }
                }

                // Load all data in parallel
                var summaryTask = _statisticsService.GetDashboardSummaryAsync();
                var last7DaysTask = _statisticsService.GetLast7DaysSalesAsync();
                var last30DaysTask = _statisticsService.GetLast30DaysSalesAsync();
                var last12MonthsTask = _statisticsService.GetMonthlySalesForYearAsync(SelectedYear);
                var categorySalesTask = _statisticsService.GetSalesByCategoryAsync(SelectedYear);
                var profitByCategoryTask = _statisticsService.GetProfitByCategoryAsync(SelectedYear);
                var topSellingTask = _statisticsService.GetTopSellingProductsAsync(year: SelectedYear);
                var topProfitableTask = _statisticsService.GetTopProfitableProductsAsync(year: SelectedYear);
                var inventoryByCategoryTask = _statisticsService.GetInventoryByCategoryAsync();

                await Task.WhenAll(
                    summaryTask,
                    last7DaysTask,
                    last30DaysTask,
                    last12MonthsTask,
                    categorySalesTask,
                    profitByCategoryTask,
                    topSellingTask,
                    topProfitableTask,
                    inventoryByCategoryTask
                );

                Summary = summaryTask.Result;
                Last7DaysSalesJson = ConvertDailySalesToJson(last7DaysTask.Result);
                Last30DaysSalesJson = ConvertDailySalesToJson(last30DaysTask.Result);
                Last12MonthsSalesJson = ConvertMonthlySalesToJson(last12MonthsTask.Result);
                CategorySalesJson = ConvertCategorySalesToJson(categorySalesTask.Result);
                ProfitByCategoryJson = ConvertCategorySalesToJson(profitByCategoryTask.Result);
                TopSellingProductsJson = ConvertTopProductsToJson(topSellingTask.Result);
                TopProfitableProductsJson = ConvertTopProductsToJson(topProfitableTask.Result);
                InventoryStatusJson = ConvertInventoryByCategoryToJson(inventoryByCategoryTask.Result);
            }
            catch (Exception ex)
            {
                System.Diagnostics.Debug.WriteLine($"Error loading statistics: {ex.Message}");
                NotificationService.ShowError($"حدث خطأ في تحميل الإحصائيات: {ex.Message}", "خطأ");
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        public void ChangeYear(int year)
        {
            if (year <= 0 || year == SelectedYear)
                return;

            SelectedYear = year;
            _ = LoadDataAsync();
        }

        [RelayCommand]
        private void ChangePeriod(string period)
        {
            SelectedPeriod = period;
            LoadDataAsync();
        }

        // JSON Conversion helpers
        private string ConvertDailySalesToJson(List<DailySalesData> data)
        {
            var result = data.Select(d => new
            {
                date = d.DateString,
                dayName = d.DayName,
                sales = d.Sales,
                profit = d.Profit,
                count = d.Count
            }).ToList();
            return JsonConvert.SerializeObject(result);
        }

        private string ConvertMonthlySalesToJson(List<MonthlySalesData> data)
        {
            var result = data.Select(d => new
            {
                year = d.Year,
                month = d.Month,
                monthName = d.MonthName,
                sales = d.Sales,
                profit = d.Profit,
                count = d.Count
            }).ToList();
            return JsonConvert.SerializeObject(result);
        }

        private string ConvertCategorySalesToJson(List<CategorySalesData> data)
        {
            var result = data.Select(d => new
            {
                name = d.CategoryName,
                value = d.Sales
            }).ToList();
            return JsonConvert.SerializeObject(result);
        }

        private string ConvertTopProductsToJson(List<TopProductData> data)
        {
            var result = data.Select(d => new
            {
                name = d.ProductName,
                quantity = d.Quantity,
                amount = d.Amount
            }).ToList();
            return JsonConvert.SerializeObject(result);
        }

        private string ConvertInventoryByCategoryToJson(List<CategoryInventoryData> data)
        {
            var result = data.Select(category => new
            {
                name = category.CategoryName,
                value = category.Quantity
            });
            return JsonConvert.SerializeObject(result);
        }
    }
}

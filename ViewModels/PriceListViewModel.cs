using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows.Threading;

namespace ElectricalPOS.ViewModels
{
    public partial class PriceListViewModel : ObservableObject
    {
        private readonly ProductService _productService = new();
        private readonly ExchangeRateService _exchangeRateService = new();
        private readonly CurrencyService _currencyService = new();
        private readonly DispatcherTimer _searchDebounceTimer;
        private readonly List<PriceListEntry> _allProducts = new();
        private const int PageSize = 50;
        private decimal? _usdToSypRate;

        public ObservableCollection<PriceListEntry> Products { get; } = new();
        public List<string> Currencies { get; } = new() { "USD", "SYP" };

        [ObservableProperty]
        private string searchText = string.Empty;

        [ObservableProperty]
        private string selectedCurrency = "SYP";

        [ObservableProperty]
        private string statusMessage = string.Empty;

        [ObservableProperty]
        private int currentPage = 1;

        [ObservableProperty]
        private int totalPages = 1;

        [ObservableProperty]
        private int filteredCount;

        [ObservableProperty]
        private string pageInfo = string.Empty;

        public PriceListViewModel()
        {
            _searchDebounceTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(250) };
            _searchDebounceTimer.Tick += (_, _) =>
            {
                _searchDebounceTimer.Stop();
                CurrentPage = 1;
                UpdatePage();
            };
            _ = LoadProductsAsync();
        }

        partial void OnSearchTextChanged(string value)
        {
            _searchDebounceTimer.Stop();
            _searchDebounceTimer.Start();
        }

        partial void OnSelectedCurrencyChanged(string value) => UpdateDisplayedPrices();

        private async Task LoadProductsAsync()
        {
            try
            {
                var productsTask = _productService.GetAllProductsAsync();
                var exchangeRateTask = _exchangeRateService.GetActiveRateAsync();
                await Task.WhenAll(productsTask, exchangeRateTask);

                _usdToSypRate = exchangeRateTask.Result?.USDToSYP;
                _allProducts.Clear();
                _allProducts.AddRange(productsTask.Result
                    .OrderBy(p => p.Name)
                    .Select(product => new PriceListEntry(product)));

                UpdateDisplayedPrices();
            }
            catch (Exception ex)
            {
                StatusMessage = $"تعذر تحميل لائحة الأسعار: {ex.Message}";
            }
        }

        private void UpdateDisplayedPrices()
        {
            var isSyp = string.Equals(SelectedCurrency, "SYP", StringComparison.OrdinalIgnoreCase);
            if (isSyp && (!_usdToSypRate.HasValue || _usdToSypRate.Value <= 0))
            {
                foreach (var product in _allProducts)
                    product.DisplaySalePrice = "غير متاح";

                StatusMessage = "لا يوجد سعر صرف نشط؛ أسعار الليرة غير متاحة. اختر USD أو حدّث سعر الصرف.";
                UpdatePage();
                return;
            }

            StatusMessage = string.Empty;
            var currency = isSyp ? CurrencyCode.SYP : CurrencyCode.USD;
            foreach (var product in _allProducts)
            {
                var price = isSyp
                    ? _currencyService.ConvertUsdToSyp(product.SalePrice, _usdToSypRate!.Value)
                    : product.SalePrice;
                product.DisplaySalePrice = _currencyService.Format(price, currency);
            }

            UpdatePage();
        }

        [RelayCommand(CanExecute = nameof(CanGoToPreviousPage))]
        private void PreviousPage()
        {
            CurrentPage--;
            UpdatePage();
        }

        private bool CanGoToPreviousPage() => CurrentPage > 1;

        [RelayCommand(CanExecute = nameof(CanGoToNextPage))]
        private void NextPage()
        {
            CurrentPage++;
            UpdatePage();
        }

        private bool CanGoToNextPage() => CurrentPage < TotalPages;

        private void UpdatePage()
        {
            var matchingProducts = _allProducts.AsEnumerable();
            if (!string.IsNullOrWhiteSpace(SearchText))
            {
                matchingProducts = matchingProducts.Where(product =>
                    product.Name.Contains(SearchText, StringComparison.CurrentCultureIgnoreCase)
                    || product.Category.Contains(SearchText, StringComparison.CurrentCultureIgnoreCase)
                    || product.ModelNumber.Contains(SearchText, StringComparison.CurrentCultureIgnoreCase));
            }

            var results = matchingProducts.ToList();
            FilteredCount = results.Count;
            TotalPages = Math.Max(1, (int)Math.Ceiling(FilteredCount / (double)PageSize));
            CurrentPage = Math.Clamp(CurrentPage, 1, TotalPages);

            Products.Clear();
            foreach (var product in results.Skip((CurrentPage - 1) * PageSize).Take(PageSize))
                Products.Add(product);

            PageInfo = $"الصفحة {CurrentPage} من {TotalPages} — عدد النتائج: {FilteredCount}";
            PreviousPageCommand.NotifyCanExecuteChanged();
            NextPageCommand.NotifyCanExecuteChanged();
        }
    }

    public sealed class PriceListEntry : ObservableObject
    {
        private string displaySalePrice = string.Empty;

        public string Name { get; }
        public string Category { get; }
        public string ModelNumber { get; }
        public int RemainingQuantity { get; }
        public decimal SalePrice { get; }

        public string DisplaySalePrice
        {
            get => displaySalePrice;
            set => SetProperty(ref displaySalePrice, value);
        }

        public PriceListEntry(Product product)
        {
            Name = product.Name;
            Category = product.Category?.Name ?? string.Empty;
            ModelNumber = product.ModelNumber ?? string.Empty;
            RemainingQuantity = product.Quantity;
            SalePrice = product.SalePrice;
        }
    }
}

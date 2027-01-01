using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class InventoryViewModel : ObservableObject
    {
        private readonly StockMovementService _stockMovementService = new();
        private readonly ProductService _productService = new();

        [ObservableProperty]
        private ObservableCollection<Product> products = new();

        [ObservableProperty]
        private ObservableCollection<StockMovement> stockMovements = new();

        [ObservableProperty]
        private Product? selectedProduct;

        [ObservableProperty]
        private StockMovement? selectedMovement;

        [ObservableProperty]
        private int adjustmentQuantity;

        [ObservableProperty]
        private string adjustmentReason = string.Empty;

        [ObservableProperty]
        private string selectedMovementType = "Purchase";

        [ObservableProperty]
        private int lowStockThreshold = 10;

        [ObservableProperty]
        private ObservableCollection<Product> lowStockProducts = new();

        [ObservableProperty]
        private decimal totalStockValue;

        [ObservableProperty]
        private string displayTotalStockValue = string.Empty;

        [ObservableProperty]
        private int totalProductsQuantity;

        [ObservableProperty]
        private bool showLowStockAlert;

        [ObservableProperty]
        private bool isAdjustmentMode;

        [ObservableProperty]
        private string selectedDisplayCurrency;

        public List<string> Currencies { get; } = new() { "USD", "SYP" };
        public List<string> MovementTypes { get; } = new() { "شراء", "بيع", "تسوية" };
        private decimal? _displayRate;

        public InventoryViewModel()
        {
            var prefs = UserPreferencesService.Load();
            selectedDisplayCurrency = prefs.DisplayCurrency;
            _ = InitializeDisplayCurrencyAsync();
            LoadDataAsync();
        }

        private async Task InitializeDisplayCurrencyAsync()
        {
            _displayRate = await new DisplayCurrencyService().GetActiveRateAsync();
            UpdateDisplayedPrices();
        }

        partial void OnSelectedDisplayCurrencyChanged(string value)
        {
            UserPreferencesService.Save(displayCurrency: value);
            UpdateDisplayedPrices();
        }

        private void UpdateDisplayedPrices()
        {
            var service = new DisplayCurrencyService();
            foreach (var product in Products)
            {
                product.DisplayPurchasePrice = service.FormatUsd(product.PurchasePrice, SelectedDisplayCurrency, _displayRate);
                product.DisplaySalePrice = service.FormatUsd(product.SalePrice, SelectedDisplayCurrency, _displayRate);
            }
            DisplayTotalStockValue = service.FormatUsd(TotalStockValue, SelectedDisplayCurrency, _displayRate);
        }

        private async void LoadDataAsync()
        {
            try
            {
                await Task.WhenAll(LoadProductsAsync(), LoadStockMovementsAsync());
                RefreshInventorySummary();
            }
            catch (Exception ex)
            {
                NotificationService.ShowError($"تعذّر تحميل بيانات المخزون: {ex.Message}", "خطأ في تحميل المخزون");
            }
        }

        private void RefreshInventorySummary()
        {
            TotalStockValue = Products.Sum(p => p.Quantity * p.PurchasePrice);
            UpdateDisplayedPrices();
            LowStockProducts.Clear();
            foreach (var product in Products.Where(p => p.Quantity <= LowStockThreshold))
            {
                LowStockProducts.Add(product);
            }
            ShowLowStockAlert = LowStockProducts.Count > 0;
        }

        [RelayCommand]
        private async Task LoadProductsAsync()
        {
            var productList = await _productService.GetAllProductsAsync();
            Products.Clear();
            foreach (var product in productList)
            {
                Products.Add(product);
            }
            UpdateDisplayedPrices();
            TotalProductsQuantity = Products.Sum(p => p.Quantity);
        }

        [RelayCommand]
        private async Task LoadStockMovementsAsync()
        {
            var movements = await _stockMovementService.GetAllStockMovementsAsync(DateTime.Today.Year);
            StockMovements.Clear();
            foreach (var movement in movements)
            {
                StockMovements.Add(movement);
            }
        }

        [RelayCommand]
        private async Task FilterMovementsByTypeAsync()
        {
            if (string.IsNullOrEmpty(SelectedMovementType))
            {
                await LoadStockMovementsAsync();
            }
            else
            {
                var movements = (await _stockMovementService.GetMovementsByTypeAsync(SelectedMovementType))
                    .Where(m => m.Date.Year == DateTime.Today.Year)
                    .ToList();
                StockMovements.Clear();
                foreach (var movement in movements)
                {
                    StockMovements.Add(movement);
                }
            }
        }

        [RelayCommand]
        private async Task CheckLowStockAsync()
        {
            var lowStock = await _stockMovementService.GetLowStockProductsAsync(LowStockThreshold);
            LowStockProducts.Clear();
            foreach (var kvp in lowStock)
            {
                var product = Products.FirstOrDefault(p => p.Name == kvp.Key);
                if (product != null)
                {
                    LowStockProducts.Add(product);
                }
            }
            ShowLowStockAlert = LowStockProducts.Count > 0;
        }

        [RelayCommand]
        private async Task CalculateStockValueAsync()
        {
            TotalStockValue = await _stockMovementService.GetTotalStockValueAsync();
            UpdateDisplayedPrices();
        }

        [RelayCommand]
        private void StartAdjustment()
        {
            if (SelectedProduct == null)
            {
                NotificationService.ShowWarning("Please select a product", "Validation Error");
                return;
            }
            IsAdjustmentMode = true;
        }

        [RelayCommand]
        private async Task PerformAdjustmentAsync()
        {
            if (SelectedProduct == null)
            {
                NotificationService.ShowWarning("Please select a product", "Validation Error");
                return;
            }

            if (string.IsNullOrWhiteSpace(AdjustmentReason))
            {
                NotificationService.ShowWarning("Please enter a reason for the adjustment", "Validation Error");
                return;
            }

            var success = await _stockMovementService.PerformStockAdjustmentAsync(
                SelectedProduct.Id, 
                AdjustmentQuantity, 
                AdjustmentReason);

            if (success)
            {
                NotificationService.ShowSuccess($"Stock adjusted successfully!\nProduct: {SelectedProduct.Name}\nAdjustment: {AdjustmentQuantity}\nNew Quantity: {SelectedProduct.Quantity + AdjustmentQuantity}", "Success");
                ClearAdjustmentForm();
                await LoadProductsAsync();
                await LoadStockMovementsAsync();
                await CalculateStockValueAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to adjust stock", "Error");
            }
        }

        [RelayCommand]
        private async Task PerformStockTakeAsync()
        {
            var result = Views.ModernConfirmDialog.Show("This will open a stock take dialog where you can enter actual quantities.\nContinue?", "Stock Take", "تأكيد", "إلغاء", Views.ConfirmDialogKind.Warning);

            if (result)
            {
                NotificationService.ShowInfo("Stock take feature - Please update quantities directly in the products list", "Info");
            }
        }

        [RelayCommand]
        private void ViewProductMovements()
        {
            if (SelectedProduct != null)
            {
                LoadProductMovementsAsync(SelectedProduct.Id);
            }
        }

        private async void LoadProductMovementsAsync(int productId)
        {
            var movements = await _stockMovementService.GetProductStockMovementsAsync(productId);
            StockMovements.Clear();
            foreach (var movement in movements)
            {
                StockMovements.Add(movement);
            }
        }

        private void ClearAdjustmentForm()
        {
            AdjustmentQuantity = 0;
            AdjustmentReason = string.Empty;
            IsAdjustmentMode = false;
        }

        [RelayCommand]
        private void CancelAdjustment()
        {
            ClearAdjustmentForm();
        }
    }
}

using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using CommunityToolkit.Mvvm.Messaging;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Collections.Specialized;
using System;
using System.ComponentModel;
using System.Linq;
using System.Windows.Data;
using System.Windows.Threading;

namespace ElectricalPOS.ViewModels
{
    public partial class SalesViewModel : ObservableObject
    {
        private readonly InvoiceService _invoiceService = new();
        private readonly ProductService _productService = new();
        private readonly CashTransactionService _cashTransactionService = new();
        private readonly ExchangeRateService _exchangeRateService = new();
        private readonly CurrencyService _currencyService = new();
        private readonly HashSet<CartItem> _observedCartItems = new();
        private decimal _usdToSypRate;
        private string _cartCurrency = "SYP";
        private readonly User _currentUser;

        [ObservableProperty]
        private ObservableCollection<Product> products = new();

        // Filtered view used for autocomplete suggestions
        public ICollectionView FilteredProducts { get; private set; }

        [ObservableProperty]
        private string productSearchText = string.Empty;

        [ObservableProperty]
        private bool isProductDropDownOpen;

        [ObservableProperty]
        private ObservableCollection<CartItem> cartItems = new();

        [ObservableProperty]
        private ObservableCollection<Sale> sales = new();

        [ObservableProperty]
        private Product? selectedProduct;

        [ObservableProperty]
        private int quantity = 1;

        private decimal discount;

        public decimal Discount
        {
            get => discount;
            private set => SetProperty(ref discount, value);
        }

        [ObservableProperty]
        private decimal totalAmount;

        [ObservableProperty]
        private decimal finalAmount;

        [ObservableProperty]
        private string invoiceCurrency = "SYP";

        private string currencyLabel = "ل.س";

        public string CurrencyLabel
        {
            get => currencyLabel;
            set => SetProperty(ref currencyLabel, value);
        }

        public List<string> InvoiceCurrencies { get; } = new() { "USD", "SYP" };

        // Customer information
        [ObservableProperty]
        private string customerName = string.Empty;

        [ObservableProperty]
        private string customerPhone = string.Empty;

        // Current sale for printing
        [ObservableProperty]
        private Sale? lastCompletedSale;

        // Loading state
        [ObservableProperty]
        private bool isLoading;

        public SalesViewModel(User currentUser)
        {
            _currentUser = currentUser;
            CartItems.CollectionChanged += CartItems_CollectionChanged;
            // Initialize filtered view for Products collection
            FilteredProducts = CollectionViewSource.GetDefaultView(Products);
            FilteredProducts.Filter = obj =>
            {
                if (obj is not Product p) return false;
                if (string.IsNullOrWhiteSpace(ProductSearchText)) return true;
                return p.Name?.IndexOf(ProductSearchText, StringComparison.CurrentCultureIgnoreCase) >= 0;
            };

            _ = LoadDataAsync();
            _ = LoadExchangeRateAsync();
        }

        private async Task LoadExchangeRateAsync()
        {
            try
            {
                var rate = await _exchangeRateService.GetActiveRateAsync();
                _usdToSypRate = rate?.USDToSYP ?? 0m;
            }
            catch (Exception ex)
            {
                ElectricalPOS.Utilities.DatabaseLogger.LogError("Failed to load the active exchange rate", ex);
                NotificationService.ShowError($"تعذر تحميل سعر الصرف: {ex.Message}", "خطأ في تحميل البيانات");
            }
        }

        private async Task LoadDataAsync()
        {
            IsLoading = true;
            try
            {
                await LoadProductsAsync();
                await LoadSalesAsync();
            }
            catch (Exception ex)
            {
                ElectricalPOS.Utilities.DatabaseLogger.LogError("Failed to load sales screen data after login", ex);
                var message = ex.ToString().Contains("DiscountAmount", StringComparison.OrdinalIgnoreCase)
                    ? "قاعدة البيانات تحتاج إلى تحديث لدعم خصم كل منتج. أغلق البرنامج وشغّل الأمر: dotnet ef database update"
                    : $"تم تسجيل الدخول، لكن تعذر تحميل بيانات نقطة البيع: {ex.Message}";
                NotificationService.ShowError(message, "تعذر تحميل بيانات نقطة البيع", 10000);
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private async Task LoadProductsAsync()
        {
            var productList = await _productService.GetAllProductsAsync();
            Products.Clear();
            foreach (var product in productList.Where(p => p.Quantity > 0))
            {
                Products.Add(product);
            }
            // Refresh filtered view after loading products
            FilteredProducts.Refresh();
        }

        partial void OnProductSearchTextChanged(string value)
        {
            if (SelectedProduct != null && !string.Equals(SelectedProduct.Name, value, StringComparison.CurrentCultureIgnoreCase))
            {
                SelectedProduct = null;
            }

            FilteredProducts?.Refresh();
            IsProductDropDownOpen = !string.IsNullOrWhiteSpace(value) && FilteredProducts != null && FilteredProducts.Cast<object>().Any();
        }

        partial void OnSelectedProductChanged(Product? value)
        {
            if (value is null) return;

            // When a product is selected from the list, reflect it in the search text
            ProductSearchText = value.Name ?? string.Empty;
            // Close the dropdown after selection
            IsProductDropDownOpen = false;
        }

        partial void OnInvoiceCurrencyChanged(string value)
        {
            var isSyp = string.Equals(value, "SYP", StringComparison.OrdinalIgnoreCase);
            CurrencyLabel = isSyp ? "ل.س" : "USD";

            if (_usdToSypRate <= 0 || CartItems.Count == 0)
            {
                _cartCurrency = value;
                CalculateTotals();
                return;
            }

            var targetCurrency = isSyp ? "SYP" : "USD";
            if (!string.Equals(_cartCurrency, targetCurrency, StringComparison.OrdinalIgnoreCase))
            {
                ConvertCartToCurrency(isSyp);
                _cartCurrency = targetCurrency;
            }
        }

        private void ConvertCartToCurrency(bool toSyp)
        {
            foreach (var item in CartItems)
            {
                item.UnitPrice = toSyp
                    ? _currencyService.ConvertUsdToSyp(item.UnitPrice, _usdToSypRate)
                    : _currencyService.ConvertSypToUsd(item.UnitPrice, _usdToSypRate);
                item.DiscountAmount = toSyp
                    ? _currencyService.ConvertUsdToSyp(item.DiscountAmount, _usdToSypRate)
                    : _currencyService.ConvertSypToUsd(item.DiscountAmount, _usdToSypRate);
                item.RecalculateTotal();
            }

            CalculateTotals();
        }

        [RelayCommand]
        private async Task LoadSalesAsync()
        {
            var salesList = await _invoiceService.GetAllSalesAsync();
            Sales.Clear();
            foreach (var sale in salesList)
            {
                Sales.Add(sale);
            }
        }

        private void CartItems_CollectionChanged(object? sender, NotifyCollectionChangedEventArgs e)
        {
            foreach (var item in _observedCartItems.Where(item => !CartItems.Contains(item)).ToList())
            {
                item.PropertyChanged -= CartItem_PropertyChanged;
                _observedCartItems.Remove(item);
            }

            foreach (var item in CartItems)
            {
                if (_observedCartItems.Add(item))
                    item.PropertyChanged += CartItem_PropertyChanged;
            }

            CalculateTotals();
        }

        private void CartItem_PropertyChanged(object? sender, PropertyChangedEventArgs e)
        {
            CalculateTotals();
        }

        [RelayCommand]
        private void AddToCart()
        {
            if (SelectedProduct == null && !string.IsNullOrWhiteSpace(ProductSearchText))
            {
                SelectedProduct = Products.FirstOrDefault(product =>
                    string.Equals(product.Name, ProductSearchText, StringComparison.CurrentCultureIgnoreCase))
                    ?? Products.FirstOrDefault(product =>
                        product.Name?.Contains(ProductSearchText, StringComparison.CurrentCultureIgnoreCase) == true);
            }

            if (SelectedProduct == null || Quantity <= 0)
            {
                NotificationService.ShowWarning("الرجاء اختيار منتج وإدخال كمية صحيحة", "خطأ في التحقق");
                return;
            }

            if (Quantity > SelectedProduct.Quantity)
            {
                NotificationService.ShowWarning($"الكمية المتوفرة غير كافية. المتوفر: {SelectedProduct.Quantity}", "تنبيه المخزون");
                return;
            }

            var existingItem = CartItems.FirstOrDefault(i => i.ProductId == SelectedProduct.Id);
            if (existingItem != null)
            {
                // Check total quantity doesn't exceed available stock
                int newQuantity = existingItem.Quantity + Quantity;
                if (newQuantity > SelectedProduct.Quantity)
                {
                    NotificationService.ShowWarning($"الكمية الإجمالية تتجاوز المخزون المتوفر. المتوفر: {SelectedProduct.Quantity}", "تنبيه المخزون");
                    return;
                }
                existingItem.Quantity = newQuantity;
            }
            else
            {
                var unitPrice = SelectedProduct.SalePrice;
                    if (string.Equals(InvoiceCurrency, "SYP", StringComparison.OrdinalIgnoreCase) && _usdToSypRate > 0)
                        unitPrice = _currencyService.ConvertUsdToSyp(unitPrice, _usdToSypRate);

                    _cartCurrency = InvoiceCurrency;
                CartItems.Add(new CartItem
                {
                    ProductId = SelectedProduct.Id,
                    ProductName = SelectedProduct.Name,
                    Quantity = Quantity,
                    UnitPrice = unitPrice,
                    AvailableStock = SelectedProduct.Quantity
                });
            }

            CalculateTotals();
            Quantity = 1;
        }

        [RelayCommand]
        private void RemoveFromCart(CartItem item)
        {
            CartItems.Remove(item);
            CalculateTotals();
        }

        [RelayCommand]
        private async Task CompleteSaleAsync()
        {
            if (CartItems.Count == 0)
            {
                NotificationService.ShowWarning("السلة فارغة — أضف منتجاً واحداً على الأقل", "خطأ في التحقق");
                return;
            }

            if (CartItems.Any(item => item.DiscountAmount < 0 || item.DiscountAmount > item.TotalPrice))
            {
                NotificationService.ShowWarning("يجب ألا يتجاوز خصم أي منتج إجمالي سعره", "خطأ في الخصم");
                return;
            }

            // Validate cart items
            foreach (var item in CartItems)
            {
                var product = Products.FirstOrDefault(p => p.Id == item.ProductId);
                if (product == null)
                {
                    NotificationService.ShowError($"المنتج {item.ProductName} لم يعد متوفراً", "خطأ");
                    return;
                }
                if (item.Quantity > product.Quantity)
                {
                    NotificationService.ShowWarning($"كمية {item.ProductName} تتجاوز المخزون المتوفر ({product.Quantity})", "تنبيه المخزون");
                    return;
                }
                if (item.UnitPrice <= 0)
                {
                    NotificationService.ShowWarning($"سعر {item.ProductName} يجب أن يكون أكبر من صفر", "خطأ في السعر");
                    return;
                }
            }

            IsLoading = true;
            try
            {
                var sale = new Sale
                {
                    AccountantId = _currentUser.Id,
                    Discount = Discount
                };

                var saleItems = CartItems.Select(ci => new SaleItem
                {
                    ProductId = ci.ProductId,
                    Quantity = ci.Quantity,
                    UnitPrice = ci.UnitPrice,
                    TotalPrice = ci.TotalPrice,
                    DiscountAmount = ci.DiscountAmount
                }).ToList();

                var result = await _invoiceService.CreateInvoiceAsync(
                    sale, 
                    saleItems,
                    CustomerName,
                    CustomerPhone,
                    InvoiceCurrency);

                if (result.Success)
                {
                    LastCompletedSale = result.Sale;
                    var message = $"فاتورة رقم {result.Sale?.InvoiceNumber} — المجموع: {result.Sale?.TotalAmount:N2} {CurrencyLabel}";
                    NotificationService.ShowSuccess(message, "تم إتمام البيع بنجاح", 4500);
                    
                    ClearCart();
                    await LoadProductsAsync();
                    await LoadSalesAsync();
                    // Notify statistics viewmodels to refresh their data
                    try
                    {
                        WeakReferenceMessenger.Default.Send(new ReloadStatisticsMessage());
                    }
                    catch { }
                }
                else
                {
                    NotificationService.ShowError(result.Message, "تعذر إتمام البيع");
                }
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private void ClearCart()
        {
            CartItems.Clear();
            Discount = 0;
            CustomerName = string.Empty;
            CustomerPhone = string.Empty;
            InvoiceCurrency = "SYP";
            _cartCurrency = "SYP";
            CalculateTotals();
        }

        /// <summary>
        /// Updates a cart item's quantity when user edits it directly
        /// </summary>
        [RelayCommand]
        private void UpdateCartItemQuantity(CartItem item)
        {
            if (item.Quantity <= 0)
            {
                item.Quantity = 1;
            }
            
            // Check against available stock
            var product = Products.FirstOrDefault(p => p.Id == item.ProductId);
            if (product != null && item.Quantity > product.Quantity)
            {
                item.Quantity = product.Quantity;
                NotificationService.ShowWarning($"الكمية تتجاوز المخزون المتوفر ({product.Quantity})", "تنبيه المخزون");
            }
            
            CalculateTotals();
        }

        /// <summary>
        /// Updates a cart item's unit price when user edits it directly
        /// </summary>
        [RelayCommand]
        private void UpdateCartItemPrice(CartItem item)
        {
            if (item.UnitPrice < 0)
            {
                item.UnitPrice = 0;
            }
            CalculateTotals();
        }

        private void CalculateTotals()
        {
            TotalAmount = CartItems.Sum(i => i.TotalPrice);
            Discount = CartItems.Sum(i => i.DiscountAmount);
            FinalAmount = TotalAmount - Discount;
        }

        /// <summary>
        /// Gets sales summary for today
        /// </summary>
        public async Task<(decimal TotalSales, decimal TotalProfit, int Count)> GetTodaySummaryAsync()
        {
            var totalSales = await _invoiceService.GetTotalSalesTodayAsync();
            var totalProfit = await _invoiceService.GetTotalProfitTodayAsync();
            var count = await _invoiceService.GetSalesCountTodayAsync();
            return (totalSales, totalProfit, count);
        }
    }
}

using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using CommunityToolkit.Mvvm.Messaging;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;
using System;
using System.ComponentModel;
using System.Linq;
using System.Windows;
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

        [ObservableProperty]
        private decimal discount;

        [ObservableProperty]
        private decimal totalAmount;

        [ObservableProperty]
        private decimal finalAmount;

        [ObservableProperty]
        private string invoiceCurrency = "SYP";

        private string discountHint = "قيمة الخصم (ل.س)";
        private string currencyLabel = "ل.س";

        public string DiscountHint
        {
            get => discountHint;
            set => SetProperty(ref discountHint, value);
        }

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
            // Initialize filtered view for Products collection
            FilteredProducts = CollectionViewSource.GetDefaultView(Products);
            FilteredProducts.Filter = obj =>
            {
                if (obj is not Product p) return false;
                if (string.IsNullOrWhiteSpace(ProductSearchText)) return true;
                return p.Name?.IndexOf(ProductSearchText, StringComparison.CurrentCultureIgnoreCase) >= 0;
            };

            LoadDataAsync();
            _ = LoadExchangeRateAsync();
        }

        private async Task LoadExchangeRateAsync()
        {
            var rate = await _exchangeRateService.GetActiveRateAsync();
            _usdToSypRate = rate?.USDToSYP ?? 0m;
        }

        private async void LoadDataAsync()
        {
            IsLoading = true;
            try
            {
                await LoadProductsAsync();
                await LoadSalesAsync();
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
            DiscountHint = isSyp ? "قيمة الخصم (ل.س)" : "قيمة الخصم (USD)";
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
                item.RecalculateTotal();
            }

            Discount = toSyp
                ? _currencyService.ConvertUsdToSyp(Discount, _usdToSypRate)
                : _currencyService.ConvertSypToUsd(Discount, _usdToSypRate);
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
                MessageBox.Show("الرجاء اختيار منتج وإدخال الكمية", "خطأ في التحقق", 
                    MessageBoxButton.OK, MessageBoxImage.Warning);
                return;
            }

            if (Quantity > SelectedProduct.Quantity)
            {
                MessageBox.Show($"الكمية المتوفرة غير كافية. المتوفر: {SelectedProduct.Quantity}", "خطأ في المخزون", 
                    MessageBoxButton.OK, MessageBoxImage.Warning);
                return;
            }

            var existingItem = CartItems.FirstOrDefault(i => i.ProductId == SelectedProduct.Id);
            if (existingItem != null)
            {
                // Check total quantity doesn't exceed available stock
                int newQuantity = existingItem.Quantity + Quantity;
                if (newQuantity > SelectedProduct.Quantity)
                {
                    MessageBox.Show($"الكمية الإجمالية تتجاوز المخزون المتوفر. المتوفر: {SelectedProduct.Quantity}", "خطأ في المخزون", 
                        MessageBoxButton.OK, MessageBoxImage.Warning);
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
                MessageBox.Show("السلة فارغة", "خطأ في التحقق", MessageBoxButton.OK, MessageBoxImage.Warning);
                return;
            }

            if (FinalAmount < 0)
            {
                MessageBox.Show("قيمة الخصم تتجاوز المجموع الكلي", "خطأ في الخصم", MessageBoxButton.OK, MessageBoxImage.Warning);
                return;
            }

            // Validate cart items
            foreach (var item in CartItems)
            {
                var product = Products.FirstOrDefault(p => p.Id == item.ProductId);
                if (product == null)
                {
                    MessageBox.Show($"المنتج {item.ProductName} لم يعد متوفراً", "خطأ", MessageBoxButton.OK, MessageBoxImage.Error);
                    return;
                }
                if (item.Quantity > product.Quantity)
                {
                    MessageBox.Show($"كمية {item.ProductName} تتجاوز المخزون المتوفر ({product.Quantity})", "خطأ في المخزون", MessageBoxButton.OK, MessageBoxImage.Warning);
                    return;
                }
                if (item.UnitPrice <= 0)
                {
                    MessageBox.Show($"سعر {item.ProductName} يجب أن يكون أكبر من صفر", "خطأ في السعر", MessageBoxButton.OK, MessageBoxImage.Warning);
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
                    TotalPrice = ci.TotalPrice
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
                    var message = $"تم إتمام البيع بنجاح!\n" +
                                  $"رقم الفاتورة: {result.Sale?.InvoiceNumber}\n" +
                                  $"المجموع: {result.Sale?.TotalAmount:N2}";
                    
                    MessageBox.Show(message, "نجاح", MessageBoxButton.OK, MessageBoxImage.Information);
                    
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
                    MessageBox.Show(result.Message, "خطأ", MessageBoxButton.OK, MessageBoxImage.Error);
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
                MessageBox.Show($"الكمية تتجاوز المخزون المتوفر ({product.Quantity})", "تحذير", 
                    MessageBoxButton.OK, MessageBoxImage.Warning);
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

        partial void OnDiscountChanged(decimal value)
        {
            CalculateTotals();
        }

        private void CalculateTotals()
        {
            TotalAmount = CartItems.Sum(i => i.TotalPrice);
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

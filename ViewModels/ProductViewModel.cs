using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;
using System.ComponentModel;
using System.Windows.Data;
using System.Linq;
using System;
using System.Diagnostics;

namespace ElectricalPOS.ViewModels
{
    public partial class ProductViewModel : ObservableObject
    {
        private readonly ProductService _productService = new();
        private readonly CategoryService _categoryService = new();

        [ObservableProperty]
        private ObservableCollection<Product> products = new();

        [ObservableProperty]
        private ObservableCollection<Category> categories = new();

        [ObservableProperty]
        private Product? selectedProduct;

        [ObservableProperty]
        private int productsCount;

        // Search text for filtering products
        [ObservableProperty]
        private string productSearchText = string.Empty;

        // Filtered view for Products collection
        public ICollectionView FilteredProducts { get; private set; }

        [ObservableProperty]
        private string name = string.Empty;

        [ObservableProperty]
        private Category? selectedCategory;

        [ObservableProperty]
        private decimal purchasePrice;

        [ObservableProperty]
        private decimal salePrice;

        [ObservableProperty]
        private int quantity;

        [ObservableProperty]
        private string? modelNumber;

        [ObservableProperty]
        private bool isEditMode;

        [ObservableProperty]
        private string selectedDisplayCurrency;

        public List<string> Currencies { get; } = new() { "USD", "SYP" };
        private decimal? _displayRate;

        public ProductViewModel()
        {
            var prefs = UserPreferencesService.Load();
            selectedDisplayCurrency = prefs.DisplayCurrency;
            _ = InitializeDisplayCurrencyAsync();

            // Initialize filtered view for Products
            FilteredProducts = CollectionViewSource.GetDefaultView(Products);
            FilteredProducts.Filter = obj =>
            {
                if (obj is not Product p) return false;
                if (string.IsNullOrWhiteSpace(ProductSearchText)) return true;
                return p.Name?.IndexOf(ProductSearchText, StringComparison.CurrentCultureIgnoreCase) >= 0;
            };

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
        }

        private async void LoadDataAsync()
        {
            try
            {
                await Task.WhenAll(LoadProductsAsync(), LoadCategoriesAsync());
            }
            catch (Exception ex)
            {
                NotificationService.ShowError($"تعذّر تحميل بيانات المنتجات: {ex.Message}", "خطأ في تحميل المنتجات");
            }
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
            ProductsCount = productList.Count;
            UpdateDisplayedPrices();
            // Refresh filtered view after loading
            FilteredProducts?.Refresh();
        }

        partial void OnProductSearchTextChanged(string value)
        {
            // Refresh the filtered view whenever the search text changes
            FilteredProducts?.Refresh();
        }

        [RelayCommand]
        private void ClearSearch()
        {
            ProductSearchText = string.Empty;
            FilteredProducts?.Refresh();
        }

        [RelayCommand]
        private async Task LoadCategoriesAsync()
        {
            var categoryList = await _categoryService.GetAllCategoriesAsync();
            Categories.Clear();
            foreach (var category in categoryList)
            {
                Categories.Add(category);
            }
        }

        [RelayCommand]
        private async Task AddProductAsync()
        {
            if (string.IsNullOrWhiteSpace(Name) || SelectedCategory == null)
            {
                NotificationService.ShowWarning("Please fill all required fields", "Validation Error");
                return;
            }

            var product = new Product
            {
                Name = Name,
                CategoryId = SelectedCategory.Id,
                PurchasePrice = PurchasePrice,
                SalePrice = SalePrice,
                Quantity = Quantity,
                ModelNumber = ModelNumber
            };

            var success = await _productService.AddProductAsync(product);
            if (success)
            {
                NotificationService.ShowSuccess("Product added successfully", "Success");
                ClearForm();
                await LoadProductsAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to add product", "Error");
            }
        }

        [RelayCommand]
        private async Task UpdateProductAsync()
        {
            if (SelectedProduct == null || string.IsNullOrWhiteSpace(Name) || SelectedCategory == null)
            {
                NotificationService.ShowWarning("Please fill all required fields", "Validation Error");
                return;
            }

            SelectedProduct.Name = Name;
            SelectedProduct.CategoryId = SelectedCategory.Id;
            SelectedProduct.PurchasePrice = PurchasePrice;
            SelectedProduct.SalePrice = SalePrice;
            SelectedProduct.Quantity = Quantity;
            SelectedProduct.ModelNumber = ModelNumber;

            var success = await _productService.UpdateProductAsync(SelectedProduct);
            if (success)
            {
                NotificationService.ShowSuccess("Product updated successfully", "Success");
                ClearForm();
                await LoadProductsAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to update product", "Error");
            }
        }

        [RelayCommand]
        private async Task DeleteProductAsync()
        {
            if (SelectedProduct == null)
            {
                NotificationService.ShowWarning("Please select a product to delete", "Validation Error");
                return;
            }

            var result = Views.ModernConfirmDialog.Show($"Are you sure you want to delete '{SelectedProduct.Name}'?", "Confirm Delete", "حذف", "إلغاء", Views.ConfirmDialogKind.Danger);

            if (result)
            {
                var success = await _productService.DeleteProductAsync(SelectedProduct.Id);
                if (success)
                {
                    NotificationService.ShowSuccess("Product deleted successfully", "Success");
                    ClearForm();
                    await LoadProductsAsync();
                }
                else
                {
                    NotificationService.ShowError("Failed to delete product", "Error");
                }
            }
        }

        [RelayCommand]
        private void EditProduct()
        {
            if (SelectedProduct != null)
            {
                Name = SelectedProduct.Name;
                SelectedCategory = Categories.FirstOrDefault(c => c.Id == SelectedProduct.CategoryId);
                PurchasePrice = SelectedProduct.PurchasePrice;
                SalePrice = SelectedProduct.SalePrice;
                Quantity = SelectedProduct.Quantity;
                ModelNumber = SelectedProduct.ModelNumber;
                IsEditMode = true;
            }
        }

        [RelayCommand]
        private void ClearForm()
        {
            Name = string.Empty;
            SelectedCategory = null;
            PurchasePrice = 0;
            SalePrice = 0;
            Quantity = 0;
            ModelNumber = null;
            SelectedProduct = null;
            IsEditMode = false;
        }
    }
}

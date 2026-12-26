using ElectricalPOS.Models;
using ElectricalPOS.Services;
using ElectricalPOS.ViewModels;
using System;
using System.Linq;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;

namespace ElectricalPOS.Views
{
    public partial class SalesManagementView : UserControl
    {
        private readonly InvoicePrintService _printService = new();

        public SalesManagementView(User currentUser)
        {
            InitializeComponent();
            DataContext = new SalesViewModel(currentUser);
            Loaded += (_, _) => ProductSearchBox.Focus();
        }

        private void UserControl_PreviewKeyDown(object sender, KeyEventArgs e)
        {
            if (DataContext is not SalesViewModel viewModel) return;

            if (e.Key == Key.F2)
            {
                ProductSearchBox.Focus();
                ProductSearchBox.SelectAll();
                e.Handled = true;
            }
            else if (e.Key == Key.F9)
            {
                if (viewModel.CompleteSaleCommand.CanExecute(null))
                    viewModel.CompleteSaleCommand.Execute(null);
                e.Handled = true;
            }
            else if (Keyboard.Modifiers == ModifierKeys.Control && e.Key == Key.P)
            {
                PrintInvoiceButton_Click(sender, e);
                e.Handled = true;
            }
        }

        private void NumericTextBox_PreviewTextInput(object sender, TextCompositionEventArgs e)
        {
            e.Handled = !IsTextAllowed(e.Text);
        }

        private static bool IsTextAllowed(string text)
        {
            return Regex.IsMatch(text, @"^[0-9.]+$");
        }

        private void ProductSearchBox_KeyDown(object sender, KeyEventArgs e)
        {
            if (DataContext is not SalesViewModel viewModel) return;

            if (e.Key == Key.Enter)
            {
                var product = viewModel.FilteredProducts.Cast<Product>().FirstOrDefault();
                if (product != null)
                {
                    viewModel.SelectedProduct = product;
                    viewModel.IsProductDropDownOpen = false;
                    viewModel.AddToCartCommand.Execute(null);
                    ProductSearchBox.Clear();
                    ProductSearchBox.Focus();
                    e.Handled = true;
                }
            }
            else if (e.Key == Key.Escape)
            {
                viewModel.IsProductDropDownOpen = false;
                e.Handled = true;
            }
        }

        private void ProductSuggestions_SelectionChanged(object sender, SelectionChangedEventArgs e)
        {
            if (DataContext is SalesViewModel viewModel
                && sender is ListBox listBox
                && listBox.SelectedItem is Product product)
            {
                viewModel.SelectedProduct = product;
                viewModel.IsProductDropDownOpen = false;
                viewModel.AddToCartCommand.Execute(null);
                ProductSearchBox.Clear();
                ProductSearchBox.Focus();
            }
        }

        private async void PrintInvoiceButton_Click(object sender, RoutedEventArgs e)
        {
            if (DataContext is SalesViewModel vm)
            {
                if (vm.LastCompletedSale != null)
                {
                    try
                    {
                        await _printService.PrintInvoiceAsync(vm.LastCompletedSale);
                        NotificationService.ShowInfo("تم إرسال الفاتورة إلى الطباعة", "الطباعة");
                    }
                    catch (Exception ex)
                    {
                        NotificationService.ShowError($"خطأ في الطباعة: {ex.Message}", "فشل الطباعة");
                    }
                }
                else
                {
                    NotificationService.ShowWarning("الرجاء إتمام عملية البيع أولاً لطباعة الفاتورة", "طباعة الفاتورة");
                }
            }
        }

        public async Task PrintSaleInvoiceAsync(Sale sale)
        {
            try
            {
                await _printService.PrintInvoiceAsync(sale);
            }
            catch (Exception ex)
            {
                NotificationService.ShowError($"خطأ في الطباعة: {ex.Message}", "فشل الطباعة");
            }
        }

        public async Task ShowInvoicePreviewAsync(Sale sale)
        {
            try
            {
                await _printService.ShowInvoicePreviewAsync(sale);
            }
            catch (Exception ex)
            {
                NotificationService.ShowError($"خطأ في عرض الفاتورة: {ex.Message}", "فشل العرض");
            }
        }
    }
}

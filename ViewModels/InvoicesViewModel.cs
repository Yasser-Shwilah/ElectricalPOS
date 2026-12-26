using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class InvoicesViewModel : ObservableObject
    {
        private readonly InvoiceService _invoiceService = new();
        private readonly CustomerPaymentService _paymentService = new();
        private readonly User? _currentUser;
        
        // Pagination
        private const int PageSize = 10;

        [ObservableProperty]
        private ObservableCollection<Sale> paginatedSales = new();

        [ObservableProperty]
        private int currentPage = 1;

        [ObservableProperty]
        private int totalPages = 1;

        [ObservableProperty]
        private int totalInvoices = 0;

        // Search
        [ObservableProperty]
        private string searchInvoiceNumber = string.Empty;

        [ObservableProperty]
        private Sale? selectedInvoice;

        partial void OnSelectedInvoiceChanged(Sale? value)
        {
            ReverseSaleCommand.NotifyCanExecuteChanged();
        }

        [ObservableProperty]
        private bool isLoading;

        [ObservableProperty]
        private decimal paymentAmount;

        [ObservableProperty]
        private string paymentCurrency = "USD";

        [ObservableProperty]
        private string paymentMethod = "نقدي";

        public List<string> PaymentCurrencies { get; } = new() { "USD", "SYP" };

        [ObservableProperty]
        private bool isInvoiceDetailsVisible;

        [ObservableProperty]
        private Sale? invoiceDetails;

        public InvoicesViewModel(User? currentUser = null)
        {
            _currentUser = currentUser;
            _ = LoadDataAsync();
        }

        private async Task LoadDataAsync()
        {
            IsLoading = true;
            try
            {
                TotalInvoices = await _invoiceService.GetSalesCountAsync();
                TotalPages = Math.Max(1, (int)Math.Ceiling((double)TotalInvoices / PageSize));
                CurrentPage = 1;
                await LoadPageContentsAsync(1);
            }
            catch (Exception ex)
            {
                MessageBox.Show($"تعذّر تحميل الفواتير: {ex.Message}", "خطأ في تحميل الفواتير",
                    MessageBoxButton.OK, MessageBoxImage.Error);
            }
            finally
            {
                IsLoading = false;
            }
        }

        private async Task LoadPageContentsAsync(int page)
        {
            var sales = await _invoiceService.GetSalesPageAsync(page, PageSize);
            PaginatedSales.Clear();
            foreach (var sale in sales)
            {
                PaginatedSales.Add(sale);
            }
            CurrentPage = page;
        }

        private async Task LoadPageAsync(int page)
        {
            IsLoading = true;
            try
            {
                await LoadPageContentsAsync(page);
            }
            catch (Exception ex)
            {
                MessageBox.Show($"تعذّر تحميل صفحة الفواتير: {ex.Message}", "خطأ في تحميل الفواتير",
                    MessageBoxButton.OK, MessageBoxImage.Error);
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private async Task SearchInvoiceAsync()
        {
            if (string.IsNullOrWhiteSpace(SearchInvoiceNumber))
            {
                await LoadDataAsync();
                return;
            }

            IsLoading = true;
            try
            {
                var sale = await _invoiceService.GetSaleByInvoiceNumberAsync(SearchInvoiceNumber.Trim());
                if (sale != null)
                {
                    TotalInvoices = 1;
                    TotalPages = 1;
                    CurrentPage = 1;
                    PaginatedSales.Clear();
                    PaginatedSales.Add(sale);
                }
                else
                {
                    MessageBox.Show("لم يتم العثور على فاتورة بهذا الرقم", "بحث الفواتير", 
                        MessageBoxButton.OK, MessageBoxImage.Information);
                    PaginatedSales.Clear();
                    TotalInvoices = 0;
                    TotalPages = 1;
                }
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private async Task ClearSearchAsync()
        {
            SearchInvoiceNumber = string.Empty;
            await LoadDataAsync();
        }

        [RelayCommand]
        private async Task AddPaymentAsync()
        {
            if (SelectedInvoice == null)
            {
                MessageBox.Show("يرجى اختيار فاتورة أولاً.", "تسجيل دفعة", MessageBoxButton.OK, MessageBoxImage.Information);
                return;
            }
            if (_currentUser == null)
            {
                MessageBox.Show("تعذر تحديد المستخدم المحاسب.", "تسجيل دفعة", MessageBoxButton.OK, MessageBoxImage.Error);
                return;
            }

            var parsed = Enum.TryParse<CurrencyCode>(PaymentCurrency, true, out var currency);
            if (!parsed)
            {
                MessageBox.Show("عملة الدفع غير صالحة.", "خطأ", MessageBoxButton.OK, MessageBoxImage.Warning);
                return;
            }

            var result = await _paymentService.AddPaymentAsync(
                SelectedInvoice.Id,
                _currentUser,
                PaymentAmount,
                currency,
                PaymentMethod);

            MessageBox.Show(result.Message, result.Success ? "نجاح" : "خطأ",
                MessageBoxButton.OK, result.Success ? MessageBoxImage.Information : MessageBoxImage.Error);

            if (result.Success)
            {
                PaymentAmount = 0;
                await LoadDataAsync();
            }
        }

        [RelayCommand]
        private async Task NextPageAsync()
        {
            if (CurrentPage < TotalPages)
                await LoadPageAsync(CurrentPage + 1);
        }

        [RelayCommand]
        private async Task PreviousPageAsync()
        {
            if (CurrentPage > 1)
                await LoadPageAsync(CurrentPage - 1);
        }

        [RelayCommand]
        private async Task FirstPageAsync()
        {
            if (CurrentPage != 1)
                await LoadPageAsync(1);
        }

        [RelayCommand]
        private async Task LastPageAsync()
        {
            if (CurrentPage != TotalPages)
                await LoadPageAsync(TotalPages);
        }

        [RelayCommand]
        private async Task ViewInvoiceDetailsAsync(Sale? sale)
        {
            if (sale == null) return;

            IsLoading = true;
            try
            {
                var fullSale = await _invoiceService.GetSaleByIdAsync(sale.Id);
                if (fullSale != null)
                {
                    InvoiceDetails = fullSale;
                    IsInvoiceDetailsVisible = true;
                }
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private void CloseInvoiceDetails()
        {
            IsInvoiceDetailsVisible = false;
            InvoiceDetails = null;
        }

        [RelayCommand]
        private async Task PrintInvoiceAsync(Sale? sale)
        {
            if (sale == null) return;

            IsLoading = true;
            try
            {
                var fullSale = await _invoiceService.GetSaleByIdAsync(sale.Id);
                if (fullSale == null)
                {
                    MessageBox.Show("تعذّر تحميل بيانات الفاتورة.", "طباعة", MessageBoxButton.OK, MessageBoxImage.Warning);
                    return;
                }

                var printService = new InvoicePrintService();
                await printService.PrintInvoiceAsync(fullSale);
            }
            catch (Exception ex)
            {
                MessageBox.Show($"خطأ في الطباعة: {ex.Message}", "طباعة الفاتورة",
                    MessageBoxButton.OK, MessageBoxImage.Error);
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private async Task ExportToPdfAsync(Sale? sale)
        {
            if (sale == null) return;

            IsLoading = true;
            try
            {
                var fullSale = await _invoiceService.GetSaleByIdAsync(sale.Id);
                if (fullSale != null)
                {
                    // Export to PDF functionality - show in browser for now
                    var printService = new InvoicePrintService();
                    await printService.ShowInvoicePreviewAsync(fullSale);
                }
            }
            finally
            {
                IsLoading = false;
            }
        }

        private bool CanReverseSale(Sale? sale) => (sale ?? SelectedInvoice) != null;

        [RelayCommand(CanExecute = nameof(CanReverseSale))]
        private async Task ReverseSaleAsync(Sale? sale)
        {
            var target = sale ?? SelectedInvoice;
            if (target == null)
            {
                MessageBox.Show("يرجى اختيار فاتورة من القائمة أولاً.", "استرجاع فاتورة",
                    MessageBoxButton.OK, MessageBoxImage.Information);
                return;
            }

            var confirm = MessageBox.Show(
                $"سيتم التراجع الكامل عن عملية البيع للفاتورة رقم {target.InvoiceNumber} بمبلغ {target.TotalAmount:N2}.\n\n" +
                "• إرجاع كميات المنتجات إلى المخزون وتسجيل حركة مخزون\n" +
                "• حذف قيد الإيراد المرتبط من الصندوق (نفس مبلغ الفاتورة)\n" +
                "• حذف سجل الفاتورة من المبيعات بحيث تُحدَّث الإحصائيات (المبيعات والربح ورصيد النقد وقيمة المخزون)\n\n" +
                "لا يمكن التراجع عن هذا الإجراء. هل تريد المتابعة؟",
                "تأكيد استرجاع الفاتورة",
                MessageBoxButton.YesNo,
                MessageBoxImage.Warning,
                MessageBoxResult.No,
                MessageBoxOptions.RightAlign | MessageBoxOptions.RtlReading);

            if (confirm != MessageBoxResult.Yes)
                return;

            IsLoading = true;
            try
            {
                var (success, message) = await _invoiceService.ReverseSaleAsync(target.Id);
                MessageBox.Show(message, success ? "تم الاسترجاع" : "تعذر الاسترجاع",
                    MessageBoxButton.OK, success ? MessageBoxImage.Information : MessageBoxImage.Warning);

                if (success)
                {
                    SelectedInvoice = null;
                    await LoadDataAsync();
                }
            }
            finally
            {
                IsLoading = false;
                ReverseSaleCommand.NotifyCanExecuteChanged();
            }
        }
    }
}

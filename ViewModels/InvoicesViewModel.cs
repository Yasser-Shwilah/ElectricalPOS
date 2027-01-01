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
        private string invoiceSearchPrefix = $"INV-{DateTime.Now.Year}-";

        [ObservableProperty]
        private string searchButtonText = $"بحث INV-{DateTime.Now.Year}-";

        partial void OnSearchInvoiceNumberChanged(string value)
        {
            if (string.IsNullOrEmpty(value))
                return;

            var digits = new string(value.Where(char.IsDigit).ToArray());
            if (!string.Equals(value, digits, StringComparison.Ordinal))
                SearchInvoiceNumber = digits;

            UpdateSearchButtonText();
        }

        partial void OnInvoiceSearchPrefixChanged(string value)
        {
            UpdateSearchButtonText();
        }

        private void UpdateSearchButtonText()
        {
            SearchButtonText = $"بحث {NormalizeSearchPrefix()}{SearchInvoiceNumber}";
        }

        private string NormalizeSearchPrefix()
        {
            var prefix = InvoiceSearchPrefix?.Trim() ?? string.Empty;
            if (string.IsNullOrWhiteSpace(prefix))
                return string.Empty;
            return prefix.EndsWith("-") ? prefix : prefix + "-";
        }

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

        [ObservableProperty]
        private string selectedDisplayCurrency;

        private decimal? _displayRate;

        public List<string> Currencies { get; } = new() { "USD", "SYP" };
        public List<string> PaymentCurrencies { get; } = new() { "USD", "SYP" };

        [ObservableProperty]
        private bool isInvoiceDetailsVisible;

        [ObservableProperty]
        private Sale? invoiceDetails;

        public InvoicesViewModel(User? currentUser = null)
        {
            _currentUser = currentUser;
            var prefs = UserPreferencesService.Load();
            selectedDisplayCurrency = prefs.DisplayCurrency;
            _ = InitializeDisplayCurrencyAsync();
            _ = LoadDataAsync();
        }

        private async Task InitializeDisplayCurrencyAsync()
        {
            _displayRate = await new DisplayCurrencyService().GetActiveRateAsync();
            UpdateDisplayedAmounts();
        }

        partial void OnSelectedDisplayCurrencyChanged(string value)
        {
            UserPreferencesService.Save(displayCurrency: value);
            UpdateDisplayedAmounts();
        }

        private void UpdateDisplayedAmounts()
        {
            var service = new DisplayCurrencyService();
            foreach (var sale in PaginatedSales)
                sale.DisplayAmount = service.FormatUsd(sale.TotalAmount, SelectedDisplayCurrency, _displayRate);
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
                NotificationService.ShowError($"تعذّر تحميل الفواتير: {ex.Message}", "خطأ في تحميل الفواتير");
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
            UpdateDisplayedAmounts();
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
                NotificationService.ShowError($"تعذّر تحميل صفحة الفواتير: {ex.Message}", "خطأ في تحميل الفواتير");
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
                var searchText = string.IsNullOrWhiteSpace(SearchInvoiceNumber)
                    ? string.Empty
                    : NormalizeSearchPrefix() + SearchInvoiceNumber.Trim();
                var sale = await _invoiceService.GetSaleByInvoiceNumberAsync(searchText);
                if (sale != null)
                {
                    TotalInvoices = 1;
                    TotalPages = 1;
                    CurrentPage = 1;
                    PaginatedSales.Clear();
                    PaginatedSales.Add(sale);
                    UpdateDisplayedAmounts();
                }
                else
                {
                    NotificationService.ShowSuccess("لم يتم العثور على فاتورة بهذا الرقم", "بحث الفواتير");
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
            InvoiceSearchPrefix = $"INV-{DateTime.Now.Year}-";
            UpdateSearchButtonText();
            await LoadDataAsync();
        }

        [RelayCommand]
        private async Task AddPaymentAsync()
        {
            if (SelectedInvoice == null)
            {
                NotificationService.ShowInfo("يرجى اختيار فاتورة أولاً.", "تسجيل دفعة");
                return;
            }
            if (_currentUser == null)
            {
                NotificationService.ShowError("تعذر تحديد المستخدم المحاسب.", "تسجيل دفعة");
                return;
            }

            var parsed = Enum.TryParse<CurrencyCode>(PaymentCurrency, true, out var currency);
            if (!parsed)
            {
                NotificationService.ShowWarning("عملة الدفع غير صالحة.", "خطأ");
                return;
            }

            var result = await _paymentService.AddPaymentAsync(
                SelectedInvoice.Id,
                _currentUser,
                PaymentAmount,
                currency,
                PaymentMethod);

            if (result.Success)
                NotificationService.ShowSuccess(result.Message, "تم تسجيل الدفعة");
            else
                NotificationService.ShowError(result.Message, "خطأ");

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
                    NotificationService.ShowInfo("تعذّر تحميل بيانات الفاتورة.", "طباعة");
                    return;
                }

                var printService = new InvoicePrintService();
                await printService.PrintInvoiceAsync(fullSale);
            }
            catch (Exception ex)
            {
                NotificationService.ShowError($"خطأ في الطباعة: {ex.Message}", "طباعة الفاتورة");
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
                NotificationService.ShowInfo("يرجى اختيار فاتورة من القائمة أولاً.", "استرجاع فاتورة");
                return;
            }

            var confirm = Views.ModernConfirmDialog.Show(
                $"سيتم التراجع الكامل عن عملية البيع للفاتورة رقم {target.InvoiceNumber} بمبلغ {target.TotalAmount:N2}.\n\n" +
                "• إرجاع كميات المنتجات إلى المخزون وتسجيل حركة مخزون\n" +
                "• حذف قيد الإيراد المرتبط من الصندوق (نفس مبلغ الفاتورة)\n" +
                "• حذف سجل الفاتورة من المبيعات بحيث تُحدَّث الإحصائيات (المبيعات والربح ورصيد النقد وقيمة المخزون)\n\n" +
                "لا يمكن التراجع عن هذا الإجراء. هل تريد المتابعة؟",
                "تأكيد استرجاع الفاتورة",
                "تأكيد الاسترجاع",
                "إلغاء",
                Views.ConfirmDialogKind.Danger);

            if (!confirm)
                return;

            IsLoading = true;
            try
            {
                var (success, message) = await _invoiceService.ReverseSaleAsync(target.Id);
                if (success)
                    NotificationService.ShowSuccess(message, "تم الاسترجاع");
                else
                    NotificationService.ShowWarning(message, "تعذر الاسترجاع");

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

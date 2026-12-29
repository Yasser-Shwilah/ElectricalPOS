using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using CommunityToolkit.Mvvm.Messaging;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using ElectricalPOS.Utilities;
using System.Collections.ObjectModel;

namespace ElectricalPOS.ViewModels
{
    public partial class ShopExpensesViewModel : ObservableObject
    {
        private readonly CashTransactionService _cashTransactionService = new();
        private readonly ExchangeRateService _exchangeRateService = new();
        private readonly User _currentUser;
        private decimal _usdToSypRate;
        private decimal _currentBalanceUsd;
        private decimal _todayExpensesUsd;
        private decimal _todayExpensesSyp;
        private decimal _monthExpensesUsd;
        private decimal _monthExpensesSyp;
        private decimal _filteredExpensesUsd;
        private decimal _filteredExpensesSyp;

        [ObservableProperty]
        private ObservableCollection<CashTransaction> expenses = new();

        [ObservableProperty]
        private CashTransaction? selectedExpense;

        [ObservableProperty]
        [NotifyPropertyChangedFor(nameof(EstimatedUsdAmount))]
        private decimal amount;

        [ObservableProperty]
        private string currency = "SYP";

        [ObservableProperty]
        private string category = string.Empty;

        [ObservableProperty]
        private string description = string.Empty;

        [ObservableProperty]
        private string paidTo = string.Empty;

        [ObservableProperty]
        private string referenceNumber = string.Empty;

        [ObservableProperty]
        private DateTime expenseDate = DateTime.Today;

        [ObservableProperty]
        private DateTime filterStartDate = DateTime.Today;

        [ObservableProperty]
        private DateTime filterEndDate = DateTime.Today;

        [ObservableProperty]
        private decimal currentBalance;

        [ObservableProperty]
        private decimal todayExpenses;

        [ObservableProperty]
        private decimal monthExpenses;

        [ObservableProperty]
        private decimal filteredExpenses;

        [ObservableProperty]
        private string exchangeRateText = "جارٍ تحميل سعر الصرف...";

        [ObservableProperty]
        private string displayCurrency = "USD";

        [ObservableProperty]
        private bool isBusy;

        public List<string> Currencies { get; } = new() { "SYP", "USD" };
        public ObservableCollection<string> DisplayCurrencies { get; } = new() { "USD" };
        public string DisplayCurrencyLabel => DisplayCurrency == "SYP" ? "ل.س" : "USD";

        public List<string> ExpenseCategories { get; } = new()
        {
            "إيجار المحل",
            "رواتب وأجور",
            "كهرباء ومياه",
            "اتصالات وإنترنت",
            "نقل ومواصلات",
            "صيانة وإصلاح",
            "مستلزمات وقرطاسية",
            "ضيافة ونظافة",
            "رسوم حكومية",
            "أخرى"
        };

        public decimal EstimatedUsdAmount => Amount <= 0
            ? 0m
            : Currency == "USD"
                ? Amount
                : _usdToSypRate > 0
                    ? new CurrencyService().ConvertSypToUsd(Amount, _usdToSypRate)
                    : 0m;

        public ShopExpensesViewModel(User currentUser)
        {
            _currentUser = currentUser;
            if (!string.Equals(currentUser.Role, "Admin", StringComparison.OrdinalIgnoreCase))
                throw new UnauthorizedAccessException("مصروفات المحل متاحة لمدير النظام فقط.");

            _ = LoadDataAsync();
        }

        partial void OnCurrencyChanged(string value) => OnPropertyChanged(nameof(EstimatedUsdAmount));
        partial void OnAmountChanged(decimal value) => OnPropertyChanged(nameof(EstimatedUsdAmount));

        partial void OnDisplayCurrencyChanged(string value)
        {
            OnPropertyChanged(nameof(DisplayCurrencyLabel));
            UpdateDisplayAmounts();
        }

        private async Task LoadDataAsync()
        {
            IsBusy = true;
            try
            {
                var rate = await _exchangeRateService.GetActiveRateAsync();
                _usdToSypRate = rate?.USDToSYP ?? 0m;
                if (_usdToSypRate > 0)
                    DisplayCurrencies.Add("SYP");
                ExchangeRateText = _usdToSypRate > 0
                    ? $"سعر الصرف المعتمد: 1 USD = {_usdToSypRate:N2} ل.س"
                    : "لا يوجد سعر صرف نشط؛ تسجيل المصروف بالدولار فقط متاح حالياً.";
                OnPropertyChanged(nameof(EstimatedUsdAmount));
                await RefreshAsync();
            }
            catch (Exception ex)
            {
                DatabaseLogger.LogError("Failed to load shop expenses", ex);
                NotificationService.ShowError($"تعذر تحميل بيانات مصروفات المحل: {ex.Message}", "خطأ في التحميل");
            }
            finally
            {
                IsBusy = false;
            }
        }

        private async Task RefreshAsync()
        {
            var transactions = await _cashTransactionService.GetShopExpensesAsync(FilterStartDate, FilterEndDate);
            Expenses.Clear();
            foreach (var transaction in transactions)
                Expenses.Add(transaction);

            _filteredExpensesUsd = transactions.Sum(t => t.Amount);
            _currentBalanceUsd = await _cashTransactionService.GetCurrentCashBalanceAsync();

            var today = await _cashTransactionService.GetShopExpensesAsync(DateTime.Today, DateTime.Today);
            _todayExpensesUsd = today.Sum(t => t.Amount);
            _todayExpensesSyp = _usdToSypRate > 0 ? SumExpensesInSyp(today) : 0m;
            var monthStart = new DateTime(DateTime.Today.Year, DateTime.Today.Month, 1);
            var month = await _cashTransactionService.GetShopExpensesAsync(monthStart, DateTime.Today);
            _monthExpensesUsd = month.Sum(t => t.Amount);
            _monthExpensesSyp = _usdToSypRate > 0 ? SumExpensesInSyp(month) : 0m;
            _filteredExpensesSyp = _usdToSypRate > 0 ? SumExpensesInSyp(transactions) : 0m;
            UpdateDisplayAmounts();
        }

        private decimal ConvertUsdToDisplayCurrency(decimal amountUsd)
        {
            if (DisplayCurrency == "USD")
                return amountUsd;
            if (_usdToSypRate <= 0)
                throw new InvalidOperationException("لا يمكن العرض بالليرة دون سعر صرف نشط.");
            return new CurrencyService().ConvertUsdToSyp(amountUsd, _usdToSypRate);
        }

        private decimal GetExpenseAmountInSyp(CashTransaction expense)
        {
            if (expense.Currency == "SYP" && expense.OriginalAmount > 0)
                return expense.OriginalAmount;
            if (_usdToSypRate <= 0)
                throw new InvalidOperationException("لا يمكن العرض بالليرة دون سعر صرف نشط.");
            return new CurrencyService().ConvertUsdToSyp(expense.Amount, _usdToSypRate);
        }

        private decimal SumExpensesInSyp(IEnumerable<CashTransaction> transactions) =>
            transactions.Sum(GetExpenseAmountInSyp);

        private void UpdateDisplayAmounts()
        {
            var transactions = Expenses.ToList();
            foreach (var expense in transactions)
                expense.DisplayAmount = DisplayCurrency == "SYP"
                    ? GetExpenseAmountInSyp(expense)
                    : expense.Amount;

            Expenses.Clear();
            foreach (var expense in transactions)
                Expenses.Add(expense);

            CurrentBalance = ConvertUsdToDisplayCurrency(_currentBalanceUsd);
            TodayExpenses = DisplayCurrency == "SYP"
                ? _todayExpensesSyp
                : _todayExpensesUsd;
            MonthExpenses = DisplayCurrency == "SYP"
                ? _monthExpensesSyp
                : _monthExpensesUsd;
            FilteredExpenses = DisplayCurrency == "SYP"
                ? _filteredExpensesSyp
                : _filteredExpensesUsd;
        }

        [RelayCommand]
        private async Task AddExpenseAsync()
        {
            if (Amount <= 0)
            {
                NotificationService.ShowWarning("أدخل مبلغاً أكبر من صفر.", "تحقق من المبلغ");
                return;
            }
            if (Currency == "SYP" && _usdToSypRate <= 0)
            {
                NotificationService.ShowWarning("لا يوجد سعر صرف نشط. حدّث سعر الصرف أولاً.", "سعر الصرف غير متاح");
                return;
            }
            if (string.IsNullOrWhiteSpace(Category) || string.IsNullOrWhiteSpace(Description))
            {
                NotificationService.ShowWarning("اختر تصنيف المصروف واكتب بياناً واضحاً.", "بيانات ناقصة");
                return;
            }

            IsBusy = true;
            try
            {
                var result = await _cashTransactionService.AddShopExpenseAsync(
                    _currentUser,
                    Amount,
                    Currency,
                    Category,
                    Description,
                    PaidTo,
                    ReferenceNumber,
                    ExpenseDate);
                if (!result.Success)
                {
                    NotificationService.ShowWarning(result.Message, "لم يتم تسجيل المصروف", 6500);
                    return;
                }

                NotificationService.ShowSuccess(result.Message, "تم تسجيل المصروف");
                ClearForm();
                await RefreshAsync();
                WeakReferenceMessenger.Default.Send(new ReloadStatisticsMessage());
            }
            catch (Exception ex)
            {
                DatabaseLogger.LogError("Failed to record shop expense", ex);
                NotificationService.ShowError($"تعذر تسجيل المصروف: {ex.Message}", "خطأ في الحفظ", 8000);
            }
            finally
            {
                IsBusy = false;
            }
        }

        [RelayCommand]
        private async Task DeleteExpenseAsync(CashTransaction? expense)
        {
            if (expense == null)
            {
                NotificationService.ShowWarning("اختر مصروفاً من السجل أولاً.", "لم يتم اختيار مصروف");
                return;
            }

            var confirmed = Views.ModernConfirmDialog.Show(
                $"سيؤدي حذف المصروف «{expense.Description}» إلى إعادة {expense.Amount:N2} USD إلى رصيد الصندوق. هل تريد المتابعة؟",
                "تأكيد حذف المصروف",
                "حذف وإعادة المبلغ",
                "إلغاء",
                Views.ConfirmDialogKind.Danger);
            if (!confirmed) return;

            IsBusy = true;
            try
            {
                var result = await _cashTransactionService.DeleteShopExpenseAsync(expense.Id, _currentUser);
                if (!result.Success)
                {
                    NotificationService.ShowWarning(result.Message, "تعذر الحذف");
                    return;
                }

                NotificationService.ShowSuccess(result.Message, "تم حذف المصروف");
                SelectedExpense = null;
                await RefreshAsync();
                WeakReferenceMessenger.Default.Send(new ReloadStatisticsMessage());
            }
            catch (Exception ex)
            {
                DatabaseLogger.LogError("Failed to delete shop expense", ex);
                NotificationService.ShowError($"تعذر حذف المصروف: {ex.Message}", "خطأ في الحذف");
            }
            finally
            {
                IsBusy = false;
            }
        }

        [RelayCommand]
        private async Task ApplyDateFilterAsync()
        {
            if (FilterEndDate.Date < FilterStartDate.Date)
            {
                NotificationService.ShowWarning("تاريخ النهاية يجب أن يكون بعد تاريخ البداية.", "نطاق تاريخ غير صالح");
                return;
            }

            IsBusy = true;
            try
            {
                var transactions = await _cashTransactionService.GetShopExpensesAsync(FilterStartDate, FilterEndDate);
                Expenses.Clear();
                foreach (var transaction in transactions)
                    Expenses.Add(transaction);
                _filteredExpensesUsd = transactions.Sum(t => t.Amount);
                _filteredExpensesSyp = _usdToSypRate > 0 ? SumExpensesInSyp(transactions) : 0m;
                UpdateDisplayAmounts();
            }
            catch (Exception ex)
            {
                DatabaseLogger.LogError("Failed to filter shop expenses", ex);
                NotificationService.ShowError($"تعذر تصفية سجل المصروفات: {ex.Message}", "خطأ في التصفية");
            }
            finally
            {
                IsBusy = false;
            }
        }

        [RelayCommand]
        private async Task ShowAllExpensesAsync()
        {
            FilterStartDate = new DateTime(2000, 1, 1);
            FilterEndDate = DateTime.Today;
            await ApplyDateFilterAsync();
        }

        private void ClearForm()
        {
            Amount = 0;
            Currency = "SYP";
            Category = string.Empty;
            Description = string.Empty;
            PaidTo = string.Empty;
            ReferenceNumber = string.Empty;
            ExpenseDate = DateTime.Today;
        }
    }
}

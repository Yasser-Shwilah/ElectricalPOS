using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using CommunityToolkit.Mvvm.Messaging;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class CashViewModel : ObservableObject
    {
        private readonly CashTransactionService _cashTransactionService = new();

        [ObservableProperty]
        private ObservableCollection<CashTransaction> cashTransactions = new();

        [ObservableProperty]
        private CashTransaction? selectedTransaction;

        [ObservableProperty]
        private string transactionType = "إيراد";

        [ObservableProperty]
        private decimal amount;

        [ObservableProperty]
        private string description = string.Empty;

        [ObservableProperty]
        private DateTime transactionDate = DateTime.Now;

        [ObservableProperty]
        private decimal totalIncome;

        [ObservableProperty]
        private decimal totalExpense;

        [ObservableProperty]
        private decimal currentBalance;

        [ObservableProperty]
        private decimal todayIncome;

        [ObservableProperty]
        private decimal todayExpense;

        [ObservableProperty]
        private decimal monthExpense;

        [ObservableProperty]
        private decimal yearlyProfit;

        [ObservableProperty]
        private string displayTotalIncome = string.Empty;
        [ObservableProperty]
        private string displayTotalExpense = string.Empty;
        [ObservableProperty]
        private string displayCurrentBalance = string.Empty;
        [ObservableProperty]
        private string displayTodayIncome = string.Empty;
        [ObservableProperty]
        private string displayTodayExpense = string.Empty;
        [ObservableProperty]
        private string displayMonthExpense = string.Empty;
        [ObservableProperty]
        private string displayYearlyProfit = string.Empty;

        [ObservableProperty]
        private DateTime filterStartDate = DateTime.Today;

        [ObservableProperty]
        private DateTime filterEndDate = DateTime.Today;

        [ObservableProperty]
        private bool isEditMode;

        [ObservableProperty]
        private string selectedDisplayCurrency;

        private decimal? _displayRate;

        public List<string> Currencies { get; } = new() { "USD", "SYP" };
        public List<string> TransactionTypes { get; } = new() { "إيراد", "مصروف" };

        public CashViewModel()
        {
            var prefs = UserPreferencesService.Load();
            selectedDisplayCurrency = prefs.DisplayCurrency;
            _ = InitializeDisplayCurrencyAsync();
            LoadDataAsync();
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
            foreach (var transaction in CashTransactions)
                transaction.DisplayAmountText = service.FormatUsd(transaction.Amount, SelectedDisplayCurrency, _displayRate);

            DisplayTotalIncome = service.FormatUsd(TotalIncome, SelectedDisplayCurrency, _displayRate);
            DisplayTotalExpense = service.FormatUsd(TotalExpense, SelectedDisplayCurrency, _displayRate);
            DisplayCurrentBalance = service.FormatUsd(CurrentBalance, SelectedDisplayCurrency, _displayRate);
            DisplayTodayIncome = service.FormatUsd(TodayIncome, SelectedDisplayCurrency, _displayRate);
            DisplayTodayExpense = service.FormatUsd(TodayExpense, SelectedDisplayCurrency, _displayRate);
            DisplayMonthExpense = service.FormatUsd(MonthExpense, SelectedDisplayCurrency, _displayRate);
            DisplayYearlyProfit = service.FormatUsd(YearlyProfit, SelectedDisplayCurrency, _displayRate);
        }

        private async void LoadDataAsync()
        {
            await LoadTransactionsAsync();
            await LoadSummaryAsync();
        }

        [RelayCommand]
        private async Task LoadTransactionsAsync()
        {
            var transactions = await _cashTransactionService.GetCashTransactionsByDateRangeAsync(FilterStartDate, FilterEndDate);
            CashTransactions.Clear();
            foreach (var transaction in transactions)
            {
                CashTransactions.Add(transaction);
            }

            var byYear = CashTransactions
                .OrderBy(t => t.Date)
                .ThenBy(t => t.Id)
                .GroupBy(t => t.Date.Year);
            foreach (var yearGroup in byYear)
            {
                var sequence = 1;
                foreach (var transaction in yearGroup)
                {
                    transaction.DisplayNumber = $"{yearGroup.Key}-{sequence++.ToString("D4")}";
                }
            }
            UpdateDisplayedAmounts();
        }

        [RelayCommand]
        private async Task LoadSummaryAsync()
        {
            var summary = await _cashTransactionService.GetCashSummaryAsync();
            TotalIncome = summary["TotalIncome"];
            TotalExpense = summary["TotalExpense"];
            CurrentBalance = summary["CurrentBalance"];
            TodayIncome = summary["TodayIncome"];
            TodayExpense = summary["TodayExpense"];
            MonthExpense = summary["MonthExpense"];
            YearlyProfit = summary["YearlyProfit"];
            UpdateDisplayedAmounts();
        }

        [RelayCommand]
        private async Task AddTransactionAsync()
        {
            if (Amount <= 0)
            {
                NotificationService.ShowWarning("Amount must be greater than 0", "Validation Error");
                return;
            }

            if (string.IsNullOrWhiteSpace(Description))
            {
                NotificationService.ShowWarning("Please enter a description", "Validation Error");
                return;
            }

            var transaction = new CashTransaction
            {
                Date = DateTime.Now, // Use current date and time
                Type = TransactionType,
                Amount = Amount,
                Description = Description
            };

            var success = await _cashTransactionService.AddCashTransactionAsync(transaction);
            if (success)
            {
                NotificationService.ShowSuccess("Transaction added successfully", "Success");
                ClearForm();
                await LoadTransactionsAsync();
                await LoadSummaryAsync();
                // Notify statistics view to reload (e.g., month expense indicator)
                WeakReferenceMessenger.Default.Send(new ReloadStatisticsMessage());
            }
            else
            {
                NotificationService.ShowError("Failed to add transaction", "Error");
            }
        }

        [RelayCommand]
        private async Task DeleteTransactionAsync()
        {
            if (SelectedTransaction == null)
            {
                NotificationService.ShowWarning("Please select a transaction to delete", "Validation Error");
                return;
            }

            var result = Views.ModernConfirmDialog.Show($"Are you sure you want to delete this transaction?", "Confirm Delete", "حذف", "إلغاء", Views.ConfirmDialogKind.Danger);

            if (result)
            {
                var success = await _cashTransactionService.DeleteCashTransactionAsync(SelectedTransaction.Id);
                if (success)
                {
                    NotificationService.ShowSuccess("Transaction deleted successfully", "Success");
                    await LoadTransactionsAsync();
                    await LoadSummaryAsync();
                    // Notify statistics view to reload after deletion
                    WeakReferenceMessenger.Default.Send(new ReloadStatisticsMessage());
                }
                else
                {
                    NotificationService.ShowError("Failed to delete transaction", "Error");
                }
            }
        }

        [RelayCommand]
        private async Task FilterByDateRangeAsync()
        {
            await LoadTransactionsAsync();
        }

        [RelayCommand]
        private async Task ShowTodayTransactionsAsync()
        {
            FilterStartDate = DateTime.Today;
            FilterEndDate = DateTime.Today;
            await LoadTransactionsAsync();
        }

        [RelayCommand]
        private async Task ShowAllTransactionsAsync()
        {
            FilterStartDate = DateTime.MinValue;
            FilterEndDate = DateTime.MaxValue;
            await LoadTransactionsAsync();
        }

        private void ClearForm()
        {
            TransactionType = "إيراد";
            Amount = 0;
            Description = string.Empty;
            TransactionDate = DateTime.Now;
            SelectedTransaction = null;
            IsEditMode = false;
        }

        [RelayCommand]
        private void ClearFormCommand()
        {
            ClearForm();
        }
    }
}

using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class ExchangeRateViewModel : ObservableObject
    {
        private readonly ExchangeRateService _exchangeRateService = new();
        private readonly CurrencyService _currencyService = new();
        private readonly User _currentUser;

        [ObservableProperty]
        private ExchangeRate? activeRate;

        [ObservableProperty]
        private ObservableCollection<ExchangeRate> history = new();

        [ObservableProperty]
        private decimal newRate;

        [ObservableProperty]
        private decimal calculatorUsd;

        [ObservableProperty]
        private decimal calculatorSyp;

        [ObservableProperty]
        private bool isLoading;

        public bool CanManageRate => string.Equals(_currentUser.Role, "Admin", StringComparison.OrdinalIgnoreCase);

        public ExchangeRateViewModel(User currentUser)
        {
            _currentUser = currentUser;
            _ = LoadAsync();
        }

        [RelayCommand]
        private async Task LoadAsync()
        {
            IsLoading = true;
            try
            {
                ActiveRate = await _exchangeRateService.GetActiveRateAsync();
                if (ActiveRate != null)
                    NewRate = ActiveRate.USDToSYP;

                History.Clear();
                foreach (var rate in await _exchangeRateService.GetHistoryAsync())
                    History.Add(rate);

                CalculateSyp();
            }
            finally
            {
                IsLoading = false;
            }
        }

        [RelayCommand]
        private async Task UpdateRateAsync()
        {
            if (!CanManageRate)
            {
                MessageBox.Show("صلاحية تعديل سعر الصرف مخصصة لمدير النظام فقط.", "صلاحيات غير كافية", MessageBoxButton.OK, MessageBoxImage.Warning);
                return;
            }

            var result = await _exchangeRateService.SetActiveRateAsync(_currentUser, NewRate, DateTime.Now);
            MessageBox.Show(result.Message, result.Success ? "نجاح" : "خطأ",
                MessageBoxButton.OK, result.Success ? MessageBoxImage.Information : MessageBoxImage.Error);
            if (result.Success)
                await LoadAsync();
        }

        partial void OnCalculatorUsdChanged(decimal value) => CalculateSyp();
        partial void OnActiveRateChanged(ExchangeRate? value) => CalculateSyp();

        [RelayCommand]
        private void CalculateSyp()
        {
            if (ActiveRate == null || ActiveRate.USDToSYP <= 0)
            {
                CalculatorSyp = 0;
                return;
            }

            try
            {
                CalculatorSyp = _currencyService.ConvertUsdToSyp(CalculatorUsd, ActiveRate.USDToSYP);
            }
            catch
            {
                CalculatorSyp = 0;
            }
        }

        [RelayCommand]
        private void CalculateUsd()
        {
            if (ActiveRate == null || ActiveRate.USDToSYP <= 0)
            {
                CalculatorUsd = 0;
                return;
            }

            try
            {
                CalculatorUsd = _currencyService.ConvertSypToUsd(CalculatorSyp, ActiveRate.USDToSYP);
            }
            catch
            {
                CalculatorUsd = 0;
            }
        }

        partial void OnCalculatorSypChanged(decimal value)
        {
        }
    }
}

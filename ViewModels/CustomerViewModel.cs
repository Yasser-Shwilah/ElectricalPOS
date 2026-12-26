using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class CustomerViewModel : ObservableObject
    {
        private readonly CustomerService _customerService = new();

        [ObservableProperty]
        private ObservableCollection<Customer> customers = new();

        [ObservableProperty]
        private ObservableCollection<Sale> customerSales = new();

        [ObservableProperty]
        private Customer? selectedCustomer;

        [ObservableProperty]
        private string name = string.Empty;

        [ObservableProperty]
        private string contactInfo = string.Empty;

        [ObservableProperty]
        private decimal totalDebt;

        [ObservableProperty]
        private bool isEditMode;

        [ObservableProperty]
        private bool isViewMode;

        public CustomerViewModel()
        {
            LoadDataAsync();
        }

        private async void LoadDataAsync()
        {
            await LoadCustomersAsync();
        }

        [RelayCommand]
        private async Task LoadCustomersAsync()
        {
            var customerList = await _customerService.GetAllCustomersAsync();
            Customers.Clear();
            foreach (var customer in customerList)
            {
                Customers.Add(customer);
            }
        }

        [RelayCommand]
        private async Task AddCustomerAsync()
        {
            if (string.IsNullOrWhiteSpace(Name))
            {
                NotificationService.ShowWarning("Please enter customer name", "Validation Error");
                return;
            }

            var customer = new Customer
            {
                Name = Name,
                ContactInfo = ContactInfo,
                TotalDebt = 0
            };

            var success = await _customerService.AddCustomerAsync(customer);
            if (success)
            {
                NotificationService.ShowSuccess("Customer added successfully", "Success");
                ClearForm();
                await LoadCustomersAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to add customer", "Error");
            }
        }

        [RelayCommand]
        private async Task UpdateCustomerAsync()
        {
            if (SelectedCustomer == null || string.IsNullOrWhiteSpace(Name))
            {
                NotificationService.ShowWarning("Please fill all required fields", "Validation Error");
                return;
            }

            SelectedCustomer.Name = Name;
            SelectedCustomer.ContactInfo = ContactInfo;

            var success = await _customerService.UpdateCustomerAsync(SelectedCustomer);
            if (success)
            {
                NotificationService.ShowSuccess("Customer updated successfully", "Success");
                ClearForm();
                await LoadCustomersAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to update customer", "Error");
            }
        }

        [RelayCommand]
        private async Task DeleteCustomerAsync()
        {
            if (SelectedCustomer == null)
            {
                NotificationService.ShowWarning("Please select a customer to delete", "Validation Error");
                return;
            }

            var result = Views.ModernConfirmDialog.Show($"Are you sure you want to delete '{SelectedCustomer.Name}'?", "Confirm Delete", "حذف", "إلغاء", Views.ConfirmDialogKind.Danger);

            if (result)
            {
                var success = await _customerService.DeleteCustomerAsync(SelectedCustomer.Id);
                if (success)
                {
                    NotificationService.ShowSuccess("Customer deleted successfully", "Success");
                    ClearForm();
                    await LoadCustomersAsync();
                }
                else
                {
                    NotificationService.ShowError("Failed to delete customer", "Error");
                }
            }
        }

        [RelayCommand]
        private void EditCustomer()
        {
            if (SelectedCustomer != null)
            {
                Name = SelectedCustomer.Name;
                ContactInfo = SelectedCustomer.ContactInfo;
                TotalDebt = SelectedCustomer.TotalDebt;
                IsEditMode = true;
                IsViewMode = false;
            }
        }

        [RelayCommand]
        private async Task ViewCustomerAccount()
        {
            if (SelectedCustomer != null)
            {
                var sales = await _customerService.GetCustomerSalesAsync(SelectedCustomer.Id);
                CustomerSales.Clear();
                foreach (var sale in sales)
                {
                    CustomerSales.Add(sale);
                }
                TotalDebt = SelectedCustomer.TotalDebt;
                IsViewMode = true;
                IsEditMode = false;
            }
        }

        [RelayCommand]
        private void ClearForm()
        {
            Name = string.Empty;
            ContactInfo = string.Empty;
            TotalDebt = 0;
            SelectedCustomer = null;
            IsEditMode = false;
            IsViewMode = false;
            CustomerSales.Clear();
        }
    }
}

using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class SupplierViewModel : ObservableObject
    {
        private readonly SupplierService _supplierService = new();

        [ObservableProperty]
        private ObservableCollection<Supplier> suppliers = new();

        [ObservableProperty]
        private ObservableCollection<Purchase> supplierPurchases = new();

        [ObservableProperty]
        private Supplier? selectedSupplier;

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

        public SupplierViewModel()
        {
            LoadDataAsync();
        }

        private async void LoadDataAsync()
        {
            await LoadSuppliersAsync();
        }

        [RelayCommand]
        private async Task LoadSuppliersAsync()
        {
            var supplierList = await _supplierService.GetAllSuppliersAsync();
            Suppliers.Clear();
            foreach (var supplier in supplierList)
            {
                Suppliers.Add(supplier);
            }
        }

        [RelayCommand]
        private async Task AddSupplierAsync()
        {
            if (string.IsNullOrWhiteSpace(Name))
            {
                NotificationService.ShowWarning("Please enter supplier name", "Validation Error");
                return;
            }

            var supplier = new Supplier
            {
                Name = Name,
                ContactInfo = ContactInfo,
                TotalDebt = 0
            };

            var success = await _supplierService.AddSupplierAsync(supplier);
            if (success)
            {
                NotificationService.ShowSuccess("Supplier added successfully", "Success");
                ClearForm();
                await LoadSuppliersAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to add supplier", "Error");
            }
        }

        [RelayCommand]
        private async Task UpdateSupplierAsync()
        {
            if (SelectedSupplier == null || string.IsNullOrWhiteSpace(Name))
            {
                NotificationService.ShowWarning("Please fill all required fields", "Validation Error");
                return;
            }

            SelectedSupplier.Name = Name;
            SelectedSupplier.ContactInfo = ContactInfo;

            var success = await _supplierService.UpdateSupplierAsync(SelectedSupplier);
            if (success)
            {
                NotificationService.ShowSuccess("Supplier updated successfully", "Success");
                ClearForm();
                await LoadSuppliersAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to update supplier", "Error");
            }
        }

        [RelayCommand]
        private async Task DeleteSupplierAsync()
        {
            if (SelectedSupplier == null)
            {
                NotificationService.ShowWarning("Please select a supplier to delete", "Validation Error");
                return;
            }

            var result = Views.ModernConfirmDialog.Show($"Are you sure you want to delete '{SelectedSupplier.Name}'?", "Confirm Delete", "حذف", "إلغاء", Views.ConfirmDialogKind.Danger);

            if (result)
            {
                var success = await _supplierService.DeleteSupplierAsync(SelectedSupplier.Id);
                if (success)
                {
                    NotificationService.ShowSuccess("Supplier deleted successfully", "Success");
                    ClearForm();
                    await LoadSuppliersAsync();
                }
                else
                {
                    NotificationService.ShowError("Failed to delete supplier", "Error");
                }
            }
        }

        [RelayCommand]
        private void EditSupplier()
        {
            if (SelectedSupplier != null)
            {
                Name = SelectedSupplier.Name;
                ContactInfo = SelectedSupplier.ContactInfo;
                TotalDebt = SelectedSupplier.TotalDebt;
                IsEditMode = true;
                IsViewMode = false;
            }
        }

        [RelayCommand]
        private async Task ViewSupplierAccount()
        {
            if (SelectedSupplier != null)
            {
                var purchases = await _supplierService.GetSupplierPurchasesAsync(SelectedSupplier.Id);
                SupplierPurchases.Clear();
                foreach (var purchase in purchases)
                {
                    SupplierPurchases.Add(purchase);
                }
                TotalDebt = SelectedSupplier.TotalDebt;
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
            SelectedSupplier = null;
            IsEditMode = false;
            IsViewMode = false;
            SupplierPurchases.Clear();
        }
    }
}

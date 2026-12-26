using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System.Collections.ObjectModel;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class UserViewModel : ObservableObject
    {
        private readonly UserService _userService = new();

        [ObservableProperty]
        private ObservableCollection<User> users = new();

        [ObservableProperty]
        private User? selectedUser;

        [ObservableProperty]
        private string username = string.Empty;

        [ObservableProperty]
        private string password = string.Empty;

        [ObservableProperty]
        private string selectedRole = "Accountant";

        [ObservableProperty]
        private bool isEditMode;

        public List<string> Roles { get; } = new List<string> { "Admin", "Accountant" };

        public UserViewModel()
        {
            LoadUsersAsync();
        }

        [RelayCommand]
        private async Task LoadUsersAsync()
        {
            var userList = await _userService.GetAllUsersAsync();
            Users.Clear();
            foreach (var user in userList)
            {
                Users.Add(user);
            }
        }

        [RelayCommand]
        private async Task AddUserAsync()
        {
            if (string.IsNullOrWhiteSpace(Username) || string.IsNullOrWhiteSpace(Password))
            {
                NotificationService.ShowWarning("Please fill all required fields", "Validation Error");
                return;
            }

            var user = new User
            {
                Username = Username,
                Password = Password,
                Role = SelectedRole
            };

            var success = await _userService.AddUserAsync(user);
            if (success)
            {
                NotificationService.ShowSuccess("User added successfully", "Success");
                ClearForm();
                await LoadUsersAsync();
            }
            else
            {
                NotificationService.ShowError("Failed to add user", "Error");
            }
        }

        [RelayCommand]
        private async Task DeleteUserAsync()
        {
            if (SelectedUser == null)
            {
                NotificationService.ShowWarning("Please select a user to delete", "Validation Error");
                return;
            }

            if (SelectedUser.Id == 1)
            {
                NotificationService.ShowError("Cannot delete default admin user", "Error");
                return;
            }

            var result = Views.ModernConfirmDialog.Show($"Are you sure you want to delete user '{SelectedUser.Username}'?", "Confirm Delete", "حذف", "إلغاء", Views.ConfirmDialogKind.Danger);

            if (result)
            {
                var success = await _userService.DeleteUserAsync(SelectedUser.Id);
                if (success)
                {
                    NotificationService.ShowSuccess("User deleted successfully", "Success");
                    ClearForm();
                    await LoadUsersAsync();
                }
                else
                {
                    NotificationService.ShowError("Failed to delete user", "Error");
                }
            }
        }

        [RelayCommand]
        private void ClearForm()
        {
            Username = string.Empty;
            Password = string.Empty;
            SelectedRole = "Accountant";
            SelectedUser = null;
            IsEditMode = false;
        }
    }
}

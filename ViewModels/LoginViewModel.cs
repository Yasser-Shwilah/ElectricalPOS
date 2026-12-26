using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System;
using System.Threading.Tasks;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public partial class LoginViewModel : ObservableObject
    {
        private readonly UserService _userService = new();

        public event Action? LoginFailed;

        [ObservableProperty]
        private string username = string.Empty;

        [ObservableProperty]
        private string password = string.Empty;

        [ObservableProperty]
        private string errorMessage = string.Empty;

        [ObservableProperty]
        private bool isBusy;

        public User? CurrentUser { get; private set; }

        [RelayCommand]
        private async Task LoginAsync()
        {
            if (IsBusy) return;

            if (string.IsNullOrWhiteSpace(Username) || string.IsNullOrWhiteSpace(Password))
            {
                ErrorMessage = "الرجاء إدخال اسم المستخدم وكلمة المرور";
                LoginFailed?.Invoke();
                return;
            }

            IsBusy = true;
            ErrorMessage = string.Empty;

            try
            {
                var user = await _userService.AuthenticateAsync(Username, Password);

                if (user != null)
                {
                    CurrentUser = user;
                    ErrorMessage = string.Empty;

                    Application.Current.Dispatcher.Invoke(() =>
                    {
                        var mainWindow = new Views.MainWindow(user);
                        mainWindow.Show();

                        foreach (Window window in Application.Current.Windows)
                        {
                            if (window is Views.LoginWindow)
                            {
                                window.Close();
                                break;
                            }
                        }
                    });
                }
                else
                {
                    ErrorMessage = "اسم المستخدم أو كلمة المرور غير صحيحة";
                    LoginFailed?.Invoke();
                }
            }
            catch (Exception ex)
            {
                ErrorMessage = $"تعذر الاتصال بقاعدة البيانات: {ex.Message}";
                LoginFailed?.Invoke();
            }
            finally
            {
                IsBusy = false;
            }
        }
    }
}

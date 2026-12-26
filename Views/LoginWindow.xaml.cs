using ElectricalPOS.Utilities;
using ElectricalPOS.ViewModels;
using MaterialDesignThemes.Wpf;
using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;

namespace ElectricalPOS.Views
{
    public partial class LoginWindow : Window
    {
        private readonly LoginViewModel _viewModel;
        private bool _isPasswordVisible;
        private bool _syncingPassword;

        public LoginWindow()
        {
            InitializeComponent();
            _viewModel = new LoginViewModel();
            DataContext = _viewModel;

            _viewModel.LoginFailed += OnLoginFailed;
            Loaded += LoginWindow_Loaded;
            Closed += (_, _) => _viewModel.LoginFailed -= OnLoginFailed;
        }

        private void LoginWindow_Loaded(object sender, RoutedEventArgs e)
        {
            var workArea = SystemParameters.WorkArea;
            Width = Math.Min(960, workArea.Width - 40);
            Height = Math.Min(610, workArea.Height - 40);

            MotionHelper.StartAmbientFloat(OrbOne, 22, 16, 7);
            MotionHelper.StartAmbientFloat(OrbTwo, -18, -20, 8.5);
            MotionHelper.AnimatePageTransition(LoginFormContainer, 20, 340);

            UsernameBox.Focus();
        }

        private void OnLoginFailed()
        {
            Dispatcher.BeginInvoke(() => MotionHelper.AnimateShake(LoginFormContainer));
        }

        private void Window_MouseLeftButtonDown(object sender, MouseButtonEventArgs e)
        {
            if (e.ButtonState == MouseButtonState.Pressed)
                DragMove();
        }

        private void MinimizeButton_Click(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;

        private void CloseButton_Click(object sender, RoutedEventArgs e) => Close();

        private void PasswordBox_PasswordChanged(object sender, RoutedEventArgs e)
        {
            if (_syncingPassword) return;
            _syncingPassword = true;
            _viewModel.Password = PasswordInput.Password;
            PasswordPlainBox.Text = PasswordInput.Password;
            _syncingPassword = false;
        }

        private void PasswordPlainBox_TextChanged(object sender, TextChangedEventArgs e)
        {
            if (_syncingPassword) return;
            _syncingPassword = true;
            _viewModel.Password = PasswordPlainBox.Text;
            PasswordInput.Password = PasswordPlainBox.Text;
            _syncingPassword = false;
        }

        private void TogglePasswordVisibility_Click(object sender, RoutedEventArgs e)
        {
            _isPasswordVisible = !_isPasswordVisible;
            if (_isPasswordVisible)
            {
                PasswordPlainBox.Text = PasswordInput.Password;
                PasswordInput.Visibility = Visibility.Collapsed;
                PasswordPlainBox.Visibility = Visibility.Visible;
                PasswordPlainBox.Focus();
                PasswordPlainBox.CaretIndex = PasswordPlainBox.Text.Length;
                EyeIcon.Kind = PackIconKind.EyeOffOutline;
            }
            else
            {
                PasswordInput.Password = PasswordPlainBox.Text;
                PasswordPlainBox.Visibility = Visibility.Collapsed;
                PasswordInput.Visibility = Visibility.Visible;
                PasswordInput.Focus();
                EyeIcon.Kind = PackIconKind.EyeOutline;
            }
        }
    }
}

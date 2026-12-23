using ElectricalPOS.Utilities;
using ElectricalPOS.ViewModels;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Animation;

namespace ElectricalPOS.Views
{
    public partial class LoginWindow : Window
    {
        private readonly LoginViewModel _viewModel;

        public LoginWindow()
        {
            InitializeComponent();
            _viewModel = new LoginViewModel();
            DataContext = _viewModel;

            SourceInitialized += LoginWindow_SourceInitialized;
            Loaded += LoginWindow_Loaded;
        }

        private void LoginWindow_SourceInitialized(object? sender, System.EventArgs e)
        {
            // Apply native Windows 11 dark Acrylic backdrop (falls back gracefully to deep navy gradient on Win10)
            bool applied = Windows11BackdropHelper.ApplyBackdrop(
                this,
                BackdropKind.Acrylic,
                isDarkMode: true,
                borderColorBgr: 0x00593D22);

            if (applied && TryFindResource("LoginMicaTintBrush") is Brush acrylicTint)
            {
                LoginRootGrid.Background = acrylicTint;
            }
        }

        private void LoginWindow_Loaded(object sender, RoutedEventArgs e)
        {
            var workArea = SystemParameters.WorkArea;
            Height = System.Math.Min(660, workArea.Height - 40);
            Width = System.Math.Min(500, workArea.Width - 40);

            if (TryFindResource("ViewFadeInStoryboard") is Storyboard storyboard)
            {
                storyboard.Begin(LoginCard, true);
            }
        }

        private void PasswordBox_PasswordChanged(object sender, RoutedEventArgs e)
        {
            if (sender is PasswordBox passwordBox)
            {
                _viewModel.Password = passwordBox.Password;
            }
        }
    }
}

using ElectricalPOS.Models;
using ElectricalPOS.Utilities;
using ElectricalPOS.ViewModels;
using System.ComponentModel;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Animation;

namespace ElectricalPOS.Views
{
    public partial class MainWindow : Window
    {
        private readonly MainViewModel _viewModel;

        public MainWindow(User user)
        {
            InitializeComponent();
            _viewModel = new MainViewModel(user);
            DataContext = _viewModel;
            _viewModel.PropertyChanged += ViewModel_PropertyChanged;

            SourceInitialized += MainWindow_SourceInitialized;
            Loaded += MainWindow_Loaded;
            SizeChanged += MainWindow_SizeChanged;
            Closed += MainWindow_Closed;
        }

        private void MainWindow_SourceInitialized(object? sender, System.EventArgs e)
        {
            // Apply native Windows 11 Mica Alt backdrop (falls back gracefully to ambient WPF gradient on Win10)
            bool applied = Windows11BackdropHelper.ApplyBackdrop(
                this,
                BackdropKind.MicaAlt,
                isDarkMode: false,
                borderColorBgr: 0x00DFE6EC);

            if (applied && TryFindResource("MicaTintWorkspaceBrush") is Brush micaTint)
            {
                RootGrid.Background = micaTint;
            }
        }

        private void MainWindow_Loaded(object sender, RoutedEventArgs e)
        {
            ApplyResponsiveLayout();
            PlayViewTransition();
        }

        private void MainWindow_Closed(object? sender, System.EventArgs e)
        {
            _viewModel.PropertyChanged -= ViewModel_PropertyChanged;
        }

        private void ViewModel_PropertyChanged(object? sender, PropertyChangedEventArgs e)
        {
            if (e.PropertyName == nameof(MainViewModel.CurrentView))
            {
                ContentScrollViewer.ScrollToTop();
                PlayViewTransition();
            }
        }

        private void PlayViewTransition()
        {
            if (TryFindResource("ViewFadeInStoryboard") is Storyboard storyboard)
            {
                storyboard.Begin(ActiveViewHost, true);
            }
        }

        private void MainWindow_SizeChanged(object sender, SizeChangedEventArgs e)
        {
            ApplyResponsiveLayout();
        }

        private void ApplyResponsiveLayout()
        {
            var width = ActualWidth;

            if (width >= 1200)
            {
                SidebarColumn.Width = new GridLength(280);
                ContentScrollViewer.HorizontalScrollBarVisibility = System.Windows.Controls.ScrollBarVisibility.Auto;
            }
            else if (width >= 900)
            {
                SidebarColumn.Width = new GridLength(220);
            }
            else
            {
                SidebarColumn.Width = new GridLength(180);
                ContentScrollViewer.HorizontalScrollBarVisibility = System.Windows.Controls.ScrollBarVisibility.Auto;
            }
        }
    }
}

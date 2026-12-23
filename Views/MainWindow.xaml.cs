using ElectricalPOS.Models;
using ElectricalPOS.ViewModels;
using System.Windows;

namespace ElectricalPOS.Views
{
    public partial class MainWindow : Window
    {
        public MainWindow(User user)
        {
            InitializeComponent();
            DataContext = new MainViewModel(user);

            Loaded += MainWindow_Loaded;
            SizeChanged += MainWindow_SizeChanged;
        }

        private void MainWindow_Loaded(object sender, RoutedEventArgs e)
        {
            ApplyResponsiveLayout();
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

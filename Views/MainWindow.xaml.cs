using ElectricalPOS.Models;
using ElectricalPOS.Services;
using ElectricalPOS.Utilities;
using ElectricalPOS.ViewModels;
using MaterialDesignThemes.Wpf;
using System;
using System.Collections.Generic;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Threading;

namespace ElectricalPOS.Views
{
    public partial class MainWindow : Window
    {
        private readonly MainViewModel _viewModel;
        private readonly DispatcherTimer _clockTimer;
        private bool _isSidebarCollapsed;

        public MainWindow(User user)
        {
            InitializeComponent();
            _viewModel = new MainViewModel(user);
            DataContext = _viewModel;

            _viewModel.PageChanged += OnPageChanged;
            NotificationService.ToastRequested += ShowToast;

            _clockTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(1) };
            _clockTimer.Tick += (_, _) => UpdateClock();

            Loaded += MainWindow_Loaded;
            Closed += MainWindow_Closed;
            StateChanged += MainWindow_StateChanged;
            SizeChanged += MainWindow_SizeChanged;
        }

        private void MainWindow_Loaded(object sender, RoutedEventArgs e)
        {
            UpdateClock();
            _clockTimer.Start();
            UpdateWindowChromeState();
            UpdateThemeIcon();

            // Restore persisted sidebar preference without jarring initial slide
            if (UserPreferencesService.Current.IsSidebarCollapsed)
            {
                _isSidebarCollapsed = true;
                _viewModel.IsSidebarCollapsed = true;
                SidebarColumn.Width = new GridLength(76);
                SidebarToggleIcon.Kind = PackIconKind.Menu;
                SidebarBrandText.Visibility = Visibility.Collapsed;
                foreach (var element in FindTaggedElements(this, "SidebarLabel"))
                    element.Visibility = Visibility.Collapsed;
            }

            MotionHelper.AnimatePageTransition(PageHost, 16, 280);
        }

        private void MainWindow_Closed(object? sender, EventArgs e)
        {
            _clockTimer.Stop();
            _viewModel.PageChanged -= OnPageChanged;
            NotificationService.ToastRequested -= ShowToast;
        }

        private void MainWindow_StateChanged(object? sender, EventArgs e)
        {
            UpdateWindowChromeState();
        }

        private void MainWindow_SizeChanged(object sender, SizeChangedEventArgs e)
        {
            // Automatically collapse sidebar smoothly on compact Windows 10 laptops
            if (!_isSidebarCollapsed && ActualWidth < 1060)
            {
                SetSidebarCollapsed(true, persist: false);
            }
        }

        private void UpdateWindowChromeState()
        {
            if (WindowState == WindowState.Maximized)
            {
                // Avoid borderless window bleeding under Windows 10 taskbar when maximized
                RootFrame.BorderThickness = new Thickness(0);
                RootFrame.Margin = new Thickness(7);
                MaxRestoreIcon.Kind = PackIconKind.WindowRestore;
            }
            else
            {
                RootFrame.BorderThickness = new Thickness(1);
                RootFrame.Margin = new Thickness(0);
                MaxRestoreIcon.Kind = PackIconKind.WindowMaximize;
            }
        }

        private void UpdateClock()
        {
            LiveClockText.Text = DateTime.Now.ToString("hh:mm tt");
        }

        private void OnPageChanged()
        {
            Dispatcher.BeginInvoke(() => MotionHelper.AnimatePageTransition(PageHost, 16, 240));
        }

        // ==================== Sidebar Collapse Animation ====================
        private void ToggleSidebar_Click(object sender, RoutedEventArgs e)
        {
            SetSidebarCollapsed(!_isSidebarCollapsed, persist: true);
        }

        private void SetSidebarCollapsed(bool collapsed, bool persist = true)
        {
            _isSidebarCollapsed = collapsed;
            _viewModel.IsSidebarCollapsed = collapsed;

            if (persist)
                UserPreferencesService.Save(isSidebarCollapsed: collapsed);

            double targetWidth = collapsed ? 76 : 268;
            MotionHelper.AnimateColumnWidth(SidebarColumn, targetWidth, 240);

            SidebarToggleIcon.Kind = collapsed ? PackIconKind.Menu : PackIconKind.MenuOpen;
            SidebarBrandText.Visibility = collapsed ? Visibility.Collapsed : Visibility.Visible;

            foreach (var element in FindTaggedElements(this, "SidebarLabel"))
            {
                element.Visibility = collapsed ? Visibility.Collapsed : Visibility.Visible;
            }
        }

        private static IEnumerable<FrameworkElement> FindTaggedElements(DependencyObject root, string tag)
        {
            int count = VisualTreeHelper.GetChildrenCount(root);
            for (int i = 0; i < count; i++)
            {
                var child = VisualTreeHelper.GetChild(root, i);
                if (child is FrameworkElement fe && Equals(fe.Tag, tag))
                    yield return fe;

                foreach (var nested in FindTaggedElements(child, tag))
                    yield return nested;
            }
        }

        // ==================== Theme Switcher ====================
        private void ToggleTheme_Click(object sender, RoutedEventArgs e)
        {
            _viewModel.ToggleThemeCommand.Execute(null);
            UpdateThemeIcon();

            // Satisfying spin animation on Sun/Moon icon (skipped if OS reduced motion is active)
            if (MotionHelper.AnimationsEnabled)
            {
                var spin = new DoubleAnimation(ThemeIconRotate.Angle, ThemeIconRotate.Angle + 180, TimeSpan.FromMilliseconds(260))
                {
                    EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut }
                };
                ThemeIconRotate.BeginAnimation(RotateTransform.AngleProperty, spin);
            }
        }

        private void UpdateThemeIcon()
        {
            ThemeIcon.Kind = ThemeService.IsDarkMode ? PackIconKind.WeatherSunny : PackIconKind.WeatherNight;
        }

        // ==================== Window Caption Controls ====================
        private void MinimizeWindow_Click(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;

        private void MaximizeRestore_Click(object sender, RoutedEventArgs e)
            => WindowState = WindowState == WindowState.Maximized ? WindowState.Normal : WindowState.Maximized;

        private void CloseWindow_Click(object sender, RoutedEventArgs e) => Close();

        // ==================== Global Keyboard Shortcuts & Command Palette ====================
        private void Window_PreviewKeyDown(object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Escape && _viewModel.IsCommandPaletteOpen)
            {
                _viewModel.CloseCommandPaletteCommand.Execute(null);
                e.Handled = true;
                return;
            }

            if (Keyboard.Modifiers == ModifierKeys.Control && e.Key == Key.K)
            {
                OpenCommandPaletteAnimated();
                e.Handled = true;
                return;
            }

            if (Keyboard.Modifiers == ModifierKeys.Control && e.Key == Key.B)
            {
                SetSidebarCollapsed(!_isSidebarCollapsed);
                e.Handled = true;
                return;
            }

            if (Keyboard.Modifiers == ModifierKeys.Alt)
            {
                var target = e.SystemKey switch
                {
                    Key.D1 => "Sales",
                    Key.D2 => "PriceList",
                    Key.D3 => "Products",
                    Key.D4 => "Invoices",
                    Key.D5 => "Cash",
                    Key.D6 => "Statistics",
                    _ => null
                };
                if (target != null)
                {
                    _viewModel.NavigateByKey(target);
                    e.Handled = true;
                    return;
                }
            }
        }

        private void OpenPalette_Click(object sender, RoutedEventArgs e) => OpenCommandPaletteAnimated();

        private void OpenCommandPaletteAnimated()
        {
            _viewModel.OpenCommandPaletteCommand.Execute(null);
            Dispatcher.BeginInvoke(DispatcherPriority.Input, () =>
            {
                MotionHelper.AnimateModalOpen(CommandPaletteCard);
                PaletteSearchBox.Focus();
                if (PaletteListBox.Items.Count > 0)
                    PaletteListBox.SelectedIndex = 0;
            });
        }

        private void PaletteBackdrop_MouseDown(object sender, MouseButtonEventArgs e)
        {
            if (e.OriginalSource == CommandPaletteOverlay)
                _viewModel.CloseCommandPaletteCommand.Execute(null);
        }

        private void PaletteSearchBox_KeyDown(object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Down && PaletteListBox.Items.Count > 0)
            {
                PaletteListBox.SelectedIndex = Math.Min(PaletteListBox.Items.Count - 1, Math.Max(0, PaletteListBox.SelectedIndex + 1));
                PaletteListBox.Focus();
                e.Handled = true;
            }
            else if (e.Key == Key.Enter)
            {
                ExecuteSelectedPaletteItem();
                e.Handled = true;
            }
        }

        private void PaletteListBox_KeyDown(object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Enter)
            {
                ExecuteSelectedPaletteItem();
                e.Handled = true;
            }
        }

        private void PaletteListBox_MouseUp(object sender, MouseButtonEventArgs e)
        {
            ExecuteSelectedPaletteItem();
        }

        private void ExecuteSelectedPaletteItem()
        {
            var item = PaletteListBox.SelectedItem as QuickNavItem
                       ?? (PaletteListBox.Items.Count > 0 ? PaletteListBox.Items[0] as QuickNavItem : null);
            if (item != null)
            {
                _viewModel.NavigateByKey(item.Key);
            }
        }

        // ==================== Animated Floating Toast Notifications ====================
        private void ShowToast(ToastMessage toast)
        {
            var (accentHex, iconKind) = toast.Type switch
            {
                ToastType.Success => ("#059669", PackIconKind.CheckCircle),
                ToastType.Warning => ("#D97706", PackIconKind.AlertCircle),
                ToastType.Error => ("#DC2626", PackIconKind.CloseCircle),
                _ => ("#4F46E5", PackIconKind.Information)
            };

            var accentColor = (Color)ColorConverter.ConvertFromString(accentHex);
            var accentBrush = new SolidColorBrush(accentColor);
            var softBrush = new SolidColorBrush(Color.FromArgb(26, accentColor.R, accentColor.G, accentColor.B));

            var card = new Border
            {
                Margin = new Thickness(0, 8, 0, 0),
                CornerRadius = new CornerRadius(12),
                BorderThickness = new Thickness(1),
                Background = (Brush)FindResource("CardBackgroundBrush"),
                BorderBrush = (Brush)FindResource("CardBorderBrush"),
                Effect = (System.Windows.Media.Effects.Effect)FindResource("ElevatedCardShadow"),
                ClipToBounds = true,
                Opacity = 0,
                RenderTransform = new TranslateTransform(0, 22)
            };

            var outer = new Grid();
            outer.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            outer.RowDefinitions.Add(new RowDefinition { Height = new GridLength(3) });

            var content = new Grid { Margin = new Thickness(14, 12, 10, 12) };
            content.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            content.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
            content.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });

            var iconBadge = new Border
            {
                Width = 34,
                Height = 34,
                CornerRadius = new CornerRadius(10),
                Background = softBrush,
                Margin = new Thickness(0, 0, 10, 0),
                VerticalAlignment = VerticalAlignment.Center,
                Child = new PackIcon
                {
                    Kind = iconKind,
                    Width = 19,
                    Height = 19,
                    Foreground = accentBrush,
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center
                }
            };
            Grid.SetColumn(iconBadge, 0);

            var textStack = new StackPanel { VerticalAlignment = VerticalAlignment.Center };
            textStack.Children.Add(new TextBlock
            {
                Text = toast.Title,
                FontWeight = FontWeights.Bold,
                FontSize = 13,
                Foreground = (Brush)FindResource("TextPrimaryBrush")
            });
            textStack.Children.Add(new TextBlock
            {
                Text = toast.Message,
                FontSize = 12,
                TextWrapping = TextWrapping.Wrap,
                Margin = new Thickness(0, 2, 0, 0),
                Foreground = (Brush)FindResource("TextSecondaryBrush")
            });
            Grid.SetColumn(textStack, 1);

            var closeBtn = new Button
            {
                Width = 26,
                Height = 26,
                Cursor = Cursors.Hand,
                Background = Brushes.Transparent,
                BorderThickness = new Thickness(0),
                VerticalAlignment = VerticalAlignment.Top,
                Content = new PackIcon
                {
                    Kind = PackIconKind.Close,
                    Width = 15,
                    Height = 15,
                    Foreground = (Brush)FindResource("TextMutedBrush")
                }
            };
            Grid.SetColumn(closeBtn, 2);

            content.Children.Add(iconBadge);
            content.Children.Add(textStack);
            content.Children.Add(closeBtn);
            Grid.SetRow(content, 0);

            // Shrinking progress bar showing remaining duration
            var progressBar = new Border
            {
                Background = accentBrush,
                HorizontalAlignment = HorizontalAlignment.Stretch,
                RenderTransformOrigin = new Point(1, 0.5),
                RenderTransform = new ScaleTransform(1, 1)
            };
            Grid.SetRow(progressBar, 1);

            outer.Children.Add(content);
            outer.Children.Add(progressBar);
            card.Child = outer;

            // Cap visible stack at 4 toasts
            if (ToastHost.Children.Count >= 4)
                ToastHost.Children.RemoveAt(0);

            ToastHost.Children.Add(card);

            // Animate In (instant when OS animations are disabled)
            if (MotionHelper.AnimationsEnabled)
            {
                var ease = new CubicEase { EasingMode = EasingMode.EaseOut };
                ease.Freeze();
                card.BeginAnimation(OpacityProperty, new DoubleAnimation(0, 1, TimeSpan.FromMilliseconds(200)) { EasingFunction = ease });
                ((TranslateTransform)card.RenderTransform).BeginAnimation(TranslateTransform.YProperty, new DoubleAnimation(20, 0, TimeSpan.FromMilliseconds(220)) { EasingFunction = ease });
                ((ScaleTransform)progressBar.RenderTransform).BeginAnimation(ScaleTransform.ScaleXProperty, new DoubleAnimation(1, 0, TimeSpan.FromMilliseconds(toast.DurationMs)));
            }
            else
            {
                card.Opacity = 1;
                ((TranslateTransform)card.RenderTransform).Y = 0;
            }

            bool dismissed = false;
            var timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(toast.DurationMs) };
            void Dismiss()
            {
                if (dismissed) return;
                dismissed = true;
                timer.Stop();
                if (!MotionHelper.AnimationsEnabled)
                {
                    ToastHost.Children.Remove(card);
                    return;
                }
                var fadeOut = new DoubleAnimation(card.Opacity, 0, TimeSpan.FromMilliseconds(160));
                fadeOut.Completed += (_, _) => ToastHost.Children.Remove(card);
                card.BeginAnimation(OpacityProperty, fadeOut);
                ((TranslateTransform)card.RenderTransform).BeginAnimation(TranslateTransform.YProperty, new DoubleAnimation(0, 12, TimeSpan.FromMilliseconds(160)));
            }

            timer.Tick += (_, _) => Dismiss();
            closeBtn.Click += (_, _) => Dismiss();
            timer.Start();
        }
    }
}

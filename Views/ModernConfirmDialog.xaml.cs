using ElectricalPOS.Utilities;
using MaterialDesignThemes.Wpf;
using System;
using System.Linq;
using System.Windows;
using System.Windows.Input;
using System.Windows.Media;

namespace ElectricalPOS.Views
{
    public enum ConfirmDialogKind
    {
        Danger,
        Warning,
        Info
    }

    public partial class ModernConfirmDialog : Window
    {
        private ModernConfirmDialog(
            string message,
            string title,
            string confirmText,
            string cancelText,
            ConfirmDialogKind kind)
        {
            InitializeComponent();

            TitleText.Text = title;
            MessageText.Text = message;
            ConfirmButton.Content = confirmText;
            CancelButton.Content = cancelText;

            switch (kind)
            {
                case ConfirmDialogKind.Danger:
                    SubtitleText.Text = "هذا الإجراء حساس وقد لا يمكن التراجع عنه";
                    IconBadge.Background = new SolidColorBrush(Color.FromArgb(30, 220, 38, 38));
                    DialogIcon.Kind = PackIconKind.AlertOctagonOutline;
                    DialogIcon.Foreground = new SolidColorBrush(Color.FromRgb(220, 38, 38));
                    ConfirmButton.Style = (Style)FindResource("ArabicDangerButtonStyle");
                    break;
                case ConfirmDialogKind.Warning:
                    SubtitleText.Text = "يرجى مراجعة التفاصيل قبل التأكيد";
                    IconBadge.Background = new SolidColorBrush(Color.FromArgb(30, 217, 119, 6));
                    DialogIcon.Kind = PackIconKind.AlertOutline;
                    DialogIcon.Foreground = new SolidColorBrush(Color.FromRgb(217, 119, 6));
                    ConfirmButton.Style = (Style)FindResource("ArabicButtonStyle");
                    break;
                default:
                    SubtitleText.Text = "تأكيد تنفيذ الإجراء";
                    IconBadge.Background = new SolidColorBrush(Color.FromArgb(30, 79, 70, 229));
                    DialogIcon.Kind = PackIconKind.HelpCircleOutline;
                    DialogIcon.Foreground = new SolidColorBrush(Color.FromRgb(79, 70, 229));
                    ConfirmButton.Style = (Style)FindResource("ArabicButtonStyle");
                    break;
            }

            Loaded += (_, _) => MotionHelper.AnimateModalOpen(DialogContent);
        }

        public static bool Show(
            string message,
            string title = "تأكيد العملية",
            string confirmText = "تأكيد",
            string cancelText = "إلغاء",
            ConfirmDialogKind kind = ConfirmDialogKind.Danger)
        {
            if (Application.Current == null) return false;

            if (!Application.Current.Dispatcher.CheckAccess())
            {
                return Application.Current.Dispatcher.Invoke(() =>
                    Show(message, title, confirmText, cancelText, kind));
            }

            var dialog = new ModernConfirmDialog(message, title, confirmText, cancelText, kind);
            var owner = Application.Current.Windows.OfType<Window>().FirstOrDefault(w => w.IsActive)
                        ?? Application.Current.MainWindow;
            if (owner != null && owner != dialog && owner.IsVisible)
            {
                dialog.Owner = owner;
            }
            else
            {
                dialog.WindowStartupLocation = WindowStartupLocation.CenterScreen;
            }

            return dialog.ShowDialog() == true;
        }

        private void ConfirmButton_Click(object sender, RoutedEventArgs e)
        {
            DialogResult = true;
            Close();
        }

        private void CancelButton_Click(object sender, RoutedEventArgs e)
        {
            DialogResult = false;
            Close();
        }

        private void Window_PreviewKeyDown(object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Escape)
            {
                DialogResult = false;
                Close();
                e.Handled = true;
            }
            else if (e.Key == Key.Enter)
            {
                DialogResult = true;
                Close();
                e.Handled = true;
            }
        }
    }
}

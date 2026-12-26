using System;
using System.Windows;

namespace ElectricalPOS.Services
{
    public enum ToastType
    {
        Success,
        Info,
        Warning,
        Error
    }

    public sealed class ToastMessage
    {
        public string Id { get; } = Guid.NewGuid().ToString("N");
        public string Title { get; init; } = string.Empty;
        public string Message { get; init; } = string.Empty;
        public ToastType Type { get; init; } = ToastType.Info;
        public int DurationMs { get; init; } = 3600;
    }

    /// <summary>
    /// Centralized modern toast notification dispatcher replacing blocking MessageBox popups.
    /// MainWindow subscribes to ToastRequested to render sleek animated RTL toast banners.
    /// </summary>
    public static class NotificationService
    {
        public static event Action<ToastMessage>? ToastRequested;

        public static void ShowSuccess(string message, string title = "تمت العملية بنجاح", int durationMs = 3500)
            => Dispatch(ToastType.Success, title, message, durationMs);

        public static void ShowInfo(string message, string title = "معلومة", int durationMs = 3500)
            => Dispatch(ToastType.Info, title, message, durationMs);

        public static void ShowWarning(string message, string title = "تنبيه", int durationMs = 4200)
            => Dispatch(ToastType.Warning, title, message, durationMs);

        public static void ShowError(string message, string title = "حدث خطأ", int durationMs = 5000)
            => Dispatch(ToastType.Error, title, message, durationMs);

        private static void Dispatch(ToastType type, string title, string message, int durationMs)
        {
            var toast = new ToastMessage
            {
                Type = type,
                Title = title,
                Message = message,
                DurationMs = durationMs
            };

            var handler = ToastRequested;
            if (handler == null)
            {
                // Graceful fallback if no host window is currently subscribed
                var icon = type switch
                {
                    ToastType.Success => MessageBoxImage.Information,
                    ToastType.Warning => MessageBoxImage.Warning,
                    ToastType.Error => MessageBoxImage.Error,
                    _ => MessageBoxImage.Information
                };
                MessageBox.Show(message, title, MessageBoxButton.OK, icon);
                return;
            }

            if (Application.Current?.Dispatcher != null && !Application.Current.Dispatcher.CheckAccess())
            {
                Application.Current.Dispatcher.BeginInvoke(() => handler.Invoke(toast));
            }
            else
            {
                handler.Invoke(toast);
            }
        }
    }
}

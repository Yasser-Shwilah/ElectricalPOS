using ElectricalPOS.Utilities;
using ElectricalPOS.ViewModels;
using System.IO;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Markup;
using System.Windows.Media;
using System.Windows.Threading;

namespace ElectricalPOS
{
    /// <summary>
    /// Interaction logic for App.xaml
    /// </summary>
    public partial class App : Application
    {
        protected override void OnStartup(StartupEventArgs e)
        {
            base.OnStartup(e);

            // Global safety net to prevent abrupt crashes and record diagnostics locally
            DispatcherUnhandledException += OnDispatcherUnhandledException;
            AppDomain.CurrentDomain.UnhandledException += OnDomainUnhandledException;
            TaskScheduler.UnobservedTaskException += OnUnobservedTaskException;

            // Register converters and freeze shared effects for low-overhead rendering
            RegisterConverters();
            FreezeSharedResources();

            // Load saved UI preferences and apply Executive FinTech theme tokens
            var prefs = Services.UserPreferencesService.Load();
            Services.ThemeService.ApplyTheme(prefs.IsDarkMode);

            // Set default culture for currency formatting
            System.Globalization.CultureInfo.DefaultThreadCurrentCulture = new System.Globalization.CultureInfo("ar-SY");
            System.Globalization.CultureInfo.DefaultThreadCurrentUICulture = new System.Globalization.CultureInfo("ar-SY");

            _ = ProcessAnnualRolloverAsync();
        }

        private async Task ProcessAnnualRolloverAsync()
        {
            var result = await new Services.AnnualRolloverService().ProcessAtStartupAsync();
            if (!result.Success)
                LogException("AnnualRollover", new InvalidOperationException(result.Message));
        }

        private void OnDispatcherUnhandledException(object sender, DispatcherUnhandledExceptionEventArgs e)
        {
            LogException("UI", e.Exception);
            e.Handled = true;
            MessageBox.Show(
                "حدث خطأ غير متوقع أثناء تنفيذ العملية.\nتم حفظ تفاصيل الخطأ في سجل التشخيص ولم يتم إغلاق البرنامج.\n\n" + e.Exception.Message,
                "تنبيه — الحاج حساني للتجارة",
                MessageBoxButton.OK,
                MessageBoxImage.Warning);
        }

        private void OnDomainUnhandledException(object sender, UnhandledExceptionEventArgs e)
        {
            if (e.ExceptionObject is Exception ex)
                LogException("Domain", ex);
        }

        private void OnUnobservedTaskException(object? sender, UnobservedTaskExceptionEventArgs e)
        {
            LogException("Task", e.Exception);
            e.SetObserved();
        }

        private static void LogException(string source, Exception ex)
        {
            try
            {
                var logDir = Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                    "ElectricalPOS",
                    "logs");
                Directory.CreateDirectory(logDir);
                var logFile = Path.Combine(logDir, "errors.log");
                var entry = $"[{DateTime.Now:yyyy-MM-dd HH:mm:ss}] [{source}] {ex.GetType().Name}: {ex.Message}{Environment.NewLine}{ex.StackTrace}{Environment.NewLine}{Environment.NewLine}";
                File.AppendAllText(logFile, entry);
            }
            catch
            {
                // Logging must never crash the application.
            }
        }

        private void FreezeSharedResources()
        {
            foreach (var key in new[] { "SoftCardShadow", "ElevatedCardShadow" })
            {
                if (Resources.Contains(key) && Resources[key] is Freezable freezable && freezable.CanFreeze && !freezable.IsFrozen)
                {
                    freezable.Freeze();
                }
            }
        }

        private void RegisterConverters()
        {
            // Register custom converters (only if not already defined in App.xaml)
            if (!Resources.Contains("FilterPeriodToBooleanConverter"))
            {
                var converter = new FilterPeriodToBooleanConverter();
                Resources.Add("FilterPeriodToBooleanConverter", converter);
            }
            if (!Resources.Contains("DecimalToCurrencyConverter"))
            {
                var decimalConverter = new DecimalToCurrencyConverter();
                Resources.Add("DecimalToCurrencyConverter", decimalConverter);
            }
            if (!Resources.Contains("IntToStringConverter"))
            {
                var intConverter = new IntToStringConverter();
                Resources.Add("IntToStringConverter", intConverter);
            }
            if (!Resources.Contains("StringToVisibilityConverter"))
            {
                var stringConverter = new StringToVisibilityConverter();
                Resources.Add("StringToVisibilityConverter", stringConverter);
            }
            if (!Resources.Contains("BooleanToVisibilityConverter"))
            {
                var boolConverter = new BooleanToVisibilityConverter();
                Resources.Add("BooleanToVisibilityConverter", boolConverter);
            }
        }
    }
}
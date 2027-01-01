using Newtonsoft.Json;
using System;
using System.IO;

namespace ElectricalPOS.Services
{
    public sealed class UserPreferences
    {
        public bool IsDarkMode { get; set; }
        public bool IsSidebarCollapsed { get; set; }
        public string DisplayCurrency { get; set; } = "SYP";
        public int LastProcessedYear { get; set; }
    }

    /// <summary>
    /// Persists user UI preferences (Light/Dark theme and sidebar collapsed state)
    /// locally in %LocalAppData%\ElectricalPOS\preferences.json.
    /// </summary>
    public static class UserPreferencesService
    {
        private static readonly string PreferencesPath = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "ElectricalPOS",
            "preferences.json");

        public static UserPreferences Current { get; private set; } = new();

        public static UserPreferences Load()
        {
            try
            {
                if (File.Exists(PreferencesPath))
                {
                    var json = File.ReadAllText(PreferencesPath);
                    var loaded = JsonConvert.DeserializeObject<UserPreferences>(json);
                    if (loaded != null)
                        Current = loaded;
                }
            }
            catch
            {
                Current = new UserPreferences();
            }

            return Current;
        }

        public static void Save(bool? isDarkMode = null, bool? isSidebarCollapsed = null, string? displayCurrency = null)
        {
            try
            {
                if (isDarkMode.HasValue) Current.IsDarkMode = isDarkMode.Value;
                if (isSidebarCollapsed.HasValue) Current.IsSidebarCollapsed = isSidebarCollapsed.Value;
                if (!string.IsNullOrWhiteSpace(displayCurrency))
                    Current.DisplayCurrency = displayCurrency == "USD" ? "USD" : "SYP";

                var directory = Path.GetDirectoryName(PreferencesPath);
                if (!string.IsNullOrEmpty(directory) && !Directory.Exists(directory))
                    Directory.CreateDirectory(directory);

                var json = JsonConvert.SerializeObject(Current, Formatting.Indented);
                File.WriteAllText(PreferencesPath, json);
            }
            catch
            {
                // Ignore preference write failures (e.g., restricted permissions)
            }
        }
    }
}

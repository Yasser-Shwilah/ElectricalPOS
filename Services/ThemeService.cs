using MaterialDesignThemes.Wpf;
using System;
using System.Windows;
using System.Windows.Media;

namespace ElectricalPOS.Services
{
    /// <summary>
    /// Manages live Light/Dark Executive FinTech theme switching across both
    /// custom DynamicResource tokens and MaterialDesignThemes.
    /// </summary>
    public static class ThemeService
    {
        public static bool IsDarkMode { get; private set; }
        public static event Action<bool>? ThemeChanged;

        public static void ToggleTheme() => ApplyTheme(!IsDarkMode);

        public static void ApplyTheme(bool darkMode)
        {
            IsDarkMode = darkMode;
            var resources = Application.Current?.Resources;
            if (resources == null) return;

            // Sync MaterialDesign base theme & brand colors
            try
            {
                var paletteHelper = new PaletteHelper();
                var theme = paletteHelper.GetTheme();
                theme.SetBaseTheme(darkMode ? BaseTheme.Dark : BaseTheme.Light);
                theme.SetPrimaryColor(darkMode
                    ? (Color)ColorConverter.ConvertFromString("#6366F1")
                    : (Color)ColorConverter.ConvertFromString("#4F46E5"));
                theme.SetSecondaryColor(darkMode
                    ? (Color)ColorConverter.ConvertFromString("#38BDF8")
                    : (Color)ColorConverter.ConvertFromString("#059669"));
                paletteHelper.SetTheme(theme);
            }
            catch
            {
                // Continue updating custom design tokens even if palette helper is unavailable
            }

            if (darkMode)
            {
                SetBrush(resources, "BackgroundBrush", "#090E1A");
                SetBrush(resources, "SurfaceBrush", "#111827");
                SetBrush(resources, "CardBackgroundBrush", "#131C2E");
                SetBrush(resources, "ElevatedSurfaceBrush", "#1A243B");
                SetBrush(resources, "TopBarBackgroundBrush", "#0F172A");
                SetBrush(resources, "TextPrimaryBrush", "#F8FAFC");
                SetBrush(resources, "TextSecondaryBrush", "#94A3B8");
                SetBrush(resources, "TextMutedBrush", "#64748B");
                SetBrush(resources, "DividerBrush", "#1F2A44");
                SetBrush(resources, "BorderBrush", "#24324F");
                SetBrush(resources, "CardBorderBrush", "#1F2A44");
                SetBrush(resources, "DataGridHeaderBrush", "#172033");
                SetBrush(resources, "DataGridAltRowBrush", "#0F172A");
                SetBrush(resources, "DataGridHoverRowBrush", "#1E293B");
                SetBrush(resources, "DataGridSelectedRowBrush", "#312E81");
                SetBrush(resources, "PrimarySoftBrush", "#1E1B4B");
                SetBrush(resources, "SuccessSoftBrush", "#064E3B");
                SetBrush(resources, "WarningSoftBrush", "#451A03");
                SetBrush(resources, "ErrorSoftBrush", "#450A0A");
                SetBrush(resources, "InfoSoftBrush", "#0C4A6E");
                SetBrush(resources, "ShortcutBadgeBgBrush", "#1E293B");
                SetBrush(resources, "ShortcutBadgeFgBrush", "#CBD5E1");
                SetBrush(resources, "WindowBorderBrush", "#1F2A44");

                SetGradient(resources, "WorkspaceGradientBrush", "#090E1A", "#0E1526");
                SetGradient(resources, "SidebarGradientBrush", "#060A14", "#0A1020");
                SetGradient(resources, "CardGradientBrush", "#131C2E", "#101828");
            }
            else
            {
                SetBrush(resources, "BackgroundBrush", "#F4F6FA");
                SetBrush(resources, "SurfaceBrush", "#FFFFFF");
                SetBrush(resources, "CardBackgroundBrush", "#FFFFFF");
                SetBrush(resources, "ElevatedSurfaceBrush", "#F8FAFC");
                SetBrush(resources, "TopBarBackgroundBrush", "#FFFFFF");
                SetBrush(resources, "TextPrimaryBrush", "#0F172A");
                SetBrush(resources, "TextSecondaryBrush", "#64748B");
                SetBrush(resources, "TextMutedBrush", "#94A3B8");
                SetBrush(resources, "DividerBrush", "#E2E8F0");
                SetBrush(resources, "BorderBrush", "#CBD5E1");
                SetBrush(resources, "CardBorderBrush", "#E2E8F0");
                SetBrush(resources, "DataGridHeaderBrush", "#F8FAFC");
                SetBrush(resources, "DataGridAltRowBrush", "#F8FAFC");
                SetBrush(resources, "DataGridHoverRowBrush", "#EEF2FF");
                SetBrush(resources, "DataGridSelectedRowBrush", "#E0E7FF");
                SetBrush(resources, "PrimarySoftBrush", "#EEF2FF");
                SetBrush(resources, "SuccessSoftBrush", "#ECFDF5");
                SetBrush(resources, "WarningSoftBrush", "#FFFBEB");
                SetBrush(resources, "ErrorSoftBrush", "#FEF2F2");
                SetBrush(resources, "InfoSoftBrush", "#F0F9FF");
                SetBrush(resources, "ShortcutBadgeBgBrush", "#F1F5F9");
                SetBrush(resources, "ShortcutBadgeFgBrush", "#475569");
                SetBrush(resources, "WindowBorderBrush", "#CBD5E1");

                SetGradient(resources, "WorkspaceGradientBrush", "#F4F6FA", "#ECEFF5");
                SetGradient(resources, "SidebarGradientBrush", "#0F172A", "#0B1222");
                SetGradient(resources, "CardGradientBrush", "#FFFFFF", "#F8FAFC");
            }

            UserPreferencesService.Save(isDarkMode: darkMode);
            ThemeChanged?.Invoke(darkMode);
        }

        private static void SetBrush(ResourceDictionary resources, string key, string hex)
        {
            var brush = new SolidColorBrush((Color)ColorConverter.ConvertFromString(hex));
            if (brush.CanFreeze) brush.Freeze();
            resources[key] = brush;
        }

        private static void SetGradient(ResourceDictionary resources, string key, string startHex, string endHex)
        {
            var gradient = new LinearGradientBrush(
                (Color)ColorConverter.ConvertFromString(startHex),
                (Color)ColorConverter.ConvertFromString(endHex),
                new Point(0, 0),
                new Point(0, 1));
            if (gradient.CanFreeze) gradient.Freeze();
            resources[key] = gradient;
        }
    }
}

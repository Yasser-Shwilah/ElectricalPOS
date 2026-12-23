using System;
using System.Runtime.InteropServices;
using System.Windows;
using System.Windows.Interop;
using System.Windows.Media;

namespace ElectricalPOS.Utilities
{
    public enum BackdropKind
    {
        Mica,
        MicaAlt,
        Acrylic
    }

    /// <summary>
    /// Safely applies native Windows 11 Mica / Mica Alt / Acrylic window backdrops
    /// and rounded window corners via DWM APIs, with graceful fallback on older Windows.
    /// </summary>
    public static class Windows11BackdropHelper
    {
        private const int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;
        private const int DWMWA_WINDOW_CORNER_PREFERENCE = 33;
        private const int DWMWA_BORDER_COLOR = 34;
        private const int DWMWA_SYSTEMBACKDROP_TYPE = 38;
        private const int DWMWA_MICA_EFFECT = 1029;

        private const int DWMWCP_ROUND = 2;

        // DWM_SYSTEMBACKDROP_TYPE values (Windows 11 22H2+ / build 22621+)
        private const int DWMSBT_MAINWINDOW = 2;       // Mica
        private const int DWMSBT_TRANSIENTWINDOW = 3;  // Acrylic
        private const int DWMSBT_TABBEDWINDOW = 4;     // Mica Alt

        [DllImport("dwmapi.dll", PreserveSig = true)]
        private static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int attrValue, int attrSize);

        [DllImport("dwmapi.dll", PreserveSig = true)]
        private static extern int DwmExtendFrameIntoClientArea(IntPtr hwnd, ref MARGINS pMarInset);

        [StructLayout(LayoutKind.Sequential)]
        private struct MARGINS
        {
            public int cxLeftWidth;
            public int cxRightWidth;
            public int cyTopHeight;
            public int cyBottomHeight;
        }

        /// <summary>
        /// Applies native Windows 11 backdrop and corner styling to a WPF Window.
        /// Returns true if a native Mica/Acrylic backdrop was applied; false if fallback styling should be used.
        /// </summary>
        public static bool ApplyBackdrop(Window window, BackdropKind kind, bool isDarkMode, uint? borderColorBgr = null)
        {
            if (window == null)
                return false;

            try
            {
                // Avoid modifying backdrop when High Contrast accessibility mode is enabled
                if (SystemParameters.HighContrast)
                    return false;

                var osVersion = Environment.OSVersion.Version;
                if (osVersion.Major < 10 || osVersion.Build < 22000)
                    return false;

                var hwnd = new WindowInteropHelper(window).Handle;
                if (hwnd == IntPtr.Zero)
                    return false;

                // Ensure WPF renders with a transparent HWND surface so DWM backdrop shows through
                var hwndSource = HwndSource.FromHwnd(hwnd);
                if (hwndSource?.CompositionTarget != null)
                {
                    hwndSource.CompositionTarget.BackgroundColor = Colors.Transparent;
                }

                // Extend DWM frame across the full client area for seamless backdrop
                var margins = new MARGINS
                {
                    cxLeftWidth = -1,
                    cxRightWidth = -1,
                    cyTopHeight = -1,
                    cyBottomHeight = -1
                };
                DwmExtendFrameIntoClientArea(hwnd, ref margins);

                // Immersive dark/light mode for title bar & system backdrop tint
                int darkValue = isDarkMode ? 1 : 0;
                DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, ref darkValue, Marshal.SizeOf<int>());

                // Native Windows 11 rounded corners
                int cornerPref = DWMWCP_ROUND;
                DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, ref cornerPref, Marshal.SizeOf<int>());

                // Optional subtle DWM border color (0x00BBGGRR)
                if (borderColorBgr.HasValue)
                {
                    int colorValue = unchecked((int)borderColorBgr.Value);
                    DwmSetWindowAttribute(hwnd, DWMWA_BORDER_COLOR, ref colorValue, Marshal.SizeOf<int>());
                }

                int hr;
                if (osVersion.Build >= 22621)
                {
                    int backdropType = kind switch
                    {
                        BackdropKind.Acrylic => DWMSBT_TRANSIENTWINDOW,
                        BackdropKind.MicaAlt => DWMSBT_TABBEDWINDOW,
                        _ => DWMSBT_MAINWINDOW
                    };
                    hr = DwmSetWindowAttribute(hwnd, DWMWA_SYSTEMBACKDROP_TYPE, ref backdropType, Marshal.SizeOf<int>());
                }
                else
                {
                    // Windows 11 21H2 legacy Mica attribute
                    int mica = 1;
                    hr = DwmSetWindowAttribute(hwnd, DWMWA_MICA_EFFECT, ref mica, Marshal.SizeOf<int>());
                }

                if (hr == 0)
                {
                    window.Background = Brushes.Transparent;
                    return true;
                }
            }
            catch
            {
                // Safely ignore on unsupported environments / virtualized renderers
            }

            return false;
        }
    }
}

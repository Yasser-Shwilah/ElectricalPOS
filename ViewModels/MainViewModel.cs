using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ElectricalPOS.Models;
using ElectricalPOS.Services;
using System;
using System.Collections.Generic;
using System.Collections.ObjectModel;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;

namespace ElectricalPOS.ViewModels
{
    public sealed class QuickNavItem
    {
        public string Key { get; init; } = string.Empty;
        public string Title { get; init; } = string.Empty;
        public string Subtitle { get; init; } = string.Empty;
        public string Category { get; init; } = string.Empty;
        public string Icon { get; init; } = "ViewDashboard";
        public string Shortcut { get; init; } = string.Empty;
    }

    public partial class MainViewModel : ObservableObject
    {
        private readonly Dictionary<string, object> _viewCache = new(StringComparer.OrdinalIgnoreCase);
        private readonly ExchangeRateService _exchangeRateService = new();
        private readonly List<QuickNavItem> _allQuickNavItems = new();

        public event Action? PageChanged;

        [ObservableProperty]
        private User currentUser;

        [ObservableProperty]
        private object? currentView;

        [ObservableProperty]
        private string activePageKey = "Sales";

        [ObservableProperty]
        private string currentPageTitle = "نقطة البيع";

        [ObservableProperty]
        private string currentPageSubtitle = "إصدار الفواتير وإدارة عمليات البيع السريع";

        [ObservableProperty]
        private string currentPageIcon = "CashRegister";

        [ObservableProperty]
        private string welcomeMessage = string.Empty;

        [ObservableProperty]
        private string userDisplayName = string.Empty;

        [ObservableProperty]
        private string roleDisplayName = string.Empty;

        [ObservableProperty]
        private string userInitial = "م";

        [ObservableProperty]
        private string liveExchangeRateText = "جارٍ التحميل...";

        [ObservableProperty]
        private bool isSidebarCollapsed;

        [ObservableProperty]
        private bool isDarkTheme;

        [ObservableProperty]
        private bool isCommandPaletteOpen;

        [ObservableProperty]
        private string commandSearchText = string.Empty;

        public ObservableCollection<QuickNavItem> FilteredQuickNavItems { get; } = new();

        public bool IsAdmin => CurrentUser?.Role == "Admin";
        public bool IsAccountant => CurrentUser?.Role == "Accountant";

        public bool CanShowSuppliers => IsAdmin;
        public bool CanShowCustomers => IsAdmin;
        public bool CanShowCategories => IsAdmin;
        public bool CanShowUsers => IsAdmin;
        public bool CanShowProducts => IsAdmin;
        public bool CanShowSales => IsAdmin || IsAccountant;
        public bool CanShowPriceList => IsAdmin || IsAccountant;
        public bool CanShowPurchases => IsAdmin;
        public bool CanShowInventory => IsAdmin;
        public bool CanShowCash => IsAdmin;
        public bool CanShowShopExpenses => IsAdmin;
        public bool CanShowInvoices => IsAdmin;
        public bool CanShowStatistics => IsAdmin;
        public bool CanShowBackup => IsAdmin;
        public bool CanShowStockAudit => IsAdmin;
        public bool CanShowExchangeRates => IsAdmin || IsAccountant;

        public bool ShowInventorySection => CanShowProducts || CanShowInventory || CanShowStockAudit || CanShowPurchases || CanShowSuppliers || CanShowCustomers;
        public bool ShowFinanceSection => CanShowCash || CanShowInvoices || CanShowExchangeRates || CanShowStatistics;
        public bool ShowAdminSection => IsAdmin;

        public MainViewModel(User user)
        {
            CurrentUser = user;
            RoleDisplayName = user.Role == "Admin" ? "مدير النظام" : "محاسب";
            UserDisplayName = string.IsNullOrWhiteSpace(user.FullName) ? user.Username : user.FullName;
            UserInitial = string.IsNullOrWhiteSpace(UserDisplayName) ? "م" : UserDisplayName.Trim()[0].ToString().ToUpper();
            WelcomeMessage = $"مرحباً، {UserDisplayName} ({RoleDisplayName})";
            IsDarkTheme = ThemeService.IsDarkMode;

            BuildQuickNavCatalog();
            FilterQuickNavItems();

            // Set Sales as the default view and cache it
            Navigate("Sales", "نقطة البيع", "إصدار الفواتير وإدارة عمليات البيع السريع", "CashRegister",
                () => new Views.SalesManagementView(CurrentUser));

            _ = RefreshExchangeRateAsync();
        }

        private void BuildQuickNavCatalog()
        {
            void Add(bool allowed, string key, string title, string subtitle, string category, string icon, string shortcut = "")
            {
                if (!allowed) return;
                _allQuickNavItems.Add(new QuickNavItem
                {
                    Key = key,
                    Title = title,
                    Subtitle = subtitle,
                    Category = category,
                    Icon = icon,
                    Shortcut = shortcut
                });
            }

            Add(CanShowSales, "Sales", "نقطة البيع (المبيعات)", "إصدار الفواتير وإدارة عمليات البيع السريع", "العمليات اليومية", "CashRegister", "Alt+1");
            Add(CanShowPriceList, "PriceList", "لائحة الأسعار", "البحث الفوري عن سعر المنتج والكمية المتبقية", "العمليات اليومية", "TagOutline", "Alt+2");
            Add(CanShowPurchases, "Purchases", "المشتريات", "إدارة فواتير الشراء من الموردين", "المخزون والتجارة", "CartOutline");
            Add(CanShowProducts, "Products", "المنتجات والأصناف", "إضافة وتعديل وحذف المنتجات والأسعار", "المخزون والتجارة", "PackageVariant");
            Add(CanShowInventory, "Inventory", "المخزون", "متابعة الكميات وحركات المستودع", "المخزون والتجارة", "Warehouse");
            Add(CanShowStockAudit, "StockAudit", "الجرد الشامل", "مطابقة المخزون الفعلي والصندوق", "المخزون والتجارة", "ClipboardCheckOutline");
            Add(CanShowSuppliers, "Suppliers", "الموردون", "إدارة حسابات الموردين والدفعات", "المخزون والتجارة", "TruckDeliveryOutline");
            Add(CanShowCustomers, "Customers", "العملاء", "إدارة حسابات الزبائن والذمم", "المخزون والتجارة", "AccountGroupOutline");
            Add(CanShowCash, "Cash", "الصندوق والإيرادات", "إدارة الحركات النقدية والمصاريف", "المالية والتقارير", "CashMultiple");
            Add(CanShowShopExpenses, "ShopExpenses", "مصروفات المحل", "تسجيل ومراجعة مصروفات المحل بعملات متعددة", "المالية والتقارير", "ReceiptTextMinus");
            Add(CanShowInvoices, "Invoices", "الفواتير", "استعراض وبحث وطباعة الفواتير السابقة", "المالية والتقارير", "FileDocumentOutline");
            Add(CanShowExchangeRates, "ExchangeRates", "أسعار الصرف", "عرض وتحديث سعر صرف الدولار والليرة", "المالية والتقارير", "CurrencyUsd");
            Add(CanShowStatistics, "Statistics", "لوحة الإحصائيات", "تحليلات الأداء والرسوم البيانية التفاعلية", "المالية والتقارير", "ChartAreaspline");
            Add(IsAdmin, "Categories", "التصنيفات", "تنظيم فئات الأجهزة الكهربائية", "الإدارة", "TagMultipleOutline");
            Add(IsAdmin, "Users", "المستخدمون والصلاحيات", "إدارة حسابات النظام والأدوار", "الإدارة", "AccountCogOutline");
            Add(IsAdmin, "Backup", "النسخ الاحتياطي", "حماية واستعادة قاعدة البيانات", "الإدارة", "CloudUploadOutline");
        }

        partial void OnCommandSearchTextChanged(string value) => FilterQuickNavItems();

        private void FilterQuickNavItems()
        {
            FilteredQuickNavItems.Clear();
            var query = (CommandSearchText ?? string.Empty).Trim();
            var matches = string.IsNullOrEmpty(query)
                ? _allQuickNavItems
                : _allQuickNavItems.Where(i =>
                    i.Title.Contains(query, StringComparison.CurrentCultureIgnoreCase) ||
                    i.Subtitle.Contains(query, StringComparison.CurrentCultureIgnoreCase) ||
                    i.Category.Contains(query, StringComparison.CurrentCultureIgnoreCase));

            foreach (var item in matches)
                FilteredQuickNavItems.Add(item);
        }

        public async Task RefreshExchangeRateAsync()
        {
            try
            {
                var rate = await _exchangeRateService.GetActiveRateAsync();
                LiveExchangeRateText = rate != null && rate.USDToSYP > 0
                    ? $"1$ = {rate.USDToSYP:N0} ل.س"
                    : "غير محدد";
            }
            catch
            {
                LiveExchangeRateText = "غير متاح";
            }
        }

        private void Navigate(string key, string title, string subtitle, string icon, Func<object> factory)
        {
            if (!_viewCache.TryGetValue(key, out var view))
            {
                view = factory();
                _viewCache[key] = view;
            }

            ActivePageKey = key;
            CurrentPageTitle = title;
            CurrentPageSubtitle = subtitle;
            CurrentPageIcon = icon;
            CurrentView = view;
            IsCommandPaletteOpen = false;
            CommandSearchText = string.Empty;

            PageChanged?.Invoke();

            // Refresh live exchange rate quietly when navigating from exchange rates
            if (key == "Sales" || key == "ExchangeRates")
                _ = RefreshExchangeRateAsync();
        }

        [RelayCommand]
        public void NavigateByKey(string? key)
        {
            switch (key)
            {
                case "Sales": ShowSales(); break;
                case "PriceList": ShowPriceList(); break;
                case "Purchases": ShowPurchases(); break;
                case "Products": ShowProducts(); break;
                case "Inventory": ShowInventory(); break;
                case "StockAudit": ShowStockAudit(); break;
                case "Suppliers": ShowSuppliers(); break;
                case "Customers": ShowCustomers(); break;
                case "Cash": ShowCash(); break;
                case "ShopExpenses": ShowShopExpenses(); break;
                case "Invoices": ShowInvoices(); break;
                case "ExchangeRates": ShowExchangeRates(); break;
                case "Statistics": ShowStatistics(); break;
                case "Categories": ShowCategories(); break;
                case "Users": ShowUsers(); break;
                case "Backup": ShowBackup(); break;
            }
        }

        [RelayCommand]
        private void ShowSales()
        {
            if (!CanShowSales) return;
            Navigate("Sales", "نقطة البيع", "إصدار الفواتير وإدارة عمليات البيع السريع", "CashRegister",
                () => new Views.SalesManagementView(CurrentUser));
        }

        [RelayCommand]
        private void ShowPriceList()
        {
            if (!CanShowPriceList) return;
            Navigate("PriceList", "لائحة الأسعار", "البحث الفوري عن سعر المنتج والكمية المتبقية", "TagOutline",
                () => new Views.PriceListView());
        }

        [RelayCommand]
        private void ShowPurchases()
        {
            if (!CanShowPurchases) return;
            Navigate("Purchases", "المشتريات", "إدارة المشتريات وفواتير الشراء من الموردين", "CartOutline",
                () => new Views.PurchaseManagementView());
        }

        [RelayCommand]
        private void ShowProducts()
        {
            if (!CanShowProducts) return;
            Navigate("Products", "المنتجات والأصناف", "إضافة وتعديل وحذف المنتجات والأسعار", "PackageVariant",
                () => new Views.ProductManagementView());
        }

        [RelayCommand]
        private void ShowInventory()
        {
            if (!CanShowInventory) return;
            Navigate("Inventory", "المخزون", "إدارة المستودع ومراقبة حركات المخزون", "Warehouse",
                () => new Views.InventoryManagementView());
        }

        [RelayCommand]
        private void ShowStockAudit()
        {
            if (!CanShowStockAudit) return;
            Navigate("StockAudit", "الجرد الشامل", "الجرد الفعلي للمخزون ومطابقة الصندوق", "ClipboardCheckOutline",
                () => new Views.StockAuditView());
        }

        [RelayCommand]
        private void ShowSuppliers()
        {
            if (!CanShowSuppliers) return;
            Navigate("Suppliers", "الموردون", "إدارة الموردين وحساباتهم والدفعات", "TruckDeliveryOutline",
                () => new Views.SupplierManagementView());
        }

        [RelayCommand]
        private void ShowCustomers()
        {
            if (!CanShowCustomers) return;
            Navigate("Customers", "العملاء", "إدارة العملاء وحساباتهم والذمم", "AccountGroupOutline",
                () => new Views.CustomerManagementView());
        }

        [RelayCommand]
        private void ShowCash()
        {
            if (!CanShowCash) return;
            Navigate("Cash", "الصندوق والإيرادات", "إدارة الصندوق والمصاريف والتدفق النقدي", "CashMultiple",
                () => new Views.CashManagementView());
        }

        [RelayCommand]
        private void ShowShopExpenses()
        {
            if (!CanShowShopExpenses) return;
            Navigate("ShopExpenses", "مصروفات المحل", "تسجيل المصروفات ومتابعة أثرها على رصيد الصندوق", "ReceiptTextMinus",
                () => new Views.ShopExpensesView(CurrentUser));
        }

        [RelayCommand]
        private void ShowInvoices()
        {
            if (!CanShowInvoices) return;
            Navigate("Invoices", "الفواتير", "استعراض الفواتير السابقة وإعادة الطباعة", "FileDocumentOutline",
                () => new Views.InvoicesView(CurrentUser));
        }

        [RelayCommand]
        private void ShowExchangeRates()
        {
            if (!CanShowExchangeRates) return;
            Navigate("ExchangeRates", "إدارة أسعار الصرف", "عرض وتحديث سعر صرف الدولار مقابل الليرة السورية", "CurrencyUsd",
                () => new Views.ExchangeRateManagementView(CurrentUser));
        }

        [RelayCommand]
        private void ShowStatistics()
        {
            if (!CanShowStatistics) return;
            Navigate("Statistics", "لوحة الإحصائيات", "تحليلات الأداء والرسوم البيانية التفاعلية", "ChartAreaspline",
                () => new Views.StatisticsView());
        }

        [RelayCommand]
        private void ShowCategories()
        {
            if (!IsAdmin) return;
            Navigate("Categories", "التصنيفات", "إدارة فئات وتصنيفات الأجهزة الكهربائية", "TagMultipleOutline",
                () => new Views.CategoryManagementView());
        }

        [RelayCommand]
        private void ShowUsers()
        {
            if (!IsAdmin) return;
            Navigate("Users", "المستخدمون والصلاحيات", "إدارة حسابات الموظفين والأدوار", "AccountCogOutline",
                () => new Views.UserManagementView());
        }

        [RelayCommand]
        private void ShowBackup()
        {
            if (!IsAdmin) return;
            Navigate("Backup", "النسخ الاحتياطي", "النسخ الاحتياطي واستعادة قاعدة البيانات بأمان", "CloudUploadOutline",
                () => new Views.BackupManagementView());
        }

        [RelayCommand]
        private void ToggleSidebar() => IsSidebarCollapsed = !IsSidebarCollapsed;

        [RelayCommand]
        private void ToggleTheme()
        {
            ThemeService.ToggleTheme();
            IsDarkTheme = ThemeService.IsDarkMode;
            NotificationService.ShowInfo(
                IsDarkTheme ? "تم تفعيل الوضع الداكن المريح للعين" : "تم تفعيل الوضع الفاتح العصري",
                "تغيير المظهر",
                2200);
        }

        [RelayCommand]
        private void OpenCommandPalette()
        {
            CommandSearchText = string.Empty;
            IsCommandPaletteOpen = true;
        }

        [RelayCommand]
        private void CloseCommandPalette() => IsCommandPaletteOpen = false;

        [RelayCommand]
        private void Logout()
        {
            Application.Current.Dispatcher.Invoke(() =>
            {
                var loginWindow = new Views.LoginWindow();
                loginWindow.Show();

                foreach (Window window in Application.Current.Windows)
                {
                    if (window is Views.MainWindow)
                    {
                        window.Close();
                        break;
                    }
                }
            });
        }
    }
}

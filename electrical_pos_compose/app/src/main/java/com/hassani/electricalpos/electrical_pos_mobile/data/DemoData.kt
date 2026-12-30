package com.hassani.electricalpos.electrical_pos_mobile.data

import java.util.Calendar
import java.util.Date

object DemoData {
    const val DEFAULT_EXCHANGE_RATE = 11500.0

    val demoAdmin = UserModel(
        id = 1,
        username = "admin",
        fullName = "نبيل الحساني",
        role = "Admin",
    )

    fun createUsers(): List<UserModel> = listOf(
        demoAdmin,
        UserModel(2, "cashier1", "أحمد الخطيب", "Accountant"),
        UserModel(3, "sales2", "سامر يوسف", "Accountant"),
    )

    val categories = listOf(
        CategoryModel(1, "برادات", 3),
        CategoryModel(2, "غسالات", 3),
        CategoryModel(3, "شاشات", 2),
        CategoryModel(4, "مكيفات", 2),
        CategoryModel(5, "أجهزة مطبخ", 3),
    )

    fun createProducts(): List<ProductModel> = listOf(
        ProductModel(101, "براد سامسونج إنفرتر 18 قدم", 1, "برادات", 520.0, 640.0, "SM-RB38", 9),
        ProductModel(102, "براد LG ديجيتال 21 قدم", 1, "برادات", 690.0, 830.0, "LG-GN602", 4),
        ProductModel(103, "براد هاير نوفروست 14 قدم", 1, "برادات", 360.0, 445.0, "HR-320", 14),
        ProductModel(104, "غسالة LG أوتوماتيك 9 كيلو", 2, "غسالات", 410.0, 510.0, "LG-F4V5", 7),
        ProductModel(105, "غسالة سامسونج إيكوبابل 8 كيلو", 2, "غسالات", 375.0, 465.0, "SM-WW80", 3),
        ProductModel(106, "غسالة بيكو نصف أوتوماتيك 10 كيلو", 2, "غسالات", 175.0, 230.0, "BK-TT10", 16),
        ProductModel(107, "شاشة سامسونج سمارت 55 بوصة 4K", 3, "شاشات", 390.0, 485.0, "SM-DU7000", 6),
        ProductModel(108, "شاشة TCL QLED 50 بوصة", 3, "شاشات", 295.0, 370.0, "TCL-C645", 0),
        ProductModel(109, "مكيف جري إنفرتر 1.5 طن", 4, "مكيفات", 455.0, 560.0, "GR-18INV", 11),
        ProductModel(110, "مكيف ميديا سبليت 2 طن", 4, "مكيفات", 540.0, 660.0, "MD-24PRO", 2),
        ProductModel(111, "خلاط براون مالتي كويك 9", 5, "أجهزة مطبخ", 62.0, 88.0, "BR-MQ9", 24),
        ProductModel(112, "ميكروويف سامسونج 28 لتر", 5, "أجهزة مطبخ", 98.0, 132.0, "SM-MG28", 12),
        ProductModel(113, "قلاية هوائية فيليبس XXL", 5, "أجهزة مطبخ", 115.0, 158.0, "PH-HD9650", 18),
    )

    private fun ago(minutes: Int = 0, hours: Int = 0, days: Int = 0): Date {
        val ms = (minutes * 60L + hours * 3600L + days * 86400L) * 1000L
        return Date(System.currentTimeMillis() - ms)
    }

    fun createInvoices(): List<SaleRecord> = listOf(
        SaleRecord(
            id = 1,
            invoiceNumber = "INV-20261227-0014",
            date = ago(minutes = 25),
            totalAmount = 1150.0,
            discount = 20.0,
            profit = 235.0,
            currency = "USD",
            exchangeRateAtSale = DEFAULT_EXCHANGE_RATE,
            customerName = "أحمد العلي",
            customerPhone = "0933 882 119",
            itemsCount = 2,
            items = listOf(
                SaleItemDetail(101, "براد سامسونج إنفرتر 18 قدم", 1, 640.0, 640.0),
                SaleItemDetail(104, "غسالة LG أوتوماتيك 9 كيلو", 1, 510.0, 510.0),
            ),
        ),
        SaleRecord(
            id = 2,
            invoiceNumber = "INV-20261227-0013",
            date = ago(hours = 2),
            totalAmount = 560.0,
            discount = 0.0,
            profit = 105.0,
            currency = "SYP",
            exchangeRateAtSale = DEFAULT_EXCHANGE_RATE,
            originalSypTotal = 560.0 * DEFAULT_EXCHANGE_RATE,
            customerName = "سامر الحسن",
            itemsCount = 1,
            items = listOf(
                SaleItemDetail(109, "مكيف جري إنفرتر 1.5 طن", 1, 560.0, 560.0),
            ),
        ),
        SaleRecord(
            id = 3,
            invoiceNumber = "INV-20261227-0012",
            date = ago(hours = 4),
            totalAmount = 290.0,
            discount = 10.0,
            profit = 72.0,
            currency = "USD",
            exchangeRateAtSale = DEFAULT_EXCHANGE_RATE,
            customerName = "منى خليل",
            itemsCount = 2,
            items = listOf(
                SaleItemDetail(112, "ميكروويف سامسونج 28 لتر", 1, 132.0, 132.0),
                SaleItemDetail(113, "قلاية هوائية فيليبس XXL", 1, 158.0, 158.0),
            ),
        ),
        SaleRecord(
            id = 4,
            invoiceNumber = "INV-20261226-0041",
            date = ago(days = 1),
            totalAmount = 1470.0,
            discount = 30.0,
            profit = 295.0,
            currency = "USD",
            exchangeRateAtSale = DEFAULT_EXCHANGE_RATE,
            customerName = "معرض النور للكهربائيات",
            itemsCount = 3,
        ),
        SaleRecord(
            id = 5,
            invoiceNumber = "INV-20261225-0038",
            date = ago(days = 2),
            totalAmount = 830.0,
            discount = 0.0,
            profit = 140.0,
            currency = "SYP",
            exchangeRateAtSale = DEFAULT_EXCHANGE_RATE,
            originalSypTotal = 830.0 * DEFAULT_EXCHANGE_RATE,
            customerName = "محمود درويش",
            itemsCount = 1,
        ),
    )

    fun createPurchases(): List<PurchaseRecord> = listOf(
        PurchaseRecord(
            id = 1,
            date = ago(days = 1),
            supplierId = 1,
            supplierName = "شركة المتوسط للتوريدات",
            totalAmount = 4200.0,
            paidAmount = 2000.0,
            debt = 2200.0,
            isPaid = false,
            itemsCount = 2,
            items = listOf(
                PurchaseItemModel(101, "براد سامسونج إنفرتر 18 قدم", 5, 520.0, 2600.0),
                PurchaseItemModel(104, "غسالة LG أوتوماتيك 9 كيلو", 4, 400.0, 1600.0),
            ),
        ),
        PurchaseRecord(
            id = 2,
            date = ago(days = 4),
            supplierId = 2,
            supplierName = "الوكيل المعتمد للأجهزة الحديثة",
            totalAmount = 1850.0,
            paidAmount = 1850.0,
            debt = 0.0,
            isPaid = true,
            itemsCount = 1,
            items = listOf(
                PurchaseItemModel(109, "مكيف جري إنفرتر 1.5 طن", 4, 462.5, 1850.0),
            ),
        ),
    )

    fun createStockMovements(): List<StockMovementModel> = listOf(
        StockMovementModel(1, 101, "براد سامسونج إنفرتر 18 قدم", "Sale", -1, ago(minutes = 25), "INV-20261227-0014"),
        StockMovementModel(2, 104, "غسالة LG أوتوماتيك 9 كيلو", "Sale", -1, ago(minutes = 25), "INV-20261227-0014"),
        StockMovementModel(3, 109, "مكيف جري إنفرتر 1.5 طن", "Sale", -1, ago(hours = 2), "INV-20261227-0013"),
        StockMovementModel(4, 101, "براد سامسونج إنفرتر 18 قدم", "Purchase", 5, ago(days = 1), "PUR-1"),
        StockMovementModel(5, 104, "غسالة LG أوتوماتيك 9 كيلو", "Purchase", 4, ago(days = 1), "PUR-1"),
        StockMovementModel(6, 108, "شاشة TCL QLED 50 بوصة", "Adjustment", -1, ago(days = 2), "جرد مستودع"),
    )

    fun createBackups(): List<BackupRecord> = listOf(
        BackupRecord(
            id = 1,
            fileName = "ElectricalPOSDB_20261228_090000.bak",
            filePath = "C:\\SQLBackups\\ElectricalPOSDB_20261228_090000.bak",
            fileSize = 14_820_352L,
            backupType = "Automatic",
            status = "Completed",
            description = "نسخة تلقائية صباحية",
            createdAt = ago(hours = 5),
            createdBy = "النظام",
        ),
        BackupRecord(
            id = 2,
            fileName = "ElectricalPOSDB_20261226_213000.bak",
            filePath = "C:\\SQLBackups\\ElectricalPOSDB_20261226_213000.bak",
            fileSize = 14_510_080L,
            backupType = "Manual",
            status = "Completed",
            description = "قبل جرد نهاية الأسبوع",
            createdAt = ago(days = 2),
            createdBy = "نبيل الحساني",
        ),
    )

    val customers = listOf(
        PartnerModel(1, "معرض النور للكهربائيات", "0944 123 456", 1450.0),
        PartnerModel(2, "أحمد العلي", "0933 882 119", 320.0),
        PartnerModel(3, "مؤسسة الشام التجارية", "0955 771 204", 0.0),
    )

    val suppliers = listOf(
        PartnerModel(1, "شركة المتوسط للتوريدات", "011 223 4455", 4200.0),
        PartnerModel(2, "الوكيل المعتمد للأجهزة الحديثة", "0944 990 112", 1850.0),
    )

    val SHOP_EXPENSE_CATEGORIES = listOf(
        "إيجار المحل",
        "رواتب وأجور",
        "كهرباء ومياه",
        "اتصالات وإنترنت",
        "نقل ومواصلات",
        "صيانة وإصلاح",
        "مستلزمات وقرطاسية",
        "ضيافة ونظافة",
        "رسوم حكومية",
        "أخرى",
    )

    fun createCashTransactions(): List<CashTransactionModel> = listOf(
        CashTransactionModel(1, ago(minutes = 25), "Income", 1150.0, "USD", 1150.0, "مبيعات فاتورة INV-20261227-0014"),
        CashTransactionModel(2, ago(hours = 2), "Income", 560.0, "SYP", 560.0 * DEFAULT_EXCHANGE_RATE, "مبيعات فاتورة INV-20261227-0013"),
        CashTransactionModel(
            id = 3,
            date = ago(hours = 6),
            type = "مصروف",
            amountUsd = 180.0,
            currency = "USD",
            originalAmount = 180.0,
            description = "شحن ونقل بضاعة",
            expenseCategory = "نقل ومواصلات",
            paidTo = "مكتب الشام للشحن",
            referenceNumber = "EXP-104",
            recordedByName = "نبيل الحساني",
        ),
        CashTransactionModel(
            id = 4,
            date = ago(days = 1),
            type = "مصروف",
            amountUsd = 95.0,
            currency = "SYP",
            originalAmount = 95.0 * DEFAULT_EXCHANGE_RATE,
            description = "مصاريف كهرباء وصيانة المعرض",
            expenseCategory = "كهرباء ومياه",
            paidTo = "شركة الكهرباء",
            referenceNumber = "EXP-103",
            recordedByName = "نبيل الحساني",
            exchangeRateAtTransaction = DEFAULT_EXCHANGE_RATE,
        ),
    )

    fun createShopExpenses(): List<ShopExpenseModel> = listOf(
        ShopExpenseModel(
            id = 3,
            date = ago(hours = 6),
            amountUsd = 180.0,
            originalAmount = 180.0,
            currency = "USD",
            category = "نقل ومواصلات",
            description = "شحن ونقل بضاعة",
            paidTo = "مكتب الشام للشحن",
            referenceNumber = "EXP-104",
            recordedByName = "نبيل الحساني",
        ),
        ShopExpenseModel(
            id = 4,
            date = ago(days = 1),
            amountUsd = 95.0,
            originalAmount = 95.0 * DEFAULT_EXCHANGE_RATE,
            currency = "SYP",
            exchangeRateAtTransaction = DEFAULT_EXCHANGE_RATE,
            category = "كهرباء ومياه",
            description = "مصاريف كهرباء وصيانة المعرض",
            paidTo = "شركة الكهرباء",
            referenceNumber = "EXP-103",
            recordedByName = "نبيل الحساني",
        ),
    )

    fun createDashboard(rate: Double): DashboardData = DashboardData(
        selectedYear = Calendar.getInstance().get(Calendar.YEAR),
        todaySales = 2000.0,
        todayProfit = 412.0,
        todaySalesCount = 9,
        weekSales = 14850.0,
        weekProfit = 3120.0,
        monthSales = 52400.0,
        monthProfit = 11280.0,
        monthExpenses = 1940.0,
        totalProducts = 13,
        totalCustomers = 48,
        lowStockCount = 3,
        outOfStockCount = 1,
        activeExchangeRate = rate,
        last7Days = listOf(
            ChartPoint("12/21", 1620.0, 340.0),
            ChartPoint("12/22", 2140.0, 465.0),
            ChartPoint("12/23", 1890.0, 390.0),
            ChartPoint("12/24", 2780.0, 610.0),
            ChartPoint("12/25", 2320.0, 495.0),
            ChartPoint("12/26", 2100.0, 408.0),
            ChartPoint("12/27", 2000.0, 412.0),
        ),
        monthlySales = listOf(
            ChartPoint("ك2", 4100.0, 820.0),
            ChartPoint("شباط", 3800.0, 790.0),
            ChartPoint("آذار", 4650.0, 980.0),
            ChartPoint("نيسان", 4920.0, 1090.0),
            ChartPoint("أيار", 5300.0, 1150.0),
            ChartPoint("حزيران", 6100.0, 1340.0),
            ChartPoint("تموز", 5850.0, 1290.0),
            ChartPoint("آب", 6420.0, 1410.0),
            ChartPoint("أيلول", 5200.0, 1110.0),
            ChartPoint("ت1", 4880.0, 1040.0),
            ChartPoint("ت2", 5450.0, 1190.0),
            ChartPoint("ك1", 5900.0, 1280.0),
        ),
        categorySales = listOf(
            NameValuePoint("برادات", 18400.0),
            NameValuePoint("غسالات", 12900.0),
            NameValuePoint("مكيفات", 10600.0),
            NameValuePoint("شاشات", 6400.0),
            NameValuePoint("أجهزة مطبخ", 4100.0),
        ),
        availableYears = listOf(
            Calendar.getInstance().get(Calendar.YEAR),
            Calendar.getInstance().get(Calendar.YEAR) - 1,
        ),
        profitByCategory = listOf(
            NameValuePoint("برادات", 3680.0),
            NameValuePoint("غسالات", 2710.0),
            NameValuePoint("مكيفات", 2220.0),
            NameValuePoint("شاشات", 1360.0),
            NameValuePoint("أجهزة مطبخ", 1310.0),
        ),
        topSellingProducts = listOf(
            NameValuePoint("براد سامسونج إنفرتر 18 قدم", 14.0),
            NameValuePoint("غسالة LG أوتوماتيك 9 كيلو", 11.0),
            NameValuePoint("مكيف جري إنفرتر 1.5 طن", 9.0),
            NameValuePoint("قلاية هوائية فيليبس XXL", 18.0),
            NameValuePoint("خلاط براون مالتي كويك 9", 22.0),
            NameValuePoint("شاشة سامسونج سمارت 55 بوصة 4K", 7.0),
        ),
        topProfitableProducts = createProducts()
            .sortedByDescending { it.profitMarginUsd }
            .take(6)
            .map { NameValuePoint(it.name, it.profitMarginUsd) },
        inventoryByCategory = createProducts()
            .groupBy { it.categoryName }
            .map { (cat, list) -> NameValuePoint(cat, list.sumOf { it.quantity }.toDouble()) }
            .sortedByDescending { it.value },
    )
}

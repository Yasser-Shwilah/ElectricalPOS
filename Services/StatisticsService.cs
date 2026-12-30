using ElectricalPOS.Models;
using Microsoft.EntityFrameworkCore;
using Newtonsoft.Json;

namespace ElectricalPOS.Services
{
    public class StatisticsService
    {
        private readonly SaleService _saleService = new();
        private readonly PurchaseService _purchaseService = new();
        private readonly ProductService _productService = new();
        private readonly CategoryService _categoryService = new();
        private readonly CustomerService _customerService = new();
        private readonly SupplierService _supplierService = new();
        private readonly CashTransactionService _cashTransactionService = new();

        // Get dashboard summary KPIs
        public async Task<DashboardSummary> GetDashboardSummaryAsync()
        {
            using var context = new ElectricalPOSContext();
            var today = DateTime.Today;
            var startOfWeek = today.AddDays(-(int)today.DayOfWeek);
            var startOfMonth = new DateTime(today.Year, today.Month, 1);

            var todayEnd = today.AddDays(1);

            // Today's stats (SQL aggregate — zero row materialization)
            var todayQuery = context.Sales.AsNoTracking().Where(s => s.Date >= today && s.Date < todayEnd);
            var todaySalesTotal = await todayQuery.SumAsync(s => (decimal?)s.TotalAmount) ?? 0m;
            var todayProfit = await todayQuery.SumAsync(s => (decimal?)s.Profit) ?? 0m;
            var todaySalesCount = await todayQuery.CountAsync();

            // This week's stats
            var weekQuery = context.Sales.AsNoTracking().Where(s => s.Date >= startOfWeek && s.Date < todayEnd);
            var weekSalesTotal = await weekQuery.SumAsync(s => (decimal?)s.TotalAmount) ?? 0m;
            var weekProfit = await weekQuery.SumAsync(s => (decimal?)s.Profit) ?? 0m;

            // This month's stats
            var monthQuery = context.Sales.AsNoTracking().Where(s => s.Date >= startOfMonth && s.Date < todayEnd);
            var monthSalesTotal = await monthQuery.SumAsync(s => (decimal?)s.TotalAmount) ?? 0m;
            var monthProfit = await monthQuery.SumAsync(s => (decimal?)s.Profit) ?? 0m;

            // Total counts
            var totalProducts = await context.Products.SumAsync(p => p.Quantity);
            var totalCustomers = await context.Customers.CountAsync();
            var totalSuppliers = await context.Suppliers.CountAsync();

            // Low stock products (quantity <= 1)
            var lowStockCount = await context.Products
                .Where(p => p.Quantity <= 1)
                .CountAsync();

            // Out of stock products
            var outOfStockCount = await context.Products
                .Where(p => p.Quantity == 0)
                .CountAsync();

            // Total expenses this month
            var monthExpenses = await GetMonthlyExpensesFromCashTransactionsAsync(startOfMonth);

            // Total debt from suppliers
            var totalSupplierDebt = await context.Suppliers
                .SumAsync(s => s.TotalDebt);

            return new DashboardSummary
            {
                TodaySales = todaySalesTotal,
                TodayProfit = todayProfit,
                TodaySalesCount = todaySalesCount,
                WeekSales = weekSalesTotal,
                WeekProfit = weekProfit,
                MonthSales = monthSalesTotal,
                MonthProfit = monthProfit,
                TotalProducts = totalProducts,
                TotalCustomers = totalCustomers,
                TotalSuppliers = totalSuppliers,
                LowStockCount = lowStockCount,
                OutOfStockCount = outOfStockCount,
                MonthExpenses = monthExpenses,
                TotalSupplierDebt = totalSupplierDebt
            };
        }

        // Get sales data for the last 7 days
        public async Task<List<DailySalesData>> GetLast7DaysSalesAsync()
        {
            using var context = new ElectricalPOSContext();
            var result = new List<DailySalesData>();
            var today = DateTime.Today;

            for (int i = 6; i >= 0; i--)
            {
                var date = today.AddDays(-i);
                var daySales = await context.Sales
                    .Where(s => s.Date.Date == date)
                    .ToListAsync();

                result.Add(new DailySalesData
                {
                    Date = date,
                    DateString = date.ToString("yyyy-MM-dd"),
                    DayName = GetArabicDayName(date.DayOfWeek),
                    Sales = daySales.Sum(s => s.TotalAmount),
                    Profit = daySales.Sum(s => s.Profit),
                    Count = daySales.Count
                });
            }

            return result;
        }

        // Get sales data for the last 30 days
        public async Task<List<DailySalesData>> GetLast30DaysSalesAsync()
        {
            using var context = new ElectricalPOSContext();
            var result = new List<DailySalesData>();
            var today = DateTime.Today;

            for (int i = 29; i >= 0; i--)
            {
                var date = today.AddDays(-i);
                var daySales = await context.Sales
                    .Where(s => s.Date.Date == date)
                    .ToListAsync();

                result.Add(new DailySalesData
                {
                    Date = date,
                    DateString = date.ToString("yyyy-MM-dd"),
                    DayName = date.ToString("dd/MM"),
                    Sales = daySales.Sum(s => s.TotalAmount),
                    Profit = daySales.Sum(s => s.Profit),
                    Count = daySales.Count
                });
            }

            return result;
        }

        // Get monthly sales for the last 12 months
        public async Task<List<MonthlySalesData>> GetLast12MonthsSalesAsync()
        {
            using var context = new ElectricalPOSContext();
            var result = new List<MonthlySalesData>();
            var today = DateTime.Today;

            for (int i = 11; i >= 0; i--)
            {
                var monthDate = today.AddMonths(-i);
                var startOfMonth = new DateTime(monthDate.Year, monthDate.Month, 1);
                var startOfNextMonth = startOfMonth.AddMonths(1);

                var monthSales = await context.Sales
                    .Where(s => s.Date >= startOfMonth && s.Date < startOfNextMonth)
                    .ToListAsync();

                result.Add(new MonthlySalesData
                {
                    Year = monthDate.Year,
                    Month = monthDate.Month,
                    MonthName = GetArabicMonthName(monthDate.Month),
                    Sales = monthSales.Sum(s => s.TotalAmount),
                    Profit = monthSales.Sum(s => s.Profit),
                    Count = monthSales.Count
                });
            }

            return result;
        }

        public async Task<List<MonthlySalesData>> GetMonthlySalesForYearAsync(int year)
        {
            using var context = new ElectricalPOSContext();
            var startOfYear = new DateTime(year, 1, 1);
            var endOfYear = startOfYear.AddYears(1);
            var sales = await context.Sales
                .AsNoTracking()
                .Where(s => s.Date >= startOfYear && s.Date < endOfYear)
                .ToListAsync();

            return Enumerable.Range(1, 12).Select(month =>
            {
                var monthStart = new DateTime(year, month, 1);
                var monthEnd = monthStart.AddMonths(1);
                var monthSales = sales.Where(s => s.Date >= monthStart && s.Date < monthEnd).ToList();
                return new MonthlySalesData
                {
                    Year = year,
                    Month = month,
                    MonthName = GetArabicMonthName(month),
                    Sales = monthSales.Sum(s => s.TotalAmount),
                    Profit = monthSales.Sum(s => s.Profit),
                    Count = monthSales.Count
                };
            }).ToList();
        }

        // Get sales by category
        public async Task<List<CategorySalesData>> GetSalesByCategoryAsync(int? year = null)
        {
            using var context = new ElectricalPOSContext();

            var salesQuery = context.Sales
                .Include(s => s.SaleItems)
                .ThenInclude(si => si.Product)
                .ThenInclude(p => p.Category)
                .AsQueryable();

            if (year.HasValue)
            {
                var start = new DateTime(year.Value, 1, 1);
                var end = start.AddYears(1);
                salesQuery = salesQuery.Where(s => s.Date >= start && s.Date < end);
            }

            var salesWithItems = await salesQuery.ToListAsync();

            var categoryData = new Dictionary<string, decimal>();

            foreach (var sale in salesWithItems)
            {
                foreach (var item in sale.SaleItems)
                {
                    var categoryName = item.Product?.Category?.Name ?? "غير مصنف";
                    if (!categoryData.ContainsKey(categoryName))
                    {
                        categoryData[categoryName] = 0;
                    }
                    categoryData[categoryName] += item.TotalPrice - item.DiscountAmount;
                }
            }

            return categoryData.Select(kv => new CategorySalesData
            {
                CategoryName = kv.Key,
                Sales = kv.Value
            }).OrderByDescending(x => x.Sales).ToList();
        }

        // Get profit by category
        public async Task<List<CategorySalesData>> GetProfitByCategoryAsync(int? year = null)
        {
            using var context = new ElectricalPOSContext();

            var salesQuery = context.Sales
                .Include(s => s.SaleItems)
                .ThenInclude(si => si.Product)
                .ThenInclude(p => p.Category)
                .AsQueryable();

            if (year.HasValue)
            {
                var start = new DateTime(year.Value, 1, 1);
                var end = start.AddYears(1);
                salesQuery = salesQuery.Where(s => s.Date >= start && s.Date < end);
            }

            var salesWithItems = await salesQuery.ToListAsync();

            var categoryData = new Dictionary<string, decimal>();

            foreach (var sale in salesWithItems)
            {
                foreach (var item in sale.SaleItems)
                {
                    var categoryName = item.Product?.Category?.Name ?? "غير مصنف";
                    if (!categoryData.ContainsKey(categoryName))
                    {
                        categoryData[categoryName] = 0;
                    }
                    var profit = (item.UnitPrice - item.Product.PurchasePrice) * item.Quantity - item.DiscountAmount;
                    categoryData[categoryName] += profit;
                }
            }

            return categoryData.Select(kv => new CategorySalesData
            {
                CategoryName = kv.Key,
                Sales = kv.Value
            }).OrderByDescending(x => x.Sales).ToList();
        }

        // Get top selling products
        public async Task<List<TopProductData>> GetTopSellingProductsAsync(int count = 10, int? year = null)
        {
            using var context = new ElectricalPOSContext();

            var salesQuery = context.Sales
                .Include(s => s.SaleItems)
                .ThenInclude(si => si.Product)
                .AsQueryable();

            if (year.HasValue)
            {
                var start = new DateTime(year.Value, 1, 1);
                var end = start.AddYears(1);
                salesQuery = salesQuery.Where(s => s.Date >= start && s.Date < end);
            }

            var salesWithItems = await salesQuery.ToListAsync();

            var productData = new Dictionary<string, (string Name, int Quantity, decimal Amount)>();

            foreach (var sale in salesWithItems)
            {
                foreach (var item in sale.SaleItems)
                {
                    var productName = item.Product?.Name ?? "غير معروف";
                    if (!productData.ContainsKey(productName))
                    {
                        productData[productName] = (productName, 0, 0);
                    }
                    var existing = productData[productName];
                    productData[productName] = (
                        productName,
                        existing.Item2 + item.Quantity,
                        existing.Item3 + item.TotalPrice - item.DiscountAmount
                    );
                }
            }

            return productData
                .Select(kv => new TopProductData
                {
                    ProductName = kv.Value.Name,
                    Quantity = kv.Value.Item2,
                    Amount = kv.Value.Item3
                })
                .OrderByDescending(x => x.Quantity)
                .ThenBy(x => x.ProductName)
                .Take(count)
                .ToList();
        }

        // Get top profitable products
        public async Task<List<TopProductData>> GetTopProfitableProductsAsync(int count = 10, int? year = null)
        {
            using var context = new ElectricalPOSContext();

            var salesQuery = context.Sales
                .Include(s => s.SaleItems)
                .ThenInclude(si => si.Product)
                .AsQueryable();

            if (year.HasValue)
            {
                var start = new DateTime(year.Value, 1, 1);
                var end = start.AddYears(1);
                salesQuery = salesQuery.Where(s => s.Date >= start && s.Date < end);
            }

            var salesWithItems = await salesQuery.ToListAsync();

            var productData = new Dictionary<string, (string Name, decimal ProfitPerUnit)>();

            foreach (var sale in salesWithItems)
            {
                foreach (var item in sale.SaleItems)
                {
                    var productName = item.Product?.Name ?? "غير معروف";
                    var profitPerUnit = item.Product == null
                        ? 0
                        : item.Product.SalePrice - item.Product.PurchasePrice;

                    if (!productData.ContainsKey(productName) || productData[productName].ProfitPerUnit < profitPerUnit)
                    {
                        productData[productName] = (productName, profitPerUnit);
                    }
                }
            }

            return productData
                .Select(kv => new TopProductData
                {
                    ProductName = kv.Value.Name,
                    Quantity = 0,
                    Amount = kv.Value.Item2
                })
                .OrderByDescending(x => x.Amount)
                .ThenBy(x => x.ProductName)
                .Take(count)
                .ToList();
        }

        public async Task<List<CategoryInventoryData>> GetInventoryByCategoryAsync()
        {
            using var context = new ElectricalPOSContext();

            return await context.Categories
                .OrderBy(c => c.Name)
                .Select(c => new CategoryInventoryData
                {
                    CategoryName = c.Name,
                    Quantity = c.Products.Sum(p => (int?)p.Quantity) ?? 0
                })
                .ToListAsync();
        }

        // Get inventory status
        public async Task<InventoryStatusData> GetInventoryStatusAsync()
        {
            using var context = new ElectricalPOSContext();

            var inStock = await context.Products
                .Where(p => p.Quantity > 1)
                .CountAsync();

            var lowStock = await context.Products
                .Where(p => p.Quantity == 1)
                .CountAsync();

            var outOfStock = await context.Products
                .Where(p => p.Quantity == 0)
                .CountAsync();

            var totalProducts = await context.Products.CountAsync();
            var totalQuantity = await context.Products.SumAsync(p => p.Quantity);
            var totalValue = await context.Products.SumAsync(p => p.Quantity * p.PurchasePrice);

            return new InventoryStatusData
            {
                InStock = inStock,
                LowStock = lowStock,
                OutOfStock = outOfStock,
                TotalProducts = totalProducts,
                TotalQuantity = totalQuantity,
                TotalValue = totalValue
            };
        }

        public async Task<List<int>> GetAvailableYearsAsync()
        {
            await EnsureSnapshotTableAsync();

            using var context = new ElectricalPOSContext();
            var currentYear = DateTime.Today.Year;
            var years = await context.YearlyStatisticsSnapshots
                .Select(s => s.Year)
                .Distinct()
                .ToListAsync();

            var saleDates = await context.Sales
                .AsNoTracking()
                .Select(s => s.Date)
                .ToListAsync();
            var saleYears = saleDates.Select(d => d.Year).Distinct().ToList();

            years.AddRange(saleYears);
            years.Add(currentYear);

            return years.Distinct().OrderByDescending(y => y).ToList();
        }

        public async Task ArchiveCompletedYearsAsync()
        {
            await EnsureSnapshotTableAsync();

            using var context = new ElectricalPOSContext();
            var saleDates = await context.Sales
                .AsNoTracking()
                .Select(s => s.Date)
                .ToListAsync();
            var earliestSaleYear = saleDates.Count == 0
                ? DateTime.Today.Year
                : saleDates.Min(d => d.Year);

            var currentYear = DateTime.Today.Year;
            for (var year = earliestSaleYear; year < currentYear; year++)
            {
                var exists = await context.YearlyStatisticsSnapshots
                    .AnyAsync(s => s.Year == year);
                if (exists)
                    continue;

                var snapshotJson = await BuildYearSnapshotJsonAsync(year);
                context.YearlyStatisticsSnapshots.Add(new YearlyStatisticsSnapshot
                {
                    Year = year,
                    DataJson = snapshotJson,
                    CreatedAt = DateTime.Now,
                    UpdatedAt = DateTime.Now
                });
            }

            await context.SaveChangesAsync();
        }

        public async Task<string?> GetYearSnapshotJsonAsync(int year)
        {
            await EnsureSnapshotTableAsync();

            using var context = new ElectricalPOSContext();
            var snapshot = await context.YearlyStatisticsSnapshots
                .AsNoTracking()
                .FirstOrDefaultAsync(s => s.Year == year);

            return snapshot?.DataJson;
        }

        private async Task EnsureSnapshotTableAsync()
        {
            using var context = new ElectricalPOSContext();
            await context.Database.ExecuteSqlRawAsync(@"
IF OBJECT_ID(N'[dbo].[YearlyStatisticsSnapshots]', N'U') IS NULL
BEGIN
    CREATE TABLE [dbo].[YearlyStatisticsSnapshots]
    (
        [Id] int NOT NULL IDENTITY(1,1),
        [Year] int NOT NULL,
        [DataJson] nvarchar(max) NOT NULL,
        [CreatedAt] datetime2 NOT NULL,
        [UpdatedAt] datetime2 NOT NULL,
        CONSTRAINT [PK_YearlyStatisticsSnapshots] PRIMARY KEY ([Id]),
        CONSTRAINT [UX_YearlyStatisticsSnapshots_Year] UNIQUE ([Year])
    );
END");
        }

        private async Task<string> BuildYearSnapshotJsonAsync(int year)
        {
            using var context = new ElectricalPOSContext();
            var start = new DateTime(year, 1, 1);
            var end = start.AddYears(1);

            var sales = await context.Sales
                .AsNoTracking()
                .Include(s => s.SaleItems)
                .ThenInclude(si => si.Product)
                .ThenInclude(p => p.Category)
                .Where(s => s.Date >= start && s.Date < end)
                .ToListAsync();

            var monthly = Enumerable.Range(1, 12).Select(month =>
            {
                var monthStart = new DateTime(year, month, 1);
                var monthSales = sales.Where(s => s.Date >= monthStart && s.Date < monthStart.AddMonths(1)).ToList();
                return new
                {
                    year,
                    month,
                    monthName = GetArabicMonthName(month),
                    sales = monthSales.Sum(s => s.TotalAmount),
                    profit = monthSales.Sum(s => s.Profit),
                    count = monthSales.Count
                };
            }).ToList();

            var categorySales = sales
                .SelectMany(s => s.SaleItems)
                .GroupBy(si => si.Product?.Category?.Name ?? "غير مصنف")
                .Select(g => new { name = g.Key, value = g.Sum(si => si.TotalPrice - si.DiscountAmount) })
                .OrderByDescending(x => x.value)
                .ToList();

            var profitByCategory = sales
                .SelectMany(s => s.SaleItems)
                .Where(si => si.Product != null)
                .GroupBy(si => si.Product.Category?.Name ?? "غير مصنف")
                .Select(g => new
                {
                    name = g.Key,
                    value = g.Sum(si => (si.UnitPrice - si.Product.PurchasePrice) * si.Quantity - si.DiscountAmount)
                })
                .OrderByDescending(x => x.value)
                .ToList();

            var topSelling = sales
                .SelectMany(s => s.SaleItems)
                .Where(si => si.Product != null)
                .GroupBy(si => si.Product.Name)
                .Select(g => new { name = g.Key, quantity = g.Sum(si => si.Quantity), amount = g.Sum(si => si.TotalPrice - si.DiscountAmount) })
                .OrderByDescending(x => x.quantity)
                .ThenBy(x => x.name)
                .Take(10)
                .ToList();

            var topProfitable = sales
                .SelectMany(s => s.SaleItems)
                .Where(si => si.Product != null)
                .GroupBy(si => si.Product.Name)
                .Select(g => new
                {
                    name = g.Key,
                    quantity = 0,
                    amount = g.Max(si => si.Product.SalePrice - si.Product.PurchasePrice)
                })
                .OrderByDescending(x => x.amount)
                .ThenBy(x => x.name)
                .Take(10)
                .ToList();

            var summary = new
            {
                TodaySales = 0m,
                TodayProfit = 0m,
                TodaySalesCount = 0,
                WeekSales = 0m,
                WeekProfit = 0m,
                MonthSales = sales.Sum(s => s.TotalAmount),
                MonthProfit = sales.Sum(s => s.Profit),
                TotalProducts = await context.Products.CountAsync(),
                TotalCustomers = await context.Customers.CountAsync(),
                LowStockCount = await context.Products.CountAsync(p => p.Quantity <= 1),
                OutOfStockCount = await context.Products.CountAsync(p => p.Quantity == 0),
                MonthExpenses = 0m
            };

            return JsonConvert.SerializeObject(new
            {
                summary,
                last7DaysSales = Array.Empty<object>(),
                last12MonthsSales = monthly,
                categorySales,
                profitByCategory,
                topSellingProducts = topSelling,
                topProfitableProducts = topProfitable,
                inventoryStatus = Array.Empty<object>()
            });
        }

        // Helper methods
        private string GetArabicDayName(DayOfWeek day)
        {
            return day switch
            {
                DayOfWeek.Sunday => "الأحد",
                DayOfWeek.Monday => "الإثنين",
                DayOfWeek.Tuesday => "الثلاثاء",
                DayOfWeek.Wednesday => "الأربعاء",
                DayOfWeek.Thursday => "الخميس",
                DayOfWeek.Friday => "الجمعة",
                DayOfWeek.Saturday => "السبت",
                _ => ""
            };
        }

        private string GetArabicMonthName(int month)
        {
            return month switch
            {
                1 => "يناير",
                2 => "فبراير",
                3 => "مارس",
                4 => "أبريل",
                5 => "مايو",
                6 => "يونيو",
                7 => "يوليو",
                8 => "أغسطس",
                9 => "سبتمبر",
                10 => "أكتوبر",
                11 => "نوفمبر",
                12 => "ديسمبر",
                _ => ""
            };
        }

        // Helper method to get monthly expenses from cash transactions
        private async Task<decimal> GetMonthlyExpensesFromCashTransactionsAsync(DateTime startOfMonth)
        {
            using var context = new ElectricalPOSContext();
            var startOfNextMonth = startOfMonth.AddMonths(1);
            // Use half-open interval [startOfMonth, startOfNextMonth) to include all times on the last day
            return await context.CashTransactions
                .Where(ct => ct.Type == "مصروف" && ct.Date >= startOfMonth && ct.Date < startOfNextMonth)
                .SumAsync(ct => ct.Amount);
        }
    }

    // Dashboard Summary DTO
    public class DashboardSummary
    {
        public decimal TodaySales { get; set; }
        public decimal TodayProfit { get; set; }
        public int TodaySalesCount { get; set; }
        public decimal WeekSales { get; set; }
        public decimal WeekProfit { get; set; }
        public decimal MonthSales { get; set; }
        public decimal MonthProfit { get; set; }
        public int TotalProducts { get; set; }
        public int TotalCustomers { get; set; }
        public int TotalSuppliers { get; set; }
        public int LowStockCount { get; set; }
        public int OutOfStockCount { get; set; }
        public decimal MonthExpenses { get; set; }
        public decimal TotalSupplierDebt { get; set; }
    }

    // Daily Sales Data DTO
    public class DailySalesData
    {
        public DateTime Date { get; set; }
        public string DateString { get; set; } = "";
        public string DayName { get; set; } = "";
        public decimal Sales { get; set; }
        public decimal Profit { get; set; }
        public int Count { get; set; }
    }

    // Monthly Sales Data DTO
    public class MonthlySalesData
    {
        public int Year { get; set; }
        public int Month { get; set; }
        public string MonthName { get; set; } = "";
        public decimal Sales { get; set; }
        public decimal Profit { get; set; }
        public int Count { get; set; }
    }

    // Category Sales Data DTO
    public class CategorySalesData
    {
        public string CategoryName { get; set; } = "";
        public decimal Sales { get; set; }
    }

    // Top Product Data DTO
    public class TopProductData
    {
        public string ProductName { get; set; } = "";
        public int Quantity { get; set; }
        public decimal Amount { get; set; }
    }

    public class CategoryInventoryData
    {
        public string CategoryName { get; set; } = "";
        public int Quantity { get; set; }
    }

    // Inventory Status Data DTO
    public class InventoryStatusData
    {
        public int InStock { get; set; }
        public int LowStock { get; set; }
        public int OutOfStock { get; set; }
        public int TotalProducts { get; set; }
        public int TotalQuantity { get; set; }
        public decimal TotalValue { get; set; }
    }
}

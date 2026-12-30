using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize(Roles = "Admin")]
public sealed class DashboardController(PosDbContext db) : ControllerBase
{
    private static readonly string[] ArabicMonths =
    [
        "كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران",
        "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول"
    ];

    [HttpGet]
    public async Task<ActionResult<DashboardDto>> GetDashboard([FromQuery] int? year = null)
    {
        var targetYear = year ?? DateTime.Now.Year;
        var today = DateTime.Today;
        var weekStart = today.AddDays(-6);
        var monthStart = new DateTime(today.Year, today.Month, 1);

        var sales = await db.Sales.AsNoTracking()
            .Include(s => s.SaleItems)
            .ThenInclude(si => si.Product)
            .ThenInclude(p => p.Category)
            .ToListAsync();

        var products = await db.Products.AsNoTracking()
            .Include(p => p.Category)
            .ToListAsync();

        var customersCount = await db.Customers.CountAsync();
        var monthExpenses = await db.CashTransactions.AsNoTracking()
            .Where(t => (t.Type == CashTransactionTypes.ExpenseEn || t.Type == CashTransactionTypes.ExpenseAr) && t.Date >= monthStart)
            .SumAsync(t => (decimal?)t.Amount) ?? 0m;

        var activeRate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync();

        var todaySalesList = sales.Where(s => s.Date.Date == today).ToList();
        var weekSalesList = sales.Where(s => s.Date.Date >= weekStart && s.Date.Date <= today).ToList();
        var monthSalesList = sales.Where(s => s.Date >= monthStart).ToList();

        var summary = new DashboardSummaryDto(
            TodaySales: todaySalesList.Sum(s => s.TotalAmount),
            TodayProfit: todaySalesList.Sum(s => s.Profit),
            TodaySalesCount: todaySalesList.Count,
            WeekSales: weekSalesList.Sum(s => s.TotalAmount),
            WeekProfit: weekSalesList.Sum(s => s.Profit),
            MonthSales: monthSalesList.Sum(s => s.TotalAmount),
            MonthProfit: monthSalesList.Sum(s => s.Profit),
            MonthExpenses: monthExpenses,
            TotalProducts: products.Count,
            TotalCustomers: customersCount,
            LowStockCount: products.Count(p => p.Quantity > 0 && p.Quantity <= 5),
            OutOfStockCount: products.Count(p => p.Quantity <= 0),
            ActiveExchangeRate: activeRate);

        var availableYears = sales.Select(s => s.Date.Year)
            .Append(DateTime.Now.Year)
            .Distinct()
            .OrderByDescending(y => y)
            .ToList();

        var last7Days = Enumerable.Range(0, 7)
            .Select(offset => today.AddDays(-6 + offset))
            .Select(day =>
            {
                var daySales = sales.Where(s => s.Date.Date == day).ToList();
                return new DayPointDto(day.ToString("dd/MM"), daySales.Sum(s => s.TotalAmount), daySales.Sum(s => s.Profit));
            })
            .ToList();

        var yearSales = sales.Where(s => s.Date.Year == targetYear).ToList();
        var monthly = Enumerable.Range(1, 12)
            .Select(m =>
            {
                var ms = yearSales.Where(s => s.Date.Month == m).ToList();
                return new MonthPointDto(ArabicMonths[m - 1], ms.Sum(s => s.TotalAmount), ms.Sum(s => s.Profit));
            })
            .ToList();

        var yearItems = yearSales.SelectMany(s => s.SaleItems).ToList();

        var categorySales = yearItems
            .GroupBy(i => i.Product.Category?.Name ?? "غير مصنّف")
            .Select(g => new NameValueDto(g.Key, g.Sum(x => x.TotalPrice - x.DiscountAmount)))
            .OrderByDescending(x => x.Value)
            .ToList();

        var profitByCategory = yearItems
            .GroupBy(i => i.Product.Category?.Name ?? "غير مصنّف")
            .Select(g => new NameValueDto(g.Key, g.Sum(x => (x.UnitPrice - x.Product.PurchasePrice) * x.Quantity - x.DiscountAmount)))
            .OrderByDescending(x => x.Value)
            .ToList();

        var topSelling = yearItems
            .GroupBy(i => i.Product.Name)
            .Select(g => new ProductQtyDto(g.Key, g.Sum(x => x.Quantity)))
            .OrderByDescending(x => x.Quantity)
            .Take(6)
            .ToList();

        var topProfitable = products
            .Select(p => new NameValueDto(p.Name, p.SalePrice - p.PurchasePrice))
            .OrderByDescending(x => x.Value)
            .Take(6)
            .ToList();

        var inventoryByCategory = products
            .GroupBy(p => p.Category?.Name ?? "غير مصنّف")
            .Select(g => new NameValueDto(g.Key, g.Sum(p => p.Quantity)))
            .OrderByDescending(x => x.Value)
            .ToList();

        return Ok(new DashboardDto(
            targetYear,
            availableYears,
            summary,
            last7Days,
            monthly,
            categorySales,
            profitByCategory,
            topSelling,
            topProfitable,
            inventoryByCategory));
    }
}

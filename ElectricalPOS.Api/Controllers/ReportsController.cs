using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize(Roles = "Admin")]
public sealed class ReportsController(PosDbContext db) : ControllerBase
{
    [HttpGet("summary")]
    public async Task<ActionResult<ReportSummaryDto>> GetSummary(
        [FromQuery] DateTime? from = null,
        [FromQuery] DateTime? to = null)
    {
        var start = (from ?? new DateTime(DateTime.Now.Year, DateTime.Now.Month, 1)).Date;
        var endInclusive = (to ?? DateTime.Now).Date.AddDays(1).AddTicks(-1);

        var sales = await db.Sales.AsNoTracking()
            .Include(s => s.SaleItems).ThenInclude(i => i.Product).ThenInclude(p => p.Category)
            .Where(s => s.Date >= start && s.Date <= endInclusive)
            .ToListAsync();

        var purchases = await db.Purchases.AsNoTracking()
            .Where(p => p.Date >= start && p.Date <= endInclusive)
            .ToListAsync();

        var cash = await db.CashTransactions.AsNoTracking()
            .Where(c => c.Date >= start && c.Date <= endInclusive)
            .ToListAsync();

        var totalSales = sales.Sum(s => s.TotalAmount);
        var totalDiscount = sales.Sum(s => s.Discount);
        var totalProfit = sales.Sum(s => s.Profit);
        var totalPurchases = purchases.Sum(p => p.TotalAmount);
        var totalExpenses = cash.Where(c => c.Type.Equals("Expense", StringComparison.OrdinalIgnoreCase)).Sum(c => c.Amount);
        var totalIncome = cash.Where(c => c.Type.Equals("Income", StringComparison.OrdinalIgnoreCase)).Sum(c => c.Amount);
        var netCash = totalIncome - totalExpenses;
        var margin = totalSales > 0 ? decimal.Round((totalProfit / totalSales) * 100m, 1) : 0m;

        var totalCustomerDebt = await db.Customers.AsNoTracking().SumAsync(c => c.TotalDebt);
        var totalSupplierDebt = await db.Suppliers.AsNoTracking().SumAsync(s => s.TotalDebt);

        var topProducts = sales.SelectMany(s => s.SaleItems)
            .GroupBy(i => i.Product.Name)
            .Select(g => new ProductQtyDto(g.Key, g.Sum(x => x.Quantity)))
            .OrderByDescending(x => x.Quantity)
            .Take(8)
            .ToList();

        var categorySales = sales.SelectMany(s => s.SaleItems)
            .GroupBy(i => i.Product.Category.Name)
            .Select(g => new NameValueDto(g.Key, g.Sum(x => x.TotalPrice)))
            .OrderByDescending(x => x.Value)
            .ToList();

        return Ok(new ReportSummaryDto(
            start,
            endInclusive.Date,
            sales.Count,
            purchases.Count,
            totalSales,
            totalDiscount,
            totalProfit,
            totalPurchases,
            totalExpenses,
            totalIncome,
            netCash,
            margin,
            totalCustomerDebt,
            totalSupplierDebt,
            topProducts,
            categorySales));
    }
}

using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api")]
[Authorize(Roles = "Admin")]
public sealed class OperationsController(PosDbContext db) : ControllerBase
{
    [HttpGet("customers")]
    public async Task<ActionResult<List<PartnerDto>>> GetCustomers()
    {
        var items = await db.Customers.AsNoTracking()
            .OrderByDescending(c => c.TotalDebt)
            .ThenBy(c => c.Name)
            .Select(c => new PartnerDto(c.Id, c.Name, c.ContactInfo, c.TotalDebt))
            .ToListAsync();
        return Ok(items);
    }

    [HttpGet("suppliers")]
    public async Task<ActionResult<List<PartnerDto>>> GetSuppliers()
    {
        var items = await db.Suppliers.AsNoTracking()
            .OrderByDescending(s => s.TotalDebt)
            .ThenBy(s => s.Name)
            .Select(s => new PartnerDto(s.Id, s.Name, s.ContactInfo, s.TotalDebt))
            .ToListAsync();
        return Ok(items);
    }

    [HttpGet("cash")]
    public async Task<ActionResult<List<CashTransactionDto>>> GetCashTransactions([FromQuery] int take = 60)
    {
        var count = Math.Clamp(take, 1, 200);
        var items = await db.CashTransactions.AsNoTracking()
            .OrderByDescending(t => t.Date)
            .Take(count)
            .Select(t => new CashTransactionDto(t.Id, t.Date, t.Type, t.Amount, t.Currency, t.OriginalAmount, t.Description))
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost("cash")]
    public async Task<ActionResult<CashTransactionDto>> AddCashTransaction([FromBody] CreateCashTransactionRequest request)
    {
        if (request.Amount <= 0)
            return BadRequest(new { message = "المبلغ يجب أن يكون أكبر من صفر" });

        var type = request.Type.Equals("Expense", StringComparison.OrdinalIgnoreCase) ? "Expense" : "Income";
        var isSyp = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase);
        var activeRate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync();

        var amountUsd = isSyp && activeRate > 0
            ? decimal.Round(request.Amount / activeRate, 2, MidpointRounding.AwayFromZero)
            : request.Amount;

        var entity = new CashTransactionEntity
        {
            Date = DateTime.Now,
            Type = type,
            Amount = amountUsd,
            Currency = isSyp ? "SYP" : "USD",
            OriginalAmount = request.Amount,
            ExchangeRateAtTransaction = activeRate > 0 ? activeRate : null,
            Description = request.Description?.Trim() ?? string.Empty
        };

        db.CashTransactions.Add(entity);
        await db.SaveChangesAsync();

        return Ok(new CashTransactionDto(entity.Id, entity.Date, entity.Type, entity.Amount, entity.Currency, entity.OriginalAmount, entity.Description));
    }
}

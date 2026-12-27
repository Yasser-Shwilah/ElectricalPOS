using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/exchange-rates")]
[Authorize]
public sealed class ExchangeRatesController(PosDbContext db) : ControllerBase
{
    [HttpGet("active")]
    public async Task<ActionResult<ExchangeRateDto?>> GetActive()
    {
        var active = await db.ExchangeRates.AsNoTracking()
            .Include(r => r.CreatedBy)
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .ThenByDescending(r => r.Id)
            .Select(r => new ExchangeRateDto(r.Id, r.USDToSYP, r.EffectiveAt, r.IsActive, r.CreatedBy != null ? r.CreatedBy.Username : null))
            .FirstOrDefaultAsync();

        return Ok(active);
    }

    [HttpGet]
    public async Task<ActionResult<List<ExchangeRateDto>>> GetHistory()
    {
        var list = await db.ExchangeRates.AsNoTracking()
            .Include(r => r.CreatedBy)
            .OrderByDescending(r => r.EffectiveAt)
            .ThenByDescending(r => r.Id)
            .Take(30)
            .Select(r => new ExchangeRateDto(r.Id, r.USDToSYP, r.EffectiveAt, r.IsActive, r.CreatedBy != null ? r.CreatedBy.Username : null))
            .ToListAsync();

        return Ok(list);
    }

    [HttpPost]
    [Authorize(Roles = "Admin")]
    public async Task<ActionResult<ExchangeRateDto>> SetActive([FromBody] SetExchangeRateRequest request)
    {
        if (request.Rate <= 0)
            return BadRequest(new { message = "سعر الصرف يجب أن يكون أكبر من صفر" });

        var userId = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var uid) ? uid : 0;
        await using var tx = await db.Database.BeginTransactionAsync();

        var existing = await db.ExchangeRates.Where(r => r.IsActive).ToListAsync();
        foreach (var r in existing) r.IsActive = false;

        var rate = new ExchangeRateEntity
        {
            USDToSYP = decimal.Round(request.Rate, 6, MidpointRounding.AwayFromZero),
            EffectiveAt = DateTime.Now,
            CreatedAt = DateTime.Now,
            CreatedByUserId = userId,
            IsActive = true
        };

        db.ExchangeRates.Add(rate);
        await db.SaveChangesAsync();
        await tx.CommitAsync();

        return Ok(new ExchangeRateDto(rate.Id, rate.USDToSYP, rate.EffectiveAt, true, User.FindFirstValue(ClaimTypes.Name)));
    }
}

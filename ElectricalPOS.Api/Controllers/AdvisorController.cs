using ElectricalPOS.Api.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.RateLimiting;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize(Roles = "Admin")]
public sealed class AdvisorController(SmartAdvisorService advisor) : ControllerBase
{
    /// <summary>Returns current Smart Advisor configuration status without exposing any API secrets.</summary>
    [HttpGet("status")]
    public ActionResult<AdvisorStatusDto> GetStatus() => Ok(advisor.GetStatus());

    /// <summary>Builds a deterministic, strictly read-only executive brief from live SQL Server data.</summary>
    [HttpGet("brief")]
    public async Task<ActionResult<AdvisorBriefDto>> GetBrief(CancellationToken ct)
    {
        var brief = await advisor.BuildBriefAsync(ct);
        return Ok(brief);
    }

    /// <summary>Answers a merchant question using verified SQL facts and optional anonymized LLM phrasing.</summary>
    [HttpPost("ask")]
    [EnableRateLimiting("advisor")]
    public async Task<ActionResult<AdvisorAskResponse>> Ask([FromBody] AdvisorAskRequest request, CancellationToken ct)
    {
        var response = await advisor.AskAsync(request, ct);
        return Ok(response);
    }
}

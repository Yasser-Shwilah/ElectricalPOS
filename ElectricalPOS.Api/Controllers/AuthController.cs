using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using ElectricalPOS.Api.Security;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.EntityFrameworkCore;
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public sealed class AuthController(
    PosDbContext db,
    JwtTokenService jwt,
    TokenRevocationService revocation) : ControllerBase
{
    [HttpPost("login")]
    [AllowAnonymous]
    [EnableRateLimiting("login")]
    public async Task<ActionResult<LoginResponse>> Login([FromBody] LoginRequest request)
    {
        if (string.IsNullOrWhiteSpace(request.Username) || string.IsNullOrWhiteSpace(request.Password))
            return BadRequest(new { message = "الرجاء إدخال اسم المستخدم وكلمة المرور" });

        var username = request.Username.Trim();
        var user = await db.Users.FirstOrDefaultAsync(u => u.Username == username);

        if (user == null || !PasswordHasher.VerifyPassword(request.Password, user.Password))
            return Unauthorized(new { message = "اسم المستخدم أو كلمة المرور غير صحيحة" });

        // Transparently migrate legacy unsalted SHA-256 hashes to PBKDF2-SHA512 on login.
        if (PasswordHasher.NeedsRehash(user.Password))
        {
            user.Password = PasswordHasher.HashPassword(request.Password);
            await db.SaveChangesAsync();
        }

        var (token, expiresAt, _) = jwt.CreateToken(user);
        var dto = new UserDto(
            user.Id,
            user.Username,
            string.IsNullOrWhiteSpace(user.FullName) ? user.Username : user.FullName,
            user.Role);

        return Ok(new LoginResponse(token, expiresAt, dto));
    }

    [HttpPost("refresh")]
    [Authorize]
    public async Task<ActionResult<LoginResponse>> Refresh()
    {
        var id = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var parsed) ? parsed : 0;
        if (id <= 0)
            return Unauthorized(new { message = "تعذر تحديد المستخدم الحالي" });

        var user = await db.Users.AsNoTracking().FirstOrDefaultAsync(u => u.Id == id);
        if (user == null)
            return Unauthorized(new { message = "الحساب غير موجود" });

        RevokeCurrentToken();

        var (token, expiresAt, _) = jwt.CreateToken(user);
        var dto = new UserDto(
            user.Id,
            user.Username,
            string.IsNullOrWhiteSpace(user.FullName) ? user.Username : user.FullName,
            user.Role);

        return Ok(new LoginResponse(token, expiresAt, dto));
    }

    [HttpPost("logout")]
    [Authorize]
    public IActionResult Logout()
    {
        RevokeCurrentToken();
        return Ok(new { message = "تم تسجيل الخروج وإلغاء رمز الجلسة بنجاح" });
    }

    [HttpGet("me")]
    [Authorize]
    public ActionResult<UserDto> Me()
    {
        var id = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var parsed) ? parsed : 0;
        var username = User.FindFirstValue(ClaimTypes.Name) ?? string.Empty;
        var fullName = User.FindFirstValue("fullName") ?? username;
        var role = User.FindFirstValue(ClaimTypes.Role) ?? "Accountant";
        return Ok(new UserDto(id, username, fullName, role));
    }

    private void RevokeCurrentToken()
    {
        var jti = User.FindFirstValue(JwtRegisteredClaimNames.Jti);
        var expClaim = User.FindFirstValue(JwtRegisteredClaimNames.Exp);
        var expiresAt = long.TryParse(expClaim, out var epochSeconds)
            ? DateTimeOffset.FromUnixTimeSeconds(epochSeconds).UtcDateTime
            : DateTime.UtcNow.AddHours(24);
        revocation.Revoke(jti, expiresAt);
    }
}

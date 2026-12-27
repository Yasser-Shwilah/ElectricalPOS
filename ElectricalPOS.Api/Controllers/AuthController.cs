using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using ElectricalPOS.Api.Security;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public sealed class AuthController(PosDbContext db, JwtTokenService jwt) : ControllerBase
{
    [HttpPost("login")]
    [AllowAnonymous]
    public async Task<ActionResult<LoginResponse>> Login([FromBody] LoginRequest request)
    {
        if (string.IsNullOrWhiteSpace(request.Username) || string.IsNullOrWhiteSpace(request.Password))
            return BadRequest(new { message = "الرجاء إدخال اسم المستخدم وكلمة المرور" });

        var user = await db.Users.AsNoTracking()
            .FirstOrDefaultAsync(u => u.Username == request.Username.Trim());

        if (user == null || !PasswordHasher.VerifyPassword(request.Password, user.Password))
            return Unauthorized(new { message = "اسم المستخدم أو كلمة المرور غير صحيحة" });

        var (token, expiresAt) = jwt.CreateToken(user);
        var dto = new UserDto(
            user.Id,
            user.Username,
            string.IsNullOrWhiteSpace(user.FullName) ? user.Username : user.FullName,
            user.Role);

        return Ok(new LoginResponse(token, expiresAt, dto));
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
}

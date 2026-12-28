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
[Authorize(Roles = "Admin")]
public sealed class UsersController(PosDbContext db) : ControllerBase
{
    [HttpGet]
    public async Task<ActionResult<List<UserDto>>> GetUsers()
    {
        var items = await db.Users.AsNoTracking()
            .OrderBy(u => u.Role).ThenBy(u => u.Username)
            .Select(u => new UserDto(u.Id, u.Username, string.IsNullOrWhiteSpace(u.FullName) ? u.Username : u.FullName, u.Role))
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost]
    public async Task<ActionResult<UserDto>> CreateUser([FromBody] CreateUserRequest request)
    {
        var username = request.Username?.Trim() ?? string.Empty;
        if (username.Length < 3)
            return BadRequest(new { message = "اسم المستخدم يجب أن يكون 3 أحرف على الأقل" });
        if (string.IsNullOrWhiteSpace(request.Password) || request.Password.Length < 4)
            return BadRequest(new { message = "كلمة المرور يجب أن تكون 4 أحرف على الأقل" });

        if (await db.Users.AnyAsync(u => u.Username == username))
            return Conflict(new { message = "اسم المستخدم مستخدم مسبقاً" });

        var role = NormalizeRole(request.Role);
        var entity = new UserEntity
        {
            Username = username,
            Password = PasswordHasher.HashPassword(request.Password),
            FullName = string.IsNullOrWhiteSpace(request.FullName) ? username : request.FullName.Trim(),
            Role = role
        };

        db.Users.Add(entity);
        await db.SaveChangesAsync();
        return Ok(new UserDto(entity.Id, entity.Username, entity.FullName ?? entity.Username, entity.Role));
    }

    [HttpPut("{id:int}")]
    public async Task<ActionResult<UserDto>> UpdateUser(int id, [FromBody] UpdateUserRequest request)
    {
        var entity = await db.Users.FirstOrDefaultAsync(u => u.Id == id);
        if (entity == null)
            return NotFound(new { message = "المستخدم غير موجود" });

        var nextRole = NormalizeRole(request.Role);
        if (entity.Role.Equals("Admin", StringComparison.OrdinalIgnoreCase) && !nextRole.Equals("Admin", StringComparison.OrdinalIgnoreCase))
        {
            var adminCount = await db.Users.CountAsync(u => u.Role == "Admin");
            if (adminCount <= 1)
                return BadRequest(new { message = "لا يمكن تغيير صلاحية آخر مدير في النظام" });
        }

        entity.FullName = string.IsNullOrWhiteSpace(request.FullName) ? entity.Username : request.FullName.Trim();
        entity.Role = nextRole;
        await db.SaveChangesAsync();
        return Ok(new UserDto(entity.Id, entity.Username, entity.FullName, entity.Role));
    }

    [HttpPost("{id:int}/reset-password")]
    public async Task<IActionResult> ResetPassword(int id, [FromBody] ResetPasswordRequest request)
    {
        if (string.IsNullOrWhiteSpace(request.NewPassword) || request.NewPassword.Length < 4)
            return BadRequest(new { message = "كلمة المرور يجب أن تكون 4 أحرف على الأقل" });

        var entity = await db.Users.FirstOrDefaultAsync(u => u.Id == id);
        if (entity == null)
            return NotFound(new { message = "المستخدم غير موجود" });

        entity.Password = PasswordHasher.HashPassword(request.NewPassword);
        await db.SaveChangesAsync();
        return Ok(new { message = "تم تحديث كلمة المرور بنجاح" });
    }

    [HttpDelete("{id:int}")]
    public async Task<IActionResult> DeleteUser(int id)
    {
        var currentUserId = int.TryParse(User.FindFirstValue(ClaimTypes.NameIdentifier), out var uid) ? uid : 0;
        if (id == currentUserId)
            return BadRequest(new { message = "لا يمكنك حذف حسابك الحالي أثناء تسجيل الدخول" });

        var entity = await db.Users.FirstOrDefaultAsync(u => u.Id == id);
        if (entity == null)
            return NotFound(new { message = "المستخدم غير موجود" });

        if (entity.Role.Equals("Admin", StringComparison.OrdinalIgnoreCase))
        {
            var adminCount = await db.Users.CountAsync(u => u.Role == "Admin");
            if (adminCount <= 1)
                return BadRequest(new { message = "لا يمكن حذف آخر مدير في النظام" });
        }

        var hasSales = await db.Sales.AnyAsync(s => s.AccountantId == id);
        if (hasSales)
            return BadRequest(new { message = "لا يمكن حذف المستخدم لأنه مرتبط بفواتير مبيعات" });

        db.Users.Remove(entity);
        await db.SaveChangesAsync();
        return NoContent();
    }

    private static string NormalizeRole(string? role) =>
        role?.Equals("Admin", StringComparison.OrdinalIgnoreCase) == true ? "Admin" : "Accountant";
}

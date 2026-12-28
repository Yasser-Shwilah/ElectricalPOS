using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using System.Security.Claims;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
[Authorize(Roles = "Admin")]
public sealed class BackupsController(PosDbContext db, IConfiguration config) : ControllerBase
{
    [HttpGet]
    public async Task<ActionResult<List<BackupDto>>> GetBackups()
    {
        var items = await db.Backups.AsNoTracking()
            .OrderByDescending(b => b.CreatedAt)
            .Take(50)
            .Select(b => new BackupDto(
                b.Id, b.FileName, b.FilePath, b.FileSize,
                b.BackupType, b.Status, b.Description,
                b.CreatedAt, b.CreatedBy, b.ErrorMessage))
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost]
    public async Task<ActionResult<BackupDto>> CreateBackup([FromBody] CreateBackupRequest? request)
    {
        var folder = config["Backup:Folder"] ?? @"C:\SQLBackups";
        var dbName = db.Database.GetDbConnection().Database;
        if (string.IsNullOrWhiteSpace(dbName)) dbName = "ElectricalPOSDB";

        var fileName = $"{dbName}_{DateTime.Now:yyyyMMdd_HHmmss}.bak";
        var filePath = Path.Combine(folder, fileName);
        var createdBy = User.FindFirstValue("fullName") ?? User.FindFirstValue(ClaimTypes.Name) ?? "Admin";

        var record = new BackupEntity
        {
            FileName = fileName,
            FilePath = filePath,
            BackupType = "Manual",
            Status = "Completed",
            Description = string.IsNullOrWhiteSpace(request?.Description) ? "نسخة احتياطية يدوية من تطبيق الأندرويد" : request.Description.Trim(),
            CreatedAt = DateTime.Now,
            CreatedBy = createdBy,
            CompressionType = "None"
        };

        try
        {
            Directory.CreateDirectory(folder);
            if (!System.Text.RegularExpressions.Regex.IsMatch(dbName, @"^[A-Za-z0-9_\-\.]+$"))
                throw new InvalidOperationException("اسم قاعدة البيانات غير صالح للنسخ الاحتياطي");
            var safePath = filePath.Replace("'", "''");
            var safeDb = dbName.Replace("]", "]]");
#pragma warning disable EF1002
            await db.Database.ExecuteSqlRawAsync($"BACKUP DATABASE [{safeDb}] TO DISK = N'{safePath}' WITH INIT, FORMAT");
#pragma warning restore EF1002
            if (System.IO.File.Exists(filePath))
                record.FileSize = new FileInfo(filePath).Length;
        }
        catch (Exception ex)
        {
            record.Status = "Failed";
            record.ErrorMessage = ex.Message.Length > 480 ? ex.Message[..480] : ex.Message;
        }

        db.Backups.Add(record);
        await db.SaveChangesAsync();

        var dto = new BackupDto(
            record.Id, record.FileName, record.FilePath, record.FileSize,
            record.BackupType, record.Status, record.Description,
            record.CreatedAt, record.CreatedBy, record.ErrorMessage);

        return record.Status == "Completed" ? Ok(dto) : StatusCode(500, new { message = record.ErrorMessage ?? "فشل إنشاء النسخة الاحتياطية", backup = dto });
    }

    [HttpDelete("{id:int}")]
    public async Task<IActionResult> DeleteBackup(int id)
    {
        var entity = await db.Backups.FirstOrDefaultAsync(b => b.Id == id);
        if (entity == null)
            return NotFound(new { message = "سجل النسخة غير موجود" });

        try
        {
            if (System.IO.File.Exists(entity.FilePath))
                System.IO.File.Delete(entity.FilePath);
        }
        catch
        {
            // Keep deleting metadata row even if the disk file was already moved
        }

        db.Backups.Remove(entity);
        await db.SaveChangesAsync();
        return NoContent();
    }
}

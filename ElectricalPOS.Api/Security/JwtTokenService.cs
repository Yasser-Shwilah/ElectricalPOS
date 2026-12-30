using ElectricalPOS.Api.Data;
using Microsoft.IdentityModel.Tokens;
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Security.Cryptography;
using System.Text;

namespace ElectricalPOS.Api.Security;

public sealed class JwtTokenService
{
    private readonly IConfiguration _config;
    private readonly string _signingKey;

    public JwtTokenService(IConfiguration config, IWebHostEnvironment env, ILogger<JwtTokenService> logger)
    {
        _config = config;
        _signingKey = ResolveSigningKey(config, env, logger);
    }

    public SymmetricSecurityKey GetSigningKey() =>
        new(Encoding.UTF8.GetBytes(_signingKey));

    public (string Token, DateTime ExpiresAt, string Jti) CreateToken(UserEntity user)
    {
        var issuer = _config["Jwt:Issuer"] ?? "ElectricalPOS.Api";
        var audience = _config["Jwt:Audience"] ?? "ElectricalPOS.Mobile";
        var expiresHours = int.TryParse(_config["Jwt:ExpiresHours"], out var h) && h > 0 ? Math.Min(h, 24) : 24;

        var jti = Guid.NewGuid().ToString("N");
        var expiresAt = DateTime.UtcNow.AddHours(expiresHours);
        var claims = new List<Claim>
        {
            new(JwtRegisteredClaimNames.Sub, user.Id.ToString()),
            new(JwtRegisteredClaimNames.Jti, jti),
            new(ClaimTypes.NameIdentifier, user.Id.ToString()),
            new(ClaimTypes.Name, user.Username),
            new(ClaimTypes.Role, user.Role),
            new("fullName", string.IsNullOrWhiteSpace(user.FullName) ? user.Username : user.FullName)
        };

        var credentials = new SigningCredentials(GetSigningKey(), SecurityAlgorithms.HmacSha256);

        var token = new JwtSecurityToken(
            issuer: issuer,
            audience: audience,
            claims: claims,
            expires: expiresAt,
            signingCredentials: credentials);

        return (new JwtSecurityTokenHandler().WriteToken(token), expiresAt, jti);
    }

    public static string ResolveSigningKey(IConfiguration config, IWebHostEnvironment env, ILogger? logger = null)
    {
        var configured = config["JWT_SECRET"];
        if (string.IsNullOrWhiteSpace(configured))
            configured = config["Jwt:Key"];

        if (!string.IsNullOrWhiteSpace(configured) &&
            !configured.Contains("ChangeThisSecretKey", StringComparison.OrdinalIgnoreCase) &&
            Encoding.UTF8.GetByteCount(configured) >= 32)
        {
            return configured;
        }

        if (env.IsProduction())
        {
            throw new InvalidOperationException(
                "JWT signing key is missing or too weak. Set environment variable JWT_SECRET (minimum 32 bytes) before running in Production.");
        }

        // Safe ephemeral local key for non-production environments (never hardcoded in Git!).
        var generated = Convert.ToBase64String(RandomNumberGenerator.GetBytes(48));
        logger?.LogWarning("JWT_SECRET is not configured; using an ephemeral per-process development signing key.");
        return generated;
    }
}

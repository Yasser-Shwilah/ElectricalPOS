using ElectricalPOS.Api.Data;
using Microsoft.IdentityModel.Tokens;
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Text;

namespace ElectricalPOS.Api.Security;

public sealed class JwtTokenService(IConfiguration config)
{
    public (string Token, DateTime ExpiresAt) CreateToken(UserEntity user)
    {
        var key = config["Jwt:Key"] ?? throw new InvalidOperationException("JWT Key is missing.");
        var issuer = config["Jwt:Issuer"] ?? "ElectricalPOS.Api";
        var audience = config["Jwt:Audience"] ?? "ElectricalPOS.Mobile";
        var expiresHours = int.TryParse(config["Jwt:ExpiresHours"], out var h) ? h : 72;

        var expiresAt = DateTime.UtcNow.AddHours(expiresHours);
        var claims = new List<Claim>
        {
            new(JwtRegisteredClaimNames.Sub, user.Id.ToString()),
            new(ClaimTypes.NameIdentifier, user.Id.ToString()),
            new(ClaimTypes.Name, user.Username),
            new(ClaimTypes.Role, user.Role),
            new("fullName", string.IsNullOrWhiteSpace(user.FullName) ? user.Username : user.FullName)
        };

        var signingKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(key));
        var credentials = new SigningCredentials(signingKey, SecurityAlgorithms.HmacSha256);

        var token = new JwtSecurityToken(
            issuer: issuer,
            audience: audience,
            claims: claims,
            expires: expiresAt,
            signingCredentials: credentials);

        return (new JwtSecurityTokenHandler().WriteToken(token), expiresAt);
    }
}

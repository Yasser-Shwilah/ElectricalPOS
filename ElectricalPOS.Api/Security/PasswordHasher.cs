using System.Security.Cryptography;
using System.Text;

namespace ElectricalPOS.Api.Security;

/// <summary>
/// Matches ElectricalPOS.Utilities.PasswordHasher (SHA-256 Base64) so existing WPF users work immediately.
/// </summary>
public static class PasswordHasher
{
    public static string HashPassword(string password)
    {
        var hashedBytes = SHA256.HashData(Encoding.UTF8.GetBytes(password));
        return Convert.ToBase64String(hashedBytes);
    }

    public static bool VerifyPassword(string password, string hashedPassword)
    {
        var hashOfInput = HashPassword(password);
        return string.Equals(hashOfInput, hashedPassword, StringComparison.Ordinal);
    }
}

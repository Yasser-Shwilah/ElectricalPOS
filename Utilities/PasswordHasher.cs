using System.Security.Cryptography;
using System.Text;

namespace ElectricalPOS.Utilities
{
    /// <summary>
    /// Upgraded salted PBKDF2-SHA512 password hasher (`v2$iterations$salt$hash`) matching
    /// `ElectricalPOS.Api.Security.PasswordHasher`.
    /// Backward-compatible with legacy unsalted SHA-256 Base64 hashes in SQL Server.
    /// </summary>
    public static class PasswordHasher
    {
        private const string Prefix = "v2";
        private const int SaltSize = 16;
        private const int HashSize = 32;
        private const int DefaultIterations = 100_000;

        public static string HashPassword(string password)
        {
            ArgumentNullException.ThrowIfNull(password);
            var salt = RandomNumberGenerator.GetBytes(SaltSize);
            var hash = Rfc2898DeriveBytes.Pbkdf2(
                Encoding.UTF8.GetBytes(password),
                salt,
                DefaultIterations,
                HashAlgorithmName.SHA512,
                HashSize);
            return $"{Prefix}${DefaultIterations}${Convert.ToBase64String(salt)}${Convert.ToBase64String(hash)}";
        }

        public static bool VerifyPassword(string password, string hashedPassword)
        {
            if (string.IsNullOrEmpty(password) || string.IsNullOrEmpty(hashedPassword))
                return false;

            if (hashedPassword.StartsWith($"{Prefix}$", StringComparison.Ordinal))
            {
                var parts = hashedPassword.Split('$');
                if (parts.Length != 4 || !int.TryParse(parts[1], out var iterations) || iterations < 10_000)
                    return false;

                try
                {
                    var salt = Convert.FromBase64String(parts[2]);
                    var expectedHash = Convert.FromBase64String(parts[3]);
                    var actualHash = Rfc2898DeriveBytes.Pbkdf2(
                        Encoding.UTF8.GetBytes(password),
                        salt,
                        iterations,
                        HashAlgorithmName.SHA512,
                        expectedHash.Length);
                    return CryptographicOperations.FixedTimeEquals(actualHash, expectedHash);
                }
                catch (FormatException)
                {
                    return false;
                }
            }

            // Legacy unsalted SHA-256 Base64 verification (constant-time compare).
            var legacyInput = SHA256.HashData(Encoding.UTF8.GetBytes(password));
            var legacyExpectedBytes = Encoding.UTF8.GetBytes(hashedPassword);
            var legacyActualBytes = Encoding.UTF8.GetBytes(Convert.ToBase64String(legacyInput));
            return legacyExpectedBytes.Length == legacyActualBytes.Length &&
                   CryptographicOperations.FixedTimeEquals(legacyActualBytes, legacyExpectedBytes);
        }

        public static bool NeedsRehash(string? hashedPassword) =>
            string.IsNullOrEmpty(hashedPassword) || !hashedPassword.StartsWith($"{Prefix}$", StringComparison.Ordinal);
    }
}

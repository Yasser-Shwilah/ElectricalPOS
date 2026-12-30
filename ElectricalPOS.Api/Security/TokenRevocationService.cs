using System.Collections.Concurrent;

namespace ElectricalPOS.Api.Security;

/// <summary>
/// Thread-safe in-memory JWT revocation list keyed by `jti`, with opportunistic expiry pruning.
/// For multi-instance deployments, back this interface with Redis or a SQL revocation table.
/// </summary>
public sealed class TokenRevocationService
{
    private readonly ConcurrentDictionary<string, DateTime> _revokedTokens = new(StringComparer.Ordinal);

    public void Revoke(string? jti, DateTime expiresAtUtc)
    {
        if (string.IsNullOrWhiteSpace(jti)) return;
        PruneExpired();
        _revokedTokens[jti] = expiresAtUtc;
    }

    public bool IsRevoked(string? jti)
    {
        if (string.IsNullOrWhiteSpace(jti)) return false;
        if (!_revokedTokens.TryGetValue(jti, out var expiresAt))
            return false;
        if (expiresAt <= DateTime.UtcNow)
        {
            _revokedTokens.TryRemove(jti, out _);
            return false;
        }
        return true;
    }

    private void PruneExpired()
    {
        if (_revokedTokens.Count < 256) return;
        var now = DateTime.UtcNow;
        foreach (var pair in _revokedTokens)
        {
            if (pair.Value <= now)
                _revokedTokens.TryRemove(pair.Key, out _);
        }
    }
}

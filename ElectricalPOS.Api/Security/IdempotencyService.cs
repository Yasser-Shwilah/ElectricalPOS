using System.Collections.Concurrent;
using System.Security.Claims;

namespace ElectricalPOS.Api.Security;

public sealed record IdempotentResponse(int StatusCode, string ContentType, string Body, DateTime ExpiresAtUtc);

/// <summary>
/// Middleware honoring Android's `X-Idempotency-Key` header on state-changing financial endpoints.
/// Prevents duplicate sales, payments, purchases, cash entries, and shop expenses caused by
/// dropped TCP responses or client retries — without requiring any SQL Server schema migration.
/// </summary>
public sealed class IdempotencyMiddleware(RequestDelegate next)
{
    private const string HeaderName = "X-Idempotency-Key";
    private static readonly TimeSpan EntryTtl = TimeSpan.FromHours(24);
    private static readonly ConcurrentDictionary<string, IdempotentResponse> Completed = new(StringComparer.Ordinal);
    private static readonly ConcurrentDictionary<string, SemaphoreSlim> Locks = new(StringComparer.Ordinal);

    public async Task InvokeAsync(HttpContext context)
    {
        if (!HttpMethods.IsPost(context.Request.Method))
        {
            await next(context);
            return;
        }

        var rawKey = context.Request.Headers[HeaderName].ToString().Trim();
        if (string.IsNullOrEmpty(rawKey) || rawKey.Length > 128)
        {
            await next(context);
            return;
        }

        var path = context.Request.Path.Value?.ToLowerInvariant() ?? string.Empty;
        if (path.StartsWith("/api/auth/", StringComparison.Ordinal))
        {
            await next(context);
            return;
        }

        PruneExpired();
        var userId = context.User.FindFirstValue(ClaimTypes.NameIdentifier) ?? "anon";
        var cacheKey = $"{userId}:{context.Request.Method}:{path}:{rawKey}";

        if (Completed.TryGetValue(cacheKey, out var cached) && cached.ExpiresAtUtc > DateTime.UtcNow)
        {
            context.Response.Headers["X-Idempotency-Replayed"] = "true";
            context.Response.StatusCode = cached.StatusCode;
            context.Response.ContentType = cached.ContentType;
            await context.Response.WriteAsync(cached.Body);
            return;
        }

        var gate = Locks.GetOrAdd(cacheKey, _ => new SemaphoreSlim(1, 1));
        await gate.WaitAsync(context.RequestAborted);
        try
        {
            if (Completed.TryGetValue(cacheKey, out cached) && cached.ExpiresAtUtc > DateTime.UtcNow)
            {
                context.Response.Headers["X-Idempotency-Replayed"] = "true";
                context.Response.StatusCode = cached.StatusCode;
                context.Response.ContentType = cached.ContentType;
                await context.Response.WriteAsync(cached.Body);
                return;
            }

            var originalBody = context.Response.Body;
            using var buffer = new MemoryStream();
            context.Response.Body = buffer;

            try
            {
                await next(context);
                buffer.Position = 0;
                var responseText = await new StreamReader(buffer).ReadToEndAsync();

                // Cache successful (2xx) responses for replay; never cache transient 5xx failures.
                if (context.Response.StatusCode is >= 200 and < 300)
                {
                    var contentType = context.Response.ContentType ?? "application/json; charset=utf-8";
                    Completed[cacheKey] = new IdempotentResponse(
                        context.Response.StatusCode,
                        contentType,
                        responseText,
                        DateTime.UtcNow.Add(EntryTtl));
                }

                buffer.Position = 0;
                await buffer.CopyToAsync(originalBody);
            }
            finally
            {
                context.Response.Body = originalBody;
            }
        }
        finally
        {
            gate.Release();
            if (Completed.ContainsKey(cacheKey))
                Locks.TryRemove(cacheKey, out _);
        }
    }

    private static void PruneExpired()
    {
        if (Completed.Count < 512) return;
        var now = DateTime.UtcNow;
        foreach (var pair in Completed)
        {
            if (pair.Value.ExpiresAtUtc <= now)
                Completed.TryRemove(pair.Key, out _);
        }
    }
}

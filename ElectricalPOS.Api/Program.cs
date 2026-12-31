using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Security;
using ElectricalPOS.Api.Services;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.EntityFrameworkCore;
using Microsoft.IdentityModel.Tokens;
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Text;
using System.Threading.RateLimiting;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddDbContext<PosDbContext>(options =>
    options.UseSqlServer(builder.Configuration.GetConnectionString("DefaultConnection")));

builder.Services.AddMemoryCache();
builder.Services.AddHttpClient("AdvisorLlm");
builder.Services.AddSingleton<TokenRevocationService>();
builder.Services.AddSingleton<JwtTokenService>();
builder.Services.AddScoped<SmartAdvisorService>();

var resolvedJwtKey = JwtTokenService.ResolveSigningKey(builder.Configuration, builder.Environment);
var jwtIssuer = builder.Configuration["Jwt:Issuer"] ?? "ElectricalPOS.Api";
var jwtAudience = builder.Configuration["Jwt:Audience"] ?? "ElectricalPOS.Mobile";

builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(options =>
    {
        options.TokenValidationParameters = new TokenValidationParameters
        {
            ValidateIssuer = true,
            ValidateAudience = true,
            ValidateLifetime = true,
            ValidateIssuerSigningKey = true,
            ClockSkew = TimeSpan.FromMinutes(1),
            ValidIssuer = jwtIssuer,
            ValidAudience = jwtAudience,
            IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(resolvedJwtKey))
        };

        options.Events = new JwtBearerEvents
        {
            OnTokenValidated = async context =>
            {
                var revocation = context.HttpContext.RequestServices.GetRequiredService<TokenRevocationService>();
                var jti = context.Principal?.FindFirstValue(JwtRegisteredClaimNames.Jti);
                if (revocation.IsRevoked(jti))
                {
                    context.Fail("Token has been revoked.");
                    return;
                }

                // Verify the user still exists and role has not changed/been downgraded.
                var idClaim = context.Principal?.FindFirstValue(ClaimTypes.NameIdentifier);
                if (!int.TryParse(idClaim, out var userId) || userId <= 0)
                {
                    context.Fail("Invalid user identifier claim.");
                    return;
                }

                var db = context.HttpContext.RequestServices.GetRequiredService<PosDbContext>();
                var liveUser = await db.Users.AsNoTracking()
                    .Where(u => u.Id == userId)
                    .Select(u => new { u.Id, u.Role })
                    .FirstOrDefaultAsync(context.HttpContext.RequestAborted);

                if (liveUser == null)
                {
                    context.Fail("User account no longer exists.");
                    return;
                }

                var tokenRole = context.Principal?.FindFirstValue(ClaimTypes.Role);
                if (!string.Equals(liveUser.Role, tokenRole, StringComparison.OrdinalIgnoreCase))
                {
                    context.Fail("User role changed; please sign in again.");
                }
            }
        };
    });

builder.Services.AddAuthorization();

builder.Services.AddRateLimiter(options =>
{
    options.RejectionStatusCode = StatusCodes.Status429TooManyRequests;
    options.AddPolicy("login", httpContext =>
        RateLimitPartition.GetFixedWindowLimiter(
            partitionKey: httpContext.Connection.RemoteIpAddress?.ToString() ?? "unknown",
            factory: _ => new FixedWindowRateLimiterOptions
            {
                PermitLimit = 10,
                Window = TimeSpan.FromMinutes(1),
                QueueLimit = 0,
                AutoReplenishment = true
            }));
    options.AddPolicy("advisor", httpContext =>
        RateLimitPartition.GetFixedWindowLimiter(
            partitionKey: httpContext.Connection.RemoteIpAddress?.ToString() ?? "unknown",
            factory: _ => new FixedWindowRateLimiterOptions
            {
                PermitLimit = 20,
                Window = TimeSpan.FromMinutes(1),
                QueueLimit = 0,
                AutoReplenishment = true
            }));
});

var allowedOrigins = builder.Configuration.GetSection("Cors:AllowedOrigins").Get<string[]>() ?? [];
builder.Services.AddCors(options =>
    options.AddPolicy("MobileLan", policy =>
    {
        if (allowedOrigins.Length > 0)
        {
            policy.WithOrigins(allowedOrigins).AllowAnyHeader().AllowAnyMethod();
        }
        else
        {
            policy.DisallowCredentials();
        }
    }));

builder.Services.AddControllers();
builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen();

var app = builder.Build();

var swaggerEnabled = app.Environment.IsDevelopment() || app.Configuration.GetValue<bool>("Swagger:Enabled");
if (swaggerEnabled)
{
    app.UseSwagger();
    app.UseSwaggerUI(c =>
    {
        c.SwaggerEndpoint("/swagger/v1/swagger.json", "ElectricalPOS API v1");
        c.RoutePrefix = "swagger";
    });
}

app.UseCors("MobileLan");
app.UseRateLimiter();
app.UseAuthentication();
app.UseAuthorization();
app.UseMiddleware<IdempotencyMiddleware>();

app.MapGet("/api/health", async (PosDbContext db) =>
{
    var dbConnected = false;
    try
    {
        dbConnected = await db.Database.CanConnectAsync();
    }
    catch
    {
        dbConnected = false;
    }

    return Results.Ok(new
    {
        status = "ok",
        service = "ElectricalPOS.Api",
        version = "4.4.0",
        databaseConnected = dbConnected,
        tailscaleReady = true,
        idempotencySupported = true,
        timestamp = DateTime.UtcNow
    });
});

app.MapControllers();
app.Run();

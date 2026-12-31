using ElectricalPOS.Api.Data;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace ElectricalPOS.Api.Services;

public sealed record AdvisorOptions
{
    public string Provider { get; init; } = "Local"; // Local | Ollama | Gemini | OpenAI
    public string ApiKey { get; init; } = string.Empty;
    public string BaseUrl { get; init; } = string.Empty;
    public string Model { get; init; } = string.Empty;
    public int TimeoutSeconds { get; init; } = 18;
    public int DailyLimit { get; init; } = 120;
    public int CacheMinutes { get; init; } = 5;
}

public sealed record AdvisorStatusDto(
    string Provider,
    bool LlmConfigured,
    string Model,
    string PrivacyMode,
    int DailyRequestsUsed,
    int DailyLimit,
    int CacheMinutes,
    bool ReadOnly,
    string Message,
    DateTime CheckedAtUtc
);

public sealed record AdvisorMetricDto(
    string Label,
    string Value,
    string Tone // accent | success | warning | danger | neutral
);

public sealed record AdvisorDecisionDto(
    string Id,
    string Level,       // daily | inventory | financial | admin | organizational
    string Severity,    // critical | warning | positive | info
    string Confidence,  // verified | estimated | insufficient_data
    string Title,
    string Summary,
    string Evidence,
    string ExpectedImpact,
    string RecommendedAction
);

public sealed record AdvisorForecastDto(
    int HorizonDays,
    bool Available,
    string Confidence,
    decimal ProjectedSalesUsd,
    decimal ProjectedProfitUsd,
    decimal DailyAverageUsd,
    int SampleDays,
    string Note
);

public sealed record AdvisorReorderItemDto(
    int ProductId,
    string Name,
    string CategoryName,
    int CurrentStock,
    decimal AvgDailySold,
    int? DaysOfCover,
    int SuggestedOrderQty,
    decimal EstimatedCostUsd
);

public sealed record AdvisorDeadStockItemDto(
    int ProductId,
    string Name,
    string CategoryName,
    int CurrentStock,
    decimal FrozenCapitalUsd,
    int? DaysSinceLastSale
);

public sealed record AdvisorCrossSellDto(
    string FirstProduct,
    string SecondProduct,
    int CoPurchaseCount
);

public sealed record AdvisorBriefDto(
    DateTime GeneratedAtUtc,
    decimal ActiveExchangeRate,
    decimal TodaySalesUsd,
    decimal TodayProfitUsd,
    int TodayInvoicesCount,
    decimal Last30DaysSalesUsd,
    decimal Last30DaysProfitUsd,
    decimal Prev30DaysSalesUsd,
    decimal Last30DaysExpensesUsd,
    decimal Prev30DaysExpensesUsd,
    decimal Last30DaysPurchasesUsd,
    decimal TotalCustomerDebtUsd,
    int DebtorsCount,
    decimal TotalSupplierDebtUsd,
    int CreditorsCount,
    decimal DeadStockCapitalUsd,
    int DeadStockCount,
    int OutOfStockCount,
    int LowStockCount,
    int TotalProducts,
    string? PeakDayOfWeek,
    int? PeakHour,
    DateTime? LastBackupAt,
    int ActiveSalesDaysLast30,
    List<AdvisorDecisionDto> Decisions,
    List<AdvisorForecastDto> Forecasts,
    List<AdvisorReorderItemDto> ReorderItems,
    List<AdvisorDeadStockItemDto> DeadStockItems,
    List<AdvisorCrossSellDto> CrossSellPairs
);

public sealed record AdvisorAskRequest(
    string Question,
    string Currency = "USD"
);

public sealed record AdvisorAskResponse(
    string Question,
    string Source, // local_verified | llm_grounded
    string Provider,
    string Headline,
    string Answer,
    string Disclaimer,
    List<AdvisorMetricDto> Metrics,
    List<string> SuggestedFollowUps,
    string? FallbackNote,
    DateTime GeneratedAtUtc
);

public sealed class SmartAdvisorService(
    PosDbContext db,
    IConfiguration configuration,
    IMemoryCache cache,
    IHttpClientFactory httpClientFactory,
    ILogger<SmartAdvisorService> logger)
{
    private static readonly object QuotaLock = new();
    private static DateOnly _quotaDay = DateOnly.FromDateTime(DateTime.UtcNow);
    private static int _dailyRequestsUsed;

    private static readonly string[] ArabicDays =
    [
        "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    ];

    private static readonly JsonSerializerOptions JsonOpts = new()
    {
        PropertyNamingPolicy = JsonNamingPolicy.CamelCase,
        DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull
    };

    public AdvisorOptions ResolveOptions()
    {
        var section = configuration.GetSection("Advisor");
        var provider = FirstNonEmpty(
            Environment.GetEnvironmentVariable("ADVISOR_PROVIDER"),
            section["Provider"],
            "Local");

        var apiKey = FirstNonEmpty(
            Environment.GetEnvironmentVariable("ADVISOR_API_KEY"),
            section["ApiKey"],
            string.Empty);

        var baseUrl = FirstNonEmpty(
            Environment.GetEnvironmentVariable("ADVISOR_BASE_URL"),
            section["BaseUrl"],
            DefaultBaseUrlFor(provider));

        var model = FirstNonEmpty(
            Environment.GetEnvironmentVariable("ADVISOR_MODEL"),
            section["Model"],
            DefaultModelFor(provider));

        var timeout = int.TryParse(
            FirstNonEmpty(Environment.GetEnvironmentVariable("ADVISOR_TIMEOUT_SECONDS"), section["TimeoutSeconds"], "18"),
            out var t) ? Math.Clamp(t, 5, 60) : 18;

        var dailyLimit = int.TryParse(
            FirstNonEmpty(Environment.GetEnvironmentVariable("ADVISOR_DAILY_LIMIT"), section["DailyLimit"], "120"),
            out var dl) ? Math.Clamp(dl, 10, 5000) : 120;

        var cacheMinutes = int.TryParse(
            FirstNonEmpty(Environment.GetEnvironmentVariable("ADVISOR_CACHE_MINUTES"), section["CacheMinutes"], "5"),
            out var cm) ? Math.Clamp(cm, 1, 60) : 5;

        return new AdvisorOptions
        {
            Provider = NormalizeProvider(provider),
            ApiKey = apiKey,
            BaseUrl = baseUrl.TrimEnd('/'),
            Model = model,
            TimeoutSeconds = timeout,
            DailyLimit = dailyLimit,
            CacheMinutes = cacheMinutes
        };
    }

    public AdvisorStatusDto GetStatus()
    {
        var opts = ResolveOptions();
        var configured = IsLlmReady(opts);
        var used = GetDailyUsage();
        var privacy = opts.Provider switch
        {
            "Local" => "local-only",
            "Ollama" => "lan-private-no-cloud",
            _ => "zero-pii-aggregate-only"
        };

        var msg = opts.Provider switch
        {
            "Local" => "وضع التحليل المحلي الحتمي مفعّل (دقة 100% من SQL Server دون إرسال أي بيانات للإنترنت).",
            "Ollama" when configured => $"متصل بنموذج Ollama المحلي ({opts.Model}) مع ضمان عدم مغادرة البيانات للمحل.",
            _ when configured => $"جسر الذكاء الاصطناعي ({opts.Provider} / {opts.Model}) جاهز ويُرسل مجاميع مجهولة الهوية فقط.",
            _ => $"تم اختيار {opts.Provider} لكن مفتاح API أو عنوان الخدمة غير مضبوط على السيرفر — يعمل المستشار بالوضع المحلي الدقيق تلقائياً."
        };

        return new AdvisorStatusDto(
            Provider: opts.Provider,
            LlmConfigured: configured,
            Model: configured ? opts.Model : "deterministic-sql-engine",
            PrivacyMode: privacy,
            DailyRequestsUsed: used,
            DailyLimit: opts.DailyLimit,
            CacheMinutes: opts.CacheMinutes,
            ReadOnly: true,
            Message: msg,
            CheckedAtUtc: DateTime.UtcNow
        );
    }

    public async Task<AdvisorBriefDto> BuildBriefAsync(CancellationToken ct = default)
    {
        var now = DateTime.Now;
        var today = now.Date;
        var start30 = today.AddDays(-29);
        var start60 = today.AddDays(-59);
        var start90 = today.AddDays(-89);

        var products = await db.Products.AsNoTracking()
            .Include(p => p.Category)
            .ToListAsync(ct);

        var sales90 = await db.Sales.AsNoTracking()
            .Where(s => s.Date >= start90)
            .Include(s => s.SaleItems)
            .ThenInclude(si => si.Product)
            .ToListAsync(ct);

        var cash60 = await db.CashTransactions.AsNoTracking()
            .Where(t => t.Date >= start60)
            .ToListAsync(ct);

        var purchases30 = await db.Purchases.AsNoTracking()
            .Where(p => p.Date >= start30)
            .Select(p => p.TotalAmount)
            .ToListAsync(ct);

        var customerDebts = await db.Customers.AsNoTracking()
            .Where(c => c.TotalDebt > 0)
            .Select(c => c.TotalDebt)
            .ToListAsync(ct);

        var supplierDebts = await db.Suppliers.AsNoTracking()
            .Where(s => s.TotalDebt > 0)
            .Select(s => s.TotalDebt)
            .ToListAsync(ct);

        var activeRate = await db.ExchangeRates.AsNoTracking()
            .Where(r => r.IsActive)
            .OrderByDescending(r => r.EffectiveAt)
            .Select(r => r.USDToSYP)
            .FirstOrDefaultAsync(ct);

        var lastBackupAt = await db.Backups.AsNoTracking()
            .Where(b => b.Status == "Completed")
            .OrderByDescending(b => b.CreatedAt)
            .Select(b => (DateTime?)b.CreatedAt)
            .FirstOrDefaultAsync(ct);

        var todaySales = sales90.Where(s => s.Date.Date == today).ToList();
        var sales30 = sales90.Where(s => s.Date.Date >= start30).ToList();
        var prevSales30 = sales90.Where(s => s.Date.Date >= start60 && s.Date.Date < start30).ToList();

        var expenses30 = cash60
            .Where(t => CashTransactionTypes.IsExpense(t.Type) && t.Date.Date >= start30)
            .Sum(t => t.Amount);
        var prevExpenses30 = cash60
            .Where(t => CashTransactionTypes.IsExpense(t.Type) && t.Date.Date >= start60 && t.Date.Date < start30)
            .Sum(t => t.Amount);

        var sales30Total = sales30.Sum(s => s.TotalAmount);
        var profit30Total = sales30.Sum(s => s.Profit);
        var prevSales30Total = prevSales30.Sum(s => s.TotalAmount);
        var purchases30Total = purchases30.Sum();

        var totalCustomerDebt = customerDebts.Sum();
        var totalSupplierDebt = supplierDebts.Sum();

        var outOfStock = products.Where(p => p.Quantity <= 0).ToList();
        var lowStock = products.Where(p => p.Quantity > 0 && p.Quantity <= 4).ToList();

        // Velocity & Reorder (based on actual sold qty in last 30 days)
        var soldQty30 = sales30
            .SelectMany(s => s.SaleItems)
            .GroupBy(i => i.ProductId)
            .ToDictionary(g => g.Key, g => g.Sum(x => x.Quantity));

        var reorderItems = products
            .Select(p =>
            {
                var qtySold = soldQty30.TryGetValue(p.Id, out var q) ? q : 0;
                var avgDaily = qtySold / 30m;
                int? daysCover = avgDaily > 0m ? (int)Math.Floor(Math.Max(0, p.Quantity) / avgDaily) : null;
                var targetCover = (int)Math.Ceiling(avgDaily * 14m);
                var suggested = Math.Max(0, targetCover - Math.Max(0, p.Quantity));
                if (p.Quantity <= 0 && suggested == 0) suggested = Math.Max(5, qtySold);
                return new AdvisorReorderItemDto(
                    ProductId: p.Id,
                    Name: p.Name,
                    CategoryName: p.Category?.Name ?? "غير مصنّف",
                    CurrentStock: p.Quantity,
                    AvgDailySold: Math.Round(avgDaily, 2),
                    DaysOfCover: daysCover,
                    SuggestedOrderQty: suggested,
                    EstimatedCostUsd: Math.Round(suggested * Math.Max(0m, p.PurchasePrice), 2)
                );
            })
            .Where(r => r.CurrentStock <= 0 || (r.DaysOfCover.HasValue && r.DaysOfCover.Value <= 10))
            .OrderBy(r => r.DaysOfCover ?? (r.CurrentStock <= 0 ? -1 : 999))
            .ThenByDescending(r => r.AvgDailySold)
            .Take(8)
            .ToList();

        // Dead stock / frozen capital (only flag if product is older than 30 days and has no sale in last 30d)
        var soldProductIds30 = soldQty30.Keys.ToHashSet();
        var deadStockItems = products
            .Where(p => p.Quantity > 0 && p.CreatedAt <= start30 && !soldProductIds30.Contains(p.Id))
            .Select(p =>
            {
                var daysSince = p.LastSaleDate.HasValue
                    ? (int?)(today - p.LastSaleDate.Value.Date).TotalDays
                    : null;
                var frozen = Math.Round(p.Quantity * Math.Max(0m, p.PurchasePrice), 2);
                return new AdvisorDeadStockItemDto(
                    ProductId: p.Id,
                    Name: p.Name,
                    CategoryName: p.Category?.Name ?? "غير مصنّف",
                    CurrentStock: p.Quantity,
                    FrozenCapitalUsd: frozen,
                    DaysSinceLastSale: daysSince
                );
            })
            .OrderByDescending(d => d.FrozenCapitalUsd)
            .Take(8)
            .ToList();

        var deadStockTotalCapital = products
            .Where(p => p.Quantity > 0 && p.CreatedAt <= start30 && !soldProductIds30.Contains(p.Id))
            .Sum(p => p.Quantity * Math.Max(0m, p.PurchasePrice));

        // Cross-sell pairs across multi-item invoices
        var pairCounts = new Dictionary<(string, string), int>();
        foreach (var sale in sales90)
        {
            var names = sale.SaleItems
                .Select(i => i.Product?.Name)
                .Where(n => !string.IsNullOrWhiteSpace(n))
                .Select(n => n!)
                .Distinct()
                .OrderBy(n => n, StringComparer.OrdinalIgnoreCase)
                .Take(8)
                .ToList();

            for (var i = 0; i < names.Count; i++)
            {
                for (var j = i + 1; j < names.Count; j++)
                {
                    var key = (names[i], names[j]);
                    pairCounts[key] = pairCounts.GetValueOrDefault(key) + 1;
                }
            }
        }

        var crossSellPairs = pairCounts
            .Where(kv => kv.Value >= 2)
            .OrderByDescending(kv => kv.Value)
            .Take(5)
            .Select(kv => new AdvisorCrossSellDto(kv.Key.Item1, kv.Key.Item2, kv.Value))
            .ToList();

        // Peak day & hour
        string? peakDay = null;
        int? peakHour = null;
        if (sales90.Count >= 5)
        {
            var bestDay = sales90.GroupBy(s => s.Date.DayOfWeek).OrderByDescending(g => g.Count()).FirstOrDefault();
            if (bestDay != null) peakDay = ArabicDays[(int)bestDay.Key];

            var bestHour = sales90.GroupBy(s => s.Date.Hour).OrderByDescending(g => g.Count()).FirstOrDefault();
            if (bestHour != null) peakHour = bestHour.Key;
        }

        // Weighted statistical forecasts (never fabricated when insufficient data)
        var dailySales30 = sales30
            .GroupBy(s => s.Date.Date)
            .Select(g => new { Day = g.Key, Sales = g.Sum(x => x.TotalAmount), Profit = g.Sum(x => x.Profit) })
            .OrderBy(x => x.Day)
            .ToList();

        var forecasts = BuildForecasts(dailySales30.Select(x => (x.Day, x.Sales, x.Profit)).ToList(), today);

        // Build structured executive decisions
        var decisions = new List<AdvisorDecisionDto>();

        if (reorderItems.Count > 0)
        {
            var urgent = reorderItems.First();
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_reorder",
                Level: "inventory",
                Severity: urgent.CurrentStock <= 0 ? "critical" : "warning",
                Confidence: "verified",
                Title: urgent.CurrentStock <= 0
                    ? $"نفاد أصناف عالية الطلب ({outOfStock.Count} صنف نافد)"
                    : $"أصناف تقترب من النفاد خلال أيام ({reorderItems.Count} صنف)",
                Summary: $"الصنف «{urgent.Name}» رصيده الحالي {urgent.CurrentStock} قطعة ومعدل بيعه اليومي {urgent.AvgDailySold:0.##}.",
                Evidence: $"مقترح طلب {urgent.SuggestedOrderQty} قطعة لتغطية 14 يوماً بتكلفة تقديرية ${urgent.EstimatedCostUsd:0.##}",
                ExpectedImpact: "منع ضياع المبيعات اليومية والحفاظ على ثقة الزبائن.",
                RecommendedAction: "أصدر أمر شراء للأصناف الأسرع دوراناً أولاً."
            ));
        }

        if (deadStockItems.Count > 0 && deadStockTotalCapital > 0)
        {
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_dead_stock",
                Level: "financial",
                Severity: deadStockTotalCapital >= Math.Max(500m, sales30Total * 0.25m) ? "warning" : "info",
                Confidence: "verified",
                Title: $"رأس مال مجمّد في أصناف راكدة ({deadStockItems.Count}+ صنف)",
                Summary: $"توجد بضاعة لم تُبع منذ 30 يوماً فأكثر بقيمة تكلفة تقديرية ${deadStockTotalCapital:0.##}.",
                Evidence: $"أعلى صنف مجمّد: «{deadStockItems[0].Name}» ({deadStockItems[0].CurrentStock} قطعة — ${deadStockItems[0].FrozenCapitalUsd:0.##})",
                ExpectedImpact: "تحرير السيولة النقدية لإعادة استثمارها في الأصناف الأسرع دوراناً.",
                RecommendedAction: "نفّذ عروض تصفية مدروسة أو باقات دمج مع الأصناف الرائجة."
            ));
        }

        if (sales30Total > 0 && prevSales30Total > 0)
        {
            var diffPct = ((sales30Total - prevSales30Total) / prevSales30Total) * 100m;
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_sales_momentum",
                Level: "daily",
                Severity: diffPct >= 5m ? "positive" : diffPct <= -10m ? "warning" : "info",
                Confidence: "verified",
                Title: diffPct >= 0
                    ? $"نمو المبيعات آخر 30 يوماً (+{diffPct:0.#}%)"
                    : $"تراجع المبيعات آخر 30 يوماً ({diffPct:0.#}%)",
                Summary: $"إجمالي مبيعات آخر 30 يوماً بلغ ${sales30Total:0.##} مقابل ${prevSales30Total:0.##} للفترة السابقة.",
                Evidence: $"صافي الربح الإجمالي: ${profit30Total:0.##} (هامش {(sales30Total > 0 ? profit30Total / sales30Total * 100m : 0m):0.#}%)",
                ExpectedImpact: diffPct >= 0 ? "استثمر الزخم في تعزيز مخزون الأصناف الرابحة." : "راجع التسعير وحركة الأصناف الأساسية فوراً.",
                RecommendedAction: diffPct >= 0 ? "راقب الأصناف المتصدرة لضمان عدم نفادها." : "افحص أكثر الفئات تراجعاً وأسباب انخفاض الفواتير."
            ));
        }

        if (expenses30 > 0)
        {
            var spike = prevExpenses30 > 0 && expenses30 > prevExpenses30 * 1.2m;
            var expenseRatio = sales30Total > 0 ? (expenses30 / sales30Total) * 100m : 0m;
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_expenses",
                Level: "admin",
                Severity: spike ? "warning" : "info",
                Confidence: "verified",
                Title: spike ? "ارتفاع ملحوظ في المصاريف التشغيلية" : "متابعة نسبة المصاريف التشغيلية",
                Summary: $"مصاريف آخر 30 يوماً بلغت ${expenses30:0.##} منفصلة عن تكاليف المشتريات (${purchases30Total:0.##}).",
                Evidence: prevExpenses30 > 0
                    ? $"مقارنة بالـ 30 يوماً السابقة: ${prevExpenses30:0.##} | نسبة من المبيعات: {expenseRatio:0.#}%"
                    : $"نسبة المصاريف من المبيعات: {expenseRatio:0.#}%",
                ExpectedImpact: "ضبط التكاليف الثابتة يحمي صافي الربح التشغيلي.",
                RecommendedAction: "راجع بنود المصاريف الأكبر وضع سقفاً شهرياً لكل بند."
            ));
        }

        if (totalCustomerDebt > 0 || totalSupplierDebt > 0)
        {
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_debts",
                Level: "admin",
                Severity: totalCustomerDebt > Math.Max(1m, sales30Total) ? "warning" : "info",
                Confidence: "verified",
                Title: "إدارة الذمم المالية والسيولة",
                Summary: $"ذمم العملاء المستحقة لك: ${totalCustomerDebt:0.##} ({customerDebts.Count} حساب) | مستحقات الموردين: ${totalSupplierDebt:0.##} ({supplierDebts.Count} مورد).",
                Evidence: $"صافي مركز الذمم (لك − عليك): ${(totalCustomerDebt - totalSupplierDebt):0.##}",
                ExpectedImpact: "تحصيل الدفعات المتأخرة يخفض الضغط على رأس المال العامل.",
                RecommendedAction: "جدوِل متابعة تحصيل أسبوعية للذمم الأكبر قبل الالتزام بمشتريات آجلة جديدة."
            ));
        }

        var missingModelCount = products.Count(p => string.IsNullOrWhiteSpace(p.ModelNumber));
        var backupOld = !lastBackupAt.HasValue || (now - lastBackupAt.Value).TotalDays >= 7;
        if (backupOld)
        {
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_backup_hygiene",
                Level: "organizational",
                Severity: "critical",
                Confidence: "verified",
                Title: "تحديث النسخ الاحتياطي لقاعدة البيانات",
                Summary: lastBackupAt.HasValue
                    ? $"آخر نسخة احتياطية مكتملة كانت قبل {(int)(now - lastBackupAt.Value).TotalDays} يوماً."
                    : "لا توجد نسخة احتياطية مكتملة مسجلة في سجل النسخ.",
                Evidence: "يوصى بنسخة احتياطية أسبوعية على الأقل لحماية الفواتير والحسابات.",
                ExpectedImpact: "حماية كاملة لسجلات المحل من أي عطل مفاجئ في القرص أو الكهرباء.",
                RecommendedAction: "أنشئ نسخة احتياطية الآن من شاشة النسخ الاحتياطي."
            ));
        }

        if (peakDay != null && peakHour.HasValue)
        {
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_staffing",
                Level: "organizational",
                Severity: "info",
                Confidence: "verified",
                Title: $"تنظيم وقت الذروة: يوم {peakDay} الساعة {peakHour:00}:00",
                Summary: "أظهرت فواتير آخر 90 يوماً أعلى كثافة حركة بيع في هذا اليوم وهذه الساعة.",
                Evidence: $"مبني على {sales90.Count} فاتورة فعلية مسجلة في قاعدة البيانات.",
                ExpectedImpact: "تقليل وقت انتظار الزبائن وتسريع إنجاز الفواتير وتجهيز الطلبات.",
                RecommendedAction: "خصّص ساعات الذروة للبيع السريع وأجّل الجرد وإدخال البضاعة لساعات الهدوء."
            ));
        }
        else if (missingModelCount > 0)
        {
            decisions.Add(new AdvisorDecisionDto(
                Id: "srv_catalog_hygiene",
                Level: "organizational",
                Severity: "info",
                Confidence: "verified",
                Title: "تحسين تنظيم بيانات الكتالوج",
                Summary: $"يوجد {missingModelCount} صنف بدون رقم موديل مسجّل.",
                Evidence: $"من أصل {products.Count} صنف في قاعدة البيانات.",
                ExpectedImpact: "تسريع البحث وتقليل أخطاء البيع والمطابقة مع الموردين.",
                RecommendedAction: "أضف أرقام الموديل للأصناف الأكثر طلباً تدريجياً."
            ));
        }

        return new AdvisorBriefDto(
            GeneratedAtUtc: DateTime.UtcNow,
            ActiveExchangeRate: activeRate,
            TodaySalesUsd: todaySales.Sum(s => s.TotalAmount),
            TodayProfitUsd: todaySales.Sum(s => s.Profit),
            TodayInvoicesCount: todaySales.Count,
            Last30DaysSalesUsd: sales30Total,
            Last30DaysProfitUsd: profit30Total,
            Prev30DaysSalesUsd: prevSales30Total,
            Last30DaysExpensesUsd: expenses30,
            Prev30DaysExpensesUsd: prevExpenses30,
            Last30DaysPurchasesUsd: purchases30Total,
            TotalCustomerDebtUsd: totalCustomerDebt,
            DebtorsCount: customerDebts.Count,
            TotalSupplierDebtUsd: totalSupplierDebt,
            CreditorsCount: supplierDebts.Count,
            DeadStockCapitalUsd: deadStockTotalCapital,
            DeadStockCount: deadStockItems.Count,
            OutOfStockCount: outOfStock.Count,
            LowStockCount: lowStock.Count,
            TotalProducts: products.Count,
            PeakDayOfWeek: peakDay,
            PeakHour: peakHour,
            LastBackupAt: lastBackupAt,
            ActiveSalesDaysLast30: dailySales30.Count,
            Decisions: decisions,
            Forecasts: forecasts,
            ReorderItems: reorderItems,
            DeadStockItems: deadStockItems,
            CrossSellPairs: crossSellPairs
        );
    }

    public async Task<AdvisorAskResponse> AskAsync(AdvisorAskRequest request, CancellationToken ct = default)
    {
        var question = (request.Question ?? string.Empty).Trim();
        if (question.Length == 0)
        {
            question = "ما أهم 3 قرارات لليوم؟";
        }
        if (question.Length > 500)
        {
            question = question[..500];
        }

        var currency = string.Equals(request.Currency, "SYP", StringComparison.OrdinalIgnoreCase) ? "SYP" : "USD";
        var brief = await BuildBriefAsync(ct);
        var opts = ResolveOptions();
        var deterministic = BuildDeterministicAnswer(question, brief, currency);

        if (!IsLlmReady(opts))
        {
            return deterministic with
            {
                FallbackNote = opts.Provider == "Local"
                    ? null
                    : $"وضع {opts.Provider} غير مضبوط بمفتاح صالح على السيرفر؛ تم تقديم إجابة محلية موثّقة 100%."
            };
        }

        var cacheKey = $"adv:{opts.Provider}:{opts.Model}:{currency}:{question.ToLowerInvariant()}:{brief.TodayInvoicesCount}:{Math.Round(brief.TodaySalesUsd, 2)}";
        if (cache.TryGetValue<AdvisorAskResponse>(cacheKey, out var cached) && cached != null)
        {
            return cached;
        }

        if (!TryConsumeDailyQuota(opts.DailyLimit))
        {
            return deterministic with
            {
                FallbackNote = "تم بلوغ الحد اليومي المؤقت لاستعلامات الذكاء الاصطناعي؛ تم الرد بالحساب المحلي الدقيق."
            };
        }

        try
        {
            var anonymizedSnapshot = BuildAnonymizedPromptContext(brief, currency);
            var llmText = await CallLlmAsync(opts, question, anonymizedSnapshot, ct);
            if (string.IsNullOrWhiteSpace(llmText))
            {
                return deterministic with
                {
                    FallbackNote = "لم يُرجع المزوّد نصاً مناسباً؛ تم عرض الإجابة المحلية الموثّقة."
                };
            }

            var response = new AdvisorAskResponse(
                Question: question,
                Source: "llm_grounded",
                Provider: $"{opts.Provider} ({opts.Model})",
                Headline: deterministic.Headline,
                Answer: llmText.Trim(),
                Disclaimer: "الصياغة عبر نموذج ذكاء اصطناعي، أما جميع الأرقام في البطاقة المرفقة فمستخرجة مباشرة من SQL Server دون أي تعديل.",
                Metrics: deterministic.Metrics,
                SuggestedFollowUps: deterministic.SuggestedFollowUps,
                FallbackNote: null,
                GeneratedAtUtc: DateTime.UtcNow
            );

            cache.Set(cacheKey, response, TimeSpan.FromMinutes(opts.CacheMinutes));
            return response;
        }
        catch (Exception ex)
        {
            logger.LogWarning(ex, "Advisor LLM call failed for provider {Provider}; falling back to deterministic engine.", opts.Provider);
            return deterministic with
            {
                FallbackNote = "تعذّر الاتصال بخدمة الذكاء الاصطناعي حالياً؛ تم عرض الإجابة المحلية الدقيقة المستندة لقاعدة البيانات."
            };
        }
    }

    private static List<AdvisorForecastDto> BuildForecasts(List<(DateTime Day, decimal Sales, decimal Profit)> dailyPoints, DateTime today)
    {
        var activeDays = dailyPoints.Count;
        if (activeDays < 5)
        {
            return
            [
                new AdvisorForecastDto(7, false, "insufficient_data", 0m, 0m, 0m, activeDays, "يلزم 5 أيام بيع فعلية على الأقل لبناء توقع إحصائي صادق."),
                new AdvisorForecastDto(30, false, "insufficient_data", 0m, 0m, 0m, activeDays, "توقعات 30 يوماً تظهر تلقائياً بعد تراكم سجل مبيعات كافٍ.")
            ];
        }

        // Recency-weighted daily average over active span (up to 30 calendar days)
        var weightedSales = 0m;
        var weightedProfit = 0m;
        var totalWeight = 0m;
        foreach (var pt in dailyPoints)
        {
            var daysAgo = Math.Max(0, (today - pt.Day).Days);
            var weight = daysAgo <= 6 ? 1.6m : daysAgo <= 13 ? 1.25m : 1.0m;
            weightedSales += pt.Sales * weight;
            weightedProfit += pt.Profit * weight;
            totalWeight += weight;
        }

        var avgSales = totalWeight > 0 ? weightedSales / totalWeight : 0m;
        var avgProfit = totalWeight > 0 ? weightedProfit / totalWeight : 0m;
        var calendarSpan = Math.Clamp((today - dailyPoints.First().Day).Days + 1, 7, 30);
        var activityRatio = Math.Clamp(activeDays / (decimal)calendarSpan, 0.25m, 1m);

        var effectiveConf7 = activeDays >= 7 ? "estimated" : "insufficient_data";
        var effectiveConf30 = activeDays >= 15 ? "estimated" : "insufficient_data";

        var proj7Sales = Math.Round(avgSales * 7m * activityRatio, 2);
        var proj7Profit = Math.Round(avgProfit * 7m * activityRatio, 2);
        var proj30Sales = Math.Round(avgSales * 30m * activityRatio, 2);
        var proj30Profit = Math.Round(avgProfit * 30m * activityRatio, 2);

        return
        [
            new AdvisorForecastDto(
                7,
                activeDays >= 5,
                effectiveConf7,
                proj7Sales,
                proj7Profit,
                Math.Round(avgSales * activityRatio, 2),
                activeDays,
                "توقع إحصائي مرجّح بأحدث 7 أيام — قد يتغير مع تغير سعر الصرف أو العروض."
            ),
            new AdvisorForecastDto(
                30,
                activeDays >= 7,
                effectiveConf30,
                proj30Sales,
                proj30Profit,
                Math.Round(avgSales * activityRatio, 2),
                activeDays,
                activeDays >= 7
                    ? "تقدير مبني على متوسط النشاط المرجّح خلال آخر 30 يوماً."
                    : "يلزم 7 أيام بيع على الأقل لتقدير 30 يوماً."
            )
        ];
    }

    private static AdvisorAskResponse BuildDeterministicAnswer(string question, AdvisorBriefDto b, string currency)
    {
        var q = question.ToLowerInvariant();
        string Fmt(decimal usd) => FormatMoney(usd, currency, b.ActiveExchangeRate);

        var metrics = new List<AdvisorMetricDto>();
        string headline;
        string answer;
        var followUps = new List<string>
        {
            "أي أصناف يجب طلبها الآن؟",
            "أين يتجمّد رأس المال؟",
            "توقع المبيعات للأيام القادمة"
        };

        if (ContainsAny(q, "طلب", "نفد", "مخزون", "بضاعة", "شراء", "إعادة", "reorder", "stock"))
        {
            headline = "خطة إعادة التموين والمخزون";
            metrics.Add(new("نافد تماماً", b.OutOfStockCount.ToString(), b.OutOfStockCount > 0 ? "danger" : "success"));
            metrics.Add(new("منخفض (1-4)", b.LowStockCount.ToString(), b.LowStockCount > 0 ? "warning" : "success"));
            metrics.Add(new("أولوية طلب", b.ReorderItems.Count.ToString(), "accent"));

            if (b.ReorderItems.Count == 0)
            {
                answer = "جميع الأصناف الحالية في وضع مخزون آمن مقارنة بمعدل البيع الفعلي خلال آخر 30 يوماً.";
            }
            else
            {
                var sb = new StringBuilder();
                sb.AppendLine("بناءً على سرعة البيع الفعلية خلال آخر 30 يوماً، هذه أهم الأصناف التي يُنصح بطلبها:");
                foreach (var item in b.ReorderItems.Take(5))
                {
                    var cover = item.DaysOfCover.HasValue ? $"{item.DaysOfCover} يوم" : "نفاد فوري";
                    sb.AppendLine($"• {item.Name}: الرصيد {item.CurrentStock} | يكفي {cover} | يُقترح طلب {item.SuggestedOrderQty} قطعة (≈ {Fmt(item.EstimatedCostUsd)})");
                }
                answer = sb.ToString().Trim();
            }
            followUps = ["أين يتجمّد رأس المال؟", "كيف وضع المصاريف والمشتريات؟", "ما أهم 3 قرارات لليوم؟"];
        }
        else if (ContainsAny(q, "راكد", "مجمّد", "مجمد", "تصفية", "dead", "slow", "كاسد"))
        {
            headline = "تحليل الأصناف الراكدة ورأس المال المجمّد";
            metrics.Add(new("أصناف راكدة", b.DeadStockCount.ToString(), b.DeadStockCount > 0 ? "warning" : "success"));
            metrics.Add(new("قيمة مجمّدة", Fmt(b.DeadStockCapitalUsd), "warning"));

            if (b.DeadStockItems.Count == 0)
            {
                answer = "لا توجد أصناف راكدة متجاوزة 30 يوماً بدون مبيعات وفق السجل الحالي.";
            }
            else
            {
                var sb = new StringBuilder();
                sb.AppendLine("هذه الأصناف لم تسجّل مبيعات خلال آخر 30 يوماً وتُجمّد سيولة المحل:");
                foreach (var d in b.DeadStockItems.Take(5))
                {
                    sb.AppendLine($"• {d.Name} ({d.CategoryName}): {d.CurrentStock} قطعة — تكلفة مجمّدة {Fmt(d.FrozenCapitalUsd)}");
                }
                sb.Append("القرار المقترح: جرّب دمجها في باقات مع الأصناف الرائجة أو خصم تصفية محسوب دون خسارة رأس المال.");
                answer = sb.ToString();
            }
            followUps = ["أي أصناف يجب طلبها الآن؟", "ما أفضل فرص البيع المشترك؟", "توقع المبيعات للأيام القادمة"];
        }
        else if (ContainsAny(q, "دين", "ديون", "ذمم", "مورد", "عملاء", "زبائن", "debt", "تحصيل"))
        {
            headline = "ملخص الذمم والتحصيل المالي";
            metrics.Add(new("لك على العملاء", Fmt(b.TotalCustomerDebtUsd), b.TotalCustomerDebtUsd > 0 ? "accent" : "neutral"));
            metrics.Add(new("عليك للموردين", Fmt(b.TotalSupplierDebtUsd), b.TotalSupplierDebtUsd > 0 ? "warning" : "success"));
            metrics.Add(new("الصافي", Fmt(b.TotalCustomerDebtUsd - b.TotalSupplierDebtUsd), (b.TotalCustomerDebtUsd - b.TotalSupplierDebtUsd) >= 0 ? "success" : "danger"));

            answer = $"عدد حسابات العملاء المدينة: {b.DebtorsCount} بإجمالي {Fmt(b.TotalCustomerDebtUsd)}.\n" +
                     $"عدد الموردين الدائنين: {b.CreditorsCount} بإجمالي {Fmt(b.TotalSupplierDebtUsd)}.\n" +
                     "ملاحظة خصوصية: لا تُرسل أسماء العملاء أو أرقام هواتفهم إلى أي خدمة سحابية خارجية.";
            followUps = ["كيف وضع المصاريف والمشتريات؟", "ما أهم 3 قرارات لليوم؟", "توقع المبيعات للأيام القادمة"];
        }
        else if (ContainsAny(q, "مصروف", "مصاريف", "تكاليف", "نفقات", "expense"))
        {
            headline = "تحليل المصاريف التشغيلية مقابل المشتريات";
            metrics.Add(new("مصاريف 30 يوم", Fmt(b.Last30DaysExpensesUsd), "warning"));
            metrics.Add(new("مشتريات 30 يوم", Fmt(b.Last30DaysPurchasesUsd), "accent"));
            var ratio = b.Last30DaysSalesUsd > 0 ? b.Last30DaysExpensesUsd / b.Last30DaysSalesUsd * 100m : 0m;
            metrics.Add(new("نسبة للمبيعات", $"{ratio:0.#}%", ratio > 20m ? "danger" : "neutral"));

            answer = $"بلغت المصاريف التشغيلية آخر 30 يوماً {Fmt(b.Last30DaysExpensesUsd)} (مقارنة بـ {Fmt(b.Prev30DaysExpensesUsd)} للفترة السابقة).\n" +
                     $"تم فصلها تماماً عن تكاليف مشتريات البضاعة البالغة {Fmt(b.Last30DaysPurchasesUsd)} لعدم تشويه صافي الربح.";
            followUps = ["ما وضع هامش الربح وسعر الصرف؟", "ملخص الديون والسيولة", "ما أهم 3 قرارات لليوم؟"];
        }
        else if (ContainsAny(q, "توقع", "مستقبل", "forecast", "الأيام القادمة", "الشهر القادم"))
        {
            headline = "توقعات المبيعات والأرباح (إحصائي)";
            var f7 = b.Forecasts.FirstOrDefault(f => f.HorizonDays == 7);
            var f30 = b.Forecasts.FirstOrDefault(f => f.HorizonDays == 30);
            if (f7 is { Available: true })
            {
                metrics.Add(new("توقع 7 أيام", Fmt(f7.ProjectedSalesUsd), "accent"));
                metrics.Add(new("ربح متوقع 7 أيام", Fmt(f7.ProjectedProfitUsd), "success"));
            }
            if (f30 is { Available: true })
            {
                metrics.Add(new("توقع 30 يوم", Fmt(f30.ProjectedSalesUsd), "neutral"));
            }

            answer = (f7 is { Available: true })
                ? $"بناءً على {f7.SampleDays} يوم بيع فعلي (بترجيح أحدث الأيام):\n• التوقع لـ 7 أيام: مبيعات {Fmt(f7.ProjectedSalesUsd)} / ربح إجمالي {Fmt(f7.ProjectedProfitUsd)}.\n• " +
                  (f30 is { Available: true } ? $"التوقع لـ 30 يوماً: مبيعات {Fmt(f30.ProjectedSalesUsd)} / ربح إجمالي {Fmt(f30.ProjectedProfitUsd)}." : "يلزم سجل أطول لتقدير 30 يوماً.")
                : "لا توجد بيانات بيع تاريخية كافية (أقل من 5 أيام فعلية) لبناء توقع صادق — لن نخمّن أرقاماً مصطنعة.";
            followUps = ["أي أصناف يجب طلبها الآن؟", "ما أهم 3 قرارات لليوم؟", "توصيات تنظيمية للمحل"];
        }
        else if (ContainsAny(q, "تنظيم", "إداري", "ذروة", "نسخ", "باكب", "موظف", "backup", "org"))
        {
            headline = "التوصيات التنظيمية والإدارية";
            metrics.Add(new("الأصناف المسجلة", b.TotalProducts.ToString(), "accent"));
            metrics.Add(new("يوم الذروة", b.PeakDayOfWeek ?? "غير محدد", "neutral"));
            var backupAge = b.LastBackupAt.HasValue ? $"{(int)(DateTime.Now - b.LastBackupAt.Value).TotalDays} يوم" : "غير مسجّل";
            metrics.Add(new("آخر نسخة", backupAge, b.LastBackupAt.HasValue && (DateTime.Now - b.LastBackupAt.Value).TotalDays < 7 ? "success" : "warning"));

            var sb = new StringBuilder();
            if (b.PeakDayOfWeek != null && b.PeakHour.HasValue)
                sb.AppendLine($"• ذروة النشاط: يوم {b.PeakDayOfWeek} حوالي الساعة {b.PeakHour:00}:00 — خصّص هذا الوقت للبيع السريع وتجهيز الطلبات.");
            sb.AppendLine(b.LastBackupAt.HasValue
                ? $"• النسخ الاحتياطي: آخر نسخة مكتملة قبل {(int)(DateTime.Now - b.LastBackupAt.Value).TotalDays} يوماً."
                : "• النسخ الاحتياطي: لا توجد نسخة احتياطية مكتملة مسجلة — يُنصح بإنشاء نسخة فوراً.");
            if (b.CrossSellPairs.Count > 0)
            {
                var p = b.CrossSellPairs[0];
                sb.Append($"• ترتيب الرفوف والبيع المشترك: «{p.FirstProduct}» و«{p.SecondProduct}» تكررا معاً في {p.CoPurchaseCount} فواتير — ضعهما قريبين من بعض.");
            }
            answer = sb.ToString().Trim();
            followUps = ["ما أهم 3 قرارات لليوم؟", "أي أصناف يجب طلبها الآن؟", "ملخص الديون والسيولة"];
        }
        else
        {
            headline = "الملخص الإداري والتنفيذي اليومي";
            metrics.Add(new("مبيعات اليوم", Fmt(b.TodaySalesUsd), "accent"));
            metrics.Add(new("ربح اليوم", Fmt(b.TodayProfitUsd), "success"));
            metrics.Add(new("فواتير اليوم", b.TodayInvoicesCount.ToString(), "neutral"));
            metrics.Add(new("سعر الصرف", b.ActiveExchangeRate > 0 ? $"{b.ActiveExchangeRate:N0} ل.س" : "—", "accent"));

            var sb = new StringBuilder();
            sb.AppendLine($"اليوم سجّل المحل {b.TodayInvoicesCount} فاتورة بإجمالي {Fmt(b.TodaySalesUsd)} وربح إجمالي {Fmt(b.TodayProfitUsd)}.");
            sb.AppendLine("أهم 3 قرارات موصى بها حالياً:");
            foreach (var d in b.Decisions.Take(3))
            {
                sb.AppendLine($"• {d.Title}: {d.RecommendedAction}");
            }
            if (b.Decisions.Count == 0)
            {
                sb.Append("البيانات الحالية مستقرة ولا توجد تنبيهات حرجة.");
            }
            answer = sb.ToString().Trim();
        }

        return new AdvisorAskResponse(
            Question: question,
            Source: "local_verified",
            Provider: "محرك SQL Server الحتمي",
            Headline: headline,
            Answer: answer,
            Disclaimer: "جميع الأرقام محسوبة مباشرة من قاعدة البيانات دون تخمين أو تعديل مالي.",
            Metrics: metrics,
            SuggestedFollowUps: followUps,
            FallbackNote: null,
            GeneratedAtUtc: DateTime.UtcNow
        );
    }

    private static string BuildAnonymizedPromptContext(AdvisorBriefDto b, string currency)
    {
        var payload = new
        {
            currency,
            activeExchangeRateSypPerUsd = b.ActiveExchangeRate,
            today = new { salesUsd = b.TodaySalesUsd, profitUsd = b.TodayProfitUsd, invoices = b.TodayInvoicesCount },
            last30Days = new
            {
                salesUsd = b.Last30DaysSalesUsd,
                profitUsd = b.Last30DaysProfitUsd,
                prevSalesUsd = b.Prev30DaysSalesUsd,
                operatingExpensesUsd = b.Last30DaysExpensesUsd,
                prevOperatingExpensesUsd = b.Prev30DaysExpensesUsd,
                purchasesUsd = b.Last30DaysPurchasesUsd
            },
            debtsAnonymized = new
            {
                totalCustomerDebtUsd = b.TotalCustomerDebtUsd,
                debtorsCount = b.DebtorsCount,
                totalSupplierDebtUsd = b.TotalSupplierDebtUsd,
                creditorsCount = b.CreditorsCount
            },
            inventory = new
            {
                totalProducts = b.TotalProducts,
                outOfStock = b.OutOfStockCount,
                lowStock = b.LowStockCount,
                deadStockCount = b.DeadStockCount,
                deadStockCapitalUsd = b.DeadStockCapitalUsd,
                topReorder = b.ReorderItems.Take(5).Select(r => new { r.Name, r.CurrentStock, r.AvgDailySold, r.DaysOfCover, r.SuggestedOrderQty }),
                topDeadStock = b.DeadStockItems.Take(5).Select(d => new { d.Name, d.CurrentStock, d.FrozenCapitalUsd })
            },
            crossSellPairs = b.CrossSellPairs.Take(3),
            peakDayOfWeek = b.PeakDayOfWeek,
            peakHour = b.PeakHour,
            forecasts = b.Forecasts
        };
        return JsonSerializer.Serialize(payload, JsonOpts);
    }

    private async Task<string?> CallLlmAsync(AdvisorOptions opts, string question, string jsonContext, CancellationToken ct)
    {
        var systemPrompt =
            "أنت مستشار إداري وتجاري ذكي لمحل تجارة كهربائيات (ElectricalPOS). " +
            "التزم بالقواعد التالية بصرامة:\n" +
            "1. اعتمد حصراً على أرقام الـ JSON المرفقة — لا تخترع أو تخمّن أي رقم غير موجود.\n" +
            "2. إذا كانت البيانات ناقصة فقل بوضوح: (البيانات الحالية غير كافية).\n" +
            "3. افصل دائماً بين الإيراد والربح الإجمالي والمصاريف التشغيلية والمشتريات.\n" +
            "4. أجب بالعربية الفصحى السلسة والعملية في نقاط موجزة ومنظمة (بحد أقصى 6 نقاط)، مع ذكر الرقم والدليل وخطوة تنفيذية واضحة.\n" +
            "5. لا تدّعِ أنك نفّذت أي عملية أو فاتورة أو تعديل سعر — دورك استشاري فقط.";

        var userPrompt = $"بيانات المتجر الموثّقة (مجهولة الهوية بدون أسماء عملاء):\n{jsonContext}\n\nسؤال صاحب المحل:\n{question}";

        using var cts = CancellationTokenSource.CreateLinkedTokenSource(ct);
        cts.CancelAfter(TimeSpan.FromSeconds(opts.TimeoutSeconds));
        var client = httpClientFactory.CreateClient("AdvisorLlm");

        if (opts.Provider == "Gemini")
        {
            var url = $"{opts.BaseUrl}/models/{Uri.EscapeDataString(opts.Model)}:generateContent?key={Uri.EscapeDataString(opts.ApiKey)}";
            var body = new
            {
                system_instruction = new { parts = new[] { new { text = systemPrompt } } },
                contents = new[] { new { role = "user", parts = new[] { new { text = userPrompt } } } },
                generationConfig = new { temperature = 0.2, maxOutputTokens = 550 }
            };
            using var req = new HttpRequestMessage(HttpMethod.Post, url)
            {
                Content = new StringContent(JsonSerializer.Serialize(body, JsonOpts), Encoding.UTF8, "application/json")
            };
            using var res = await client.SendAsync(req, cts.Token);
            if (!res.IsSuccessStatusCode) return null;
            using var doc = JsonDocument.Parse(await res.Content.ReadAsStringAsync(cts.Token));
            if (doc.RootElement.TryGetProperty("candidates", out var cands) && cands.GetArrayLength() > 0)
            {
                var parts = cands[0].GetProperty("content").GetProperty("parts");
                if (parts.GetArrayLength() > 0)
                    return parts[0].GetProperty("text").GetString();
            }
            return null;
        }
        else if (opts.Provider == "Ollama")
        {
            var url = $"{opts.BaseUrl}/api/chat";
            var body = new
            {
                model = opts.Model,
                stream = false,
                options = new { temperature = 0.2 },
                messages = new[]
                {
                    new { role = "system", content = systemPrompt },
                    new { role = "user", content = userPrompt }
                }
            };
            using var req = new HttpRequestMessage(HttpMethod.Post, url)
            {
                Content = new StringContent(JsonSerializer.Serialize(body, JsonOpts), Encoding.UTF8, "application/json")
            };
            using var res = await client.SendAsync(req, cts.Token);
            if (!res.IsSuccessStatusCode) return null;
            using var doc = JsonDocument.Parse(await res.Content.ReadAsStringAsync(cts.Token));
            return doc.RootElement.TryGetProperty("message", out var msg) && msg.TryGetProperty("content", out var content)
                ? content.GetString()
                : null;
        }
        else
        {
            // OpenAI-compatible (Groq / OpenRouter / Mistral / Custom)
            var url = $"{opts.BaseUrl}/chat/completions";
            var body = new
            {
                model = opts.Model,
                temperature = 0.2,
                max_tokens = 550,
                messages = new[]
                {
                    new { role = "system", content = systemPrompt },
                    new { role = "user", content = userPrompt }
                }
            };
            using var req = new HttpRequestMessage(HttpMethod.Post, url)
            {
                Content = new StringContent(JsonSerializer.Serialize(body, JsonOpts), Encoding.UTF8, "application/json")
            };
            if (!string.IsNullOrWhiteSpace(opts.ApiKey))
            {
                req.Headers.Authorization = new AuthenticationHeaderValue("Bearer", opts.ApiKey);
            }
            using var res = await client.SendAsync(req, cts.Token);
            if (!res.IsSuccessStatusCode) return null;
            using var doc = JsonDocument.Parse(await res.Content.ReadAsStringAsync(cts.Token));
            if (doc.RootElement.TryGetProperty("choices", out var choices) && choices.GetArrayLength() > 0)
            {
                return choices[0].GetProperty("message").GetProperty("content").GetString();
            }
            return null;
        }
    }

    private static string FormatMoney(decimal usd, string currency, decimal rate)
    {
        if (string.Equals(currency, "SYP", StringComparison.OrdinalIgnoreCase) && rate > 0m)
        {
            var syp = Math.Round(usd * rate, 0);
            return $"{syp:N0} ل.س";
        }
        return $"${usd:N2}";
    }

    private static bool ContainsAny(string text, params string[] terms) =>
        terms.Any(t => text.Contains(t, StringComparison.OrdinalIgnoreCase));

    private static bool IsLlmReady(AdvisorOptions opts) => opts.Provider switch
    {
        "Local" => false,
        "Ollama" => !string.IsNullOrWhiteSpace(opts.BaseUrl) && !string.IsNullOrWhiteSpace(opts.Model),
        _ => !string.IsNullOrWhiteSpace(opts.ApiKey) && !string.IsNullOrWhiteSpace(opts.BaseUrl) && !string.IsNullOrWhiteSpace(opts.Model)
    };

    private static string NormalizeProvider(string raw) => raw.Trim().ToLowerInvariant() switch
    {
        "ollama" => "Ollama",
        "gemini" => "Gemini",
        "openai" or "groq" or "openrouter" or "openai-compatible" => "OpenAI",
        _ => "Local"
    };

    private static string DefaultBaseUrlFor(string provider) => NormalizeProvider(provider) switch
    {
        "Ollama" => "http://127.0.0.1:11434",
        "Gemini" => "https://generativelanguage.googleapis.com/v1beta",
        "OpenAI" => "https://api.groq.com/openai/v1",
        _ => string.Empty
    };

    private static string DefaultModelFor(string provider) => NormalizeProvider(provider) switch
    {
        "Ollama" => "qwen2.5:3b",
        "Gemini" => "gemini-2.0-flash",
        "OpenAI" => "llama-3.1-8b-instant",
        _ => string.Empty
    };

    private static string FirstNonEmpty(params string?[] candidates) =>
        candidates.FirstOrDefault(s => !string.IsNullOrWhiteSpace(s))?.Trim() ?? string.Empty;

    private static int GetDailyUsage()
    {
        lock (QuotaLock)
        {
            var today = DateOnly.FromDateTime(DateTime.UtcNow);
            if (_quotaDay != today)
            {
                _quotaDay = today;
                _dailyRequestsUsed = 0;
            }
            return _dailyRequestsUsed;
        }
    }

    private static bool TryConsumeDailyQuota(int dailyLimit)
    {
        lock (QuotaLock)
        {
            var today = DateOnly.FromDateTime(DateTime.UtcNow);
            if (_quotaDay != today)
            {
                _quotaDay = today;
                _dailyRequestsUsed = 0;
            }
            if (_dailyRequestsUsed >= dailyLimit) return false;
            _dailyRequestsUsed++;
            return true;
        }
    }
}

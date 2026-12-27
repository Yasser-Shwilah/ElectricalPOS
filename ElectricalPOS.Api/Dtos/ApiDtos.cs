namespace ElectricalPOS.Api.Dtos;

public record LoginRequest(string Username, string Password);
public record UserDto(int Id, string Username, string FullName, string Role);
public record LoginResponse(string Token, DateTime ExpiresAt, UserDto User);

public record CategoryDto(int Id, string Name, int ProductCount);

public record ProductDto(
    int Id,
    string Name,
    int CategoryId,
    string CategoryName,
    decimal PurchasePrice,
    decimal SalePrice,
    string? ModelNumber,
    int Quantity,
    DateTime? LastSaleDate);

public record AdjustStockRequest(int ProductId, int NewQuantity, string? Reason);

public record CreateSaleItemRequest(int ProductId, int Quantity, decimal UnitPrice);
public record CreateSaleRequest(
    List<CreateSaleItemRequest> Items,
    decimal Discount,
    string InvoiceCurrency,
    string? CustomerName,
    string? CustomerPhone,
    string? Notes);

public record SaleItemDto(int ProductId, string ProductName, int Quantity, decimal UnitPrice, decimal TotalPrice);
public record SaleSummaryDto(
    int Id,
    string InvoiceNumber,
    DateTime Date,
    decimal TotalAmount,
    decimal Discount,
    decimal Profit,
    string InvoiceCurrency,
    decimal? ExchangeRateAtSale,
    decimal? OriginalSYPTotal,
    string? CustomerName,
    string? CustomerPhone,
    int ItemsCount,
    List<SaleItemDto> Items);

public record ExchangeRateDto(int Id, decimal USDToSYP, DateTime EffectiveAt, bool IsActive, string? CreatedBy);
public record SetExchangeRateRequest(decimal Rate);

public record CashTransactionDto(int Id, DateTime Date, string Type, decimal Amount, string Currency, decimal OriginalAmount, string Description);
public record CreateCashTransactionRequest(string Type, decimal Amount, string Currency, string Description);

public record PartnerDto(int Id, string Name, string ContactInfo, decimal TotalDebt);

public record DayPointDto(string DayName, decimal Sales, decimal Profit);
public record MonthPointDto(string MonthName, decimal Sales, decimal Profit);
public record NameValueDto(string Name, decimal Value);
public record ProductQtyDto(string Name, int Quantity);

public record DashboardSummaryDto(
    decimal TodaySales,
    decimal TodayProfit,
    int TodaySalesCount,
    decimal WeekSales,
    decimal WeekProfit,
    decimal MonthSales,
    decimal MonthProfit,
    decimal MonthExpenses,
    int TotalProducts,
    int TotalCustomers,
    int LowStockCount,
    int OutOfStockCount,
    decimal ActiveExchangeRate);

public record DashboardDto(
    int SelectedYear,
    List<int> AvailableYears,
    DashboardSummaryDto Summary,
    List<DayPointDto> Last7DaysSales,
    List<MonthPointDto> MonthlySales,
    List<NameValueDto> CategorySales,
    List<NameValueDto> ProfitByCategory,
    List<ProductQtyDto> TopSellingProducts,
    List<NameValueDto> TopProfitableProducts,
    List<NameValueDto> InventoryByCategory);

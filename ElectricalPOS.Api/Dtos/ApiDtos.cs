namespace ElectricalPOS.Api.Dtos;

public record LoginRequest(string Username, string Password);
public record UserDto(int Id, string Username, string FullName, string Role);
public record LoginResponse(string Token, DateTime ExpiresAt, UserDto User);
public record CreateUserRequest(string Username, string Password, string FullName, string Role);
public record UpdateUserRequest(string FullName, string Role);
public record ResetPasswordRequest(string NewPassword);

public record CategoryDto(int Id, string Name, int ProductCount);
public record UpsertCategoryRequest(string Name);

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

public record UpsertProductRequest(
    string Name,
    int CategoryId,
    decimal PurchasePrice,
    decimal SalePrice,
    string? ModelNumber,
    int Quantity);

public record AdjustStockRequest(int ProductId, int NewQuantity, string? Reason);
public record StockMovementDto(
    int Id,
    int ProductId,
    string ProductName,
    string MovementType,
    int Quantity,
    DateTime Date,
    string RelatedDocument);

public record CreateSaleItemRequest(int ProductId, int Quantity, decimal UnitPrice, decimal DiscountAmount = 0m);
public record CreateSaleRequest(
    List<CreateSaleItemRequest> Items,
    decimal Discount,
    string InvoiceCurrency,
    string? CustomerName,
    string? CustomerPhone,
    string? Notes,
    decimal? ExpectedExchangeRate = null);

public record SaleItemDto(
    int ProductId,
    string ProductName,
    int Quantity,
    decimal UnitPrice,
    decimal TotalPrice,
    decimal DiscountAmount = 0m,
    decimal? OriginalSYPUnitPrice = null,
    decimal? OriginalSYPTotalPrice = null,
    decimal? OriginalSYPDiscountAmount = null);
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

public record CustomerPaymentDto(
    int Id,
    int SaleId,
    decimal OriginalAmount,
    string PaymentCurrency,
    decimal ExchangeRateAtPayment,
    decimal AmountInUSD,
    DateTime PaymentDate,
    string? PaymentMethod,
    string? AccountantName);

public record RecordCustomerPaymentRequest(
    decimal Amount,
    string Currency,
    string? PaymentMethod);

public record PurchaseItemDto(int ProductId, string ProductName, int Quantity, decimal UnitPrice, decimal TotalPrice);
public record PurchaseDto(
    int Id,
    DateTime Date,
    int SupplierId,
    string SupplierName,
    decimal TotalAmount,
    decimal PaidAmount,
    decimal Debt,
    bool IsPaid,
    int ItemsCount,
    List<PurchaseItemDto> Items);

public record CreatePurchaseItemRequest(int ProductId, int Quantity, decimal UnitPrice);
public record CreatePurchaseRequest(
    int SupplierId,
    List<CreatePurchaseItemRequest> Items,
    decimal PaidAmount);

public record PayPurchaseDebtRequest(decimal Amount, string Currency, string? Notes);

public record ExchangeRateDto(int Id, decimal USDToSYP, DateTime EffectiveAt, bool IsActive, string? CreatedBy);
public record SetExchangeRateRequest(decimal Rate);

public record CashTransactionDto(
    int Id,
    DateTime Date,
    string Type,
    decimal Amount,
    string Currency,
    decimal OriginalAmount,
    string Description,
    string? ExpenseCategory = null,
    string? PaidTo = null,
    string? ReferenceNumber = null,
    string? RecordedByName = null,
    decimal? ExchangeRateAtTransaction = null);
public record CreateCashTransactionRequest(string Type, decimal Amount, string Currency, string Description);
public record UpdateCashTransactionRequest(string Type, decimal Amount, string Currency, string Description);

public record ShopExpenseDto(
    int Id,
    DateTime Date,
    decimal AmountUsd,
    decimal OriginalAmount,
    string Currency,
    decimal? ExchangeRateAtTransaction,
    string ExpenseCategory,
    string Description,
    string? PaidTo,
    string? ReferenceNumber,
    string? RecordedByName);

public record CreateShopExpenseRequest(
    decimal Amount,
    string Currency,
    string Category,
    string Description,
    string? PaidTo,
    string? ReferenceNumber,
    DateTime? ExpenseDate);

public record ShopExpensesSummaryDto(
    decimal CurrentBalanceUsd,
    decimal TodayExpensesUsd,
    decimal TodayExpensesSyp,
    decimal MonthExpensesUsd,
    decimal MonthExpensesSyp,
    decimal FilteredExpensesUsd,
    decimal FilteredExpensesSyp,
    decimal ActiveExchangeRate,
    int FilteredCount);

public record PartnerDto(int Id, string Name, string ContactInfo, decimal TotalDebt);
public record UpsertPartnerRequest(string Name, string ContactInfo, decimal TotalDebt);
public record RecordDebtPaymentRequest(decimal Amount, string Currency, string? Notes);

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

public record ReportSummaryDto(
    DateTime FromDate,
    DateTime ToDate,
    int InvoicesCount,
    int PurchasesCount,
    decimal TotalSales,
    decimal TotalDiscount,
    decimal TotalProfit,
    decimal TotalPurchases,
    decimal TotalExpenses,
    decimal TotalOtherIncome,
    decimal NetCashFlow,
    decimal MarginPercent,
    decimal TotalCustomerDebt,
    decimal TotalSupplierDebt,
    List<ProductQtyDto> TopSellingProducts,
    List<NameValueDto> CategorySales);

public record BackupDto(
    int Id,
    string FileName,
    string FilePath,
    long FileSize,
    string BackupType,
    string Status,
    string? Description,
    DateTime CreatedAt,
    string? CreatedBy,
    string? ErrorMessage);

public record CreateBackupRequest(string? Description);

using Microsoft.EntityFrameworkCore;
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace ElectricalPOS.Api.Data;

[Table("Users")]
public class UserEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(100)] public string Username { get; set; } = string.Empty;
    [Required, MaxLength(256)] public string Password { get; set; } = string.Empty;
    [Required, MaxLength(50)] public string Role { get; set; } = string.Empty;
    [MaxLength(200)] public string? FullName { get; set; }
}

[Table("Categories")]
public class CategoryEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(100)] public string Name { get; set; } = string.Empty;
    public ICollection<ProductEntity> Products { get; set; } = new List<ProductEntity>();
}

[Table("Products")]
public class ProductEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(200)] public string Name { get; set; } = string.Empty;
    public int CategoryId { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal PurchasePrice { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal SalePrice { get; set; }
    [MaxLength(100)] public string? ModelNumber { get; set; }
    public int Quantity { get; set; }
    public DateTime CreatedAt { get; set; } = DateTime.Now;
    public DateTime? LastSaleDate { get; set; }
    [ForeignKey(nameof(CategoryId))] public CategoryEntity Category { get; set; } = null!;
}

[Table("Sales")]
public class SaleEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(50)] public string InvoiceNumber { get; set; } = string.Empty;
    public DateTime Date { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal TotalAmount { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal Discount { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal Profit { get; set; }
    public int AccountantId { get; set; }
    public int? CustomerId { get; set; }
    [MaxLength(200)] public string? CustomerName { get; set; }
    [MaxLength(50)] public string? CustomerPhone { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal PreviousBalance { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal CurrentBalance { get; set; }
    [MaxLength(500)] public string? Notes { get; set; }
    [MaxLength(3)] public string InvoiceCurrency { get; set; } = "USD";
    [Column(TypeName = "decimal(18,6)")] public decimal? ExchangeRateAtSale { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal? OriginalSYPTotal { get; set; }
    [ForeignKey(nameof(AccountantId))] public UserEntity Accountant { get; set; } = null!;
    public ICollection<SaleItemEntity> SaleItems { get; set; } = new List<SaleItemEntity>();
}

[Table("SaleItems")]
public class SaleItemEntity
{
    [Key] public int Id { get; set; }
    public int SaleId { get; set; }
    public int ProductId { get; set; }
    public int Quantity { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal UnitPrice { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal TotalPrice { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal DiscountAmount { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal? OriginalSYPUnitPrice { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal? OriginalSYPTotalPrice { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal? OriginalSYPDiscountAmount { get; set; }
    [ForeignKey(nameof(SaleId))] public SaleEntity Sale { get; set; } = null!;
    [ForeignKey(nameof(ProductId))] public ProductEntity Product { get; set; } = null!;
}

[Table("Customers")]
public class CustomerEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(200)] public string Name { get; set; } = string.Empty;
    [MaxLength(500)] public string ContactInfo { get; set; } = string.Empty;
    [Column(TypeName = "decimal(18,2)")] public decimal TotalDebt { get; set; }
}

[Table("Suppliers")]
public class SupplierEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(200)] public string Name { get; set; } = string.Empty;
    [MaxLength(500)] public string ContactInfo { get; set; } = string.Empty;
    [Column(TypeName = "decimal(18,2)")] public decimal TotalDebt { get; set; }
}

[Table("StockMovements")]
public class StockMovementEntity
{
    [Key] public int Id { get; set; }
    public int ProductId { get; set; }
    [Required, MaxLength(50)] public string MovementType { get; set; } = string.Empty;
    public int Quantity { get; set; }
    public DateTime Date { get; set; }
    [MaxLength(200)] public string RelatedDocument { get; set; } = string.Empty;
}

public static class CashTransactionTypes
{
    public const string IncomeEn = "Income";
    public const string ExpenseEn = "Expense";
    public const string IncomeAr = "إيراد";
    public const string ExpenseAr = "مصروف";

    public static bool IsIncome(string? type) =>
        string.Equals(type, IncomeEn, StringComparison.OrdinalIgnoreCase) ||
        string.Equals(type, IncomeAr, StringComparison.OrdinalIgnoreCase);

    public static bool IsExpense(string? type) =>
        string.Equals(type, ExpenseEn, StringComparison.OrdinalIgnoreCase) ||
        string.Equals(type, ExpenseAr, StringComparison.OrdinalIgnoreCase);
}

[Table("CashTransactions")]
public class CashTransactionEntity
{
    [Key] public int Id { get; set; }
    public DateTime Date { get; set; }
    [Required, MaxLength(50)] public string Type { get; set; } = string.Empty;
    [Column(TypeName = "decimal(18,2)")] public decimal Amount { get; set; }
    [MaxLength(500)] public string Description { get; set; } = string.Empty;
    [MaxLength(3)] public string Currency { get; set; } = "USD";
    [Column(TypeName = "decimal(18,2)")] public decimal OriginalAmount { get; set; }
    [Column(TypeName = "decimal(18,6)")] public decimal? ExchangeRateAtTransaction { get; set; }
    [MaxLength(100)] public string? ExpenseCategory { get; set; }
    [MaxLength(200)] public string? PaidTo { get; set; }
    [MaxLength(100)] public string? ReferenceNumber { get; set; }
    public int? RecordedByUserId { get; set; }
    [ForeignKey(nameof(RecordedByUserId))] public UserEntity? RecordedBy { get; set; }
}

[Table("ExchangeRates")]
public class ExchangeRateEntity
{
    [Key] public int Id { get; set; }
    [Column(TypeName = "decimal(18,6)")] public decimal USDToSYP { get; set; }
    public DateTime EffectiveAt { get; set; }
    public DateTime CreatedAt { get; set; } = DateTime.Now;
    public int CreatedByUserId { get; set; }
    [ForeignKey(nameof(CreatedByUserId))] public UserEntity? CreatedBy { get; set; }
    public bool IsActive { get; set; }
}

[Table("Purchases")]
public class PurchaseEntity
{
    [Key] public int Id { get; set; }
    [Column("PurchaseDate")] public DateTime Date { get; set; }
    public int SupplierId { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal TotalAmount { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal PaidAmount { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal Debt { get; set; }
    public bool? IsPaid { get; set; }
    [ForeignKey(nameof(SupplierId))] public SupplierEntity Supplier { get; set; } = null!;
    public ICollection<PurchaseItemEntity> PurchaseItems { get; set; } = new List<PurchaseItemEntity>();
}

[Table("PurchaseItems")]
public class PurchaseItemEntity
{
    [Key] public int Id { get; set; }
    public int PurchaseId { get; set; }
    public int ProductId { get; set; }
    public int Quantity { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal UnitPrice { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal TotalPrice { get; set; }
    [ForeignKey(nameof(PurchaseId))] public PurchaseEntity Purchase { get; set; } = null!;
    [ForeignKey(nameof(ProductId))] public ProductEntity Product { get; set; } = null!;
}

[Table("CustomerPayments")]
public class CustomerPaymentEntity
{
    [Key] public int Id { get; set; }
    public int SaleId { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal OriginalAmount { get; set; }
    [Required, MaxLength(3)] public string PaymentCurrency { get; set; } = "USD";
    [Column(TypeName = "decimal(18,6)")] public decimal ExchangeRateAtPayment { get; set; }
    [Column(TypeName = "decimal(18,2)")] public decimal AmountInUSD { get; set; }
    public DateTime PaymentDate { get; set; } = DateTime.Now;
    public int AccountantId { get; set; }
    [MaxLength(100)] public string? PaymentMethod { get; set; }
    [ForeignKey(nameof(SaleId))] public SaleEntity Sale { get; set; } = null!;
    [ForeignKey(nameof(AccountantId))] public UserEntity Accountant { get; set; } = null!;
}

[Table("Backups")]
public class BackupEntity
{
    [Key] public int Id { get; set; }
    [Required, MaxLength(500)] public string FilePath { get; set; } = string.Empty;
    [Required, MaxLength(200)] public string FileName { get; set; } = string.Empty;
    public long FileSize { get; set; }
    [Required, MaxLength(50)] public string BackupType { get; set; } = "Manual";
    [Required, MaxLength(50)] public string Status { get; set; } = "Completed";
    [MaxLength(1000)] public string? Description { get; set; }
    public DateTime CreatedAt { get; set; } = DateTime.Now;
    [MaxLength(200)] public string? CreatedBy { get; set; }
    [MaxLength(500)] public string? ErrorMessage { get; set; }
    public DateTime? ExpiresAt { get; set; }
    [MaxLength(50)] public string? CompressionType { get; set; }
    public bool IsEncrypted { get; set; }
}

public class PosDbContext(DbContextOptions<PosDbContext> options) : DbContext(options)
{
    public DbSet<UserEntity> Users => Set<UserEntity>();
    public DbSet<CategoryEntity> Categories => Set<CategoryEntity>();
    public DbSet<ProductEntity> Products => Set<ProductEntity>();
    public DbSet<SaleEntity> Sales => Set<SaleEntity>();
    public DbSet<SaleItemEntity> SaleItems => Set<SaleItemEntity>();
    public DbSet<CustomerEntity> Customers => Set<CustomerEntity>();
    public DbSet<SupplierEntity> Suppliers => Set<SupplierEntity>();
    public DbSet<StockMovementEntity> StockMovements => Set<StockMovementEntity>();
    public DbSet<CashTransactionEntity> CashTransactions => Set<CashTransactionEntity>();
    public DbSet<ExchangeRateEntity> ExchangeRates => Set<ExchangeRateEntity>();
    public DbSet<PurchaseEntity> Purchases => Set<PurchaseEntity>();
    public DbSet<PurchaseItemEntity> PurchaseItems => Set<PurchaseItemEntity>();
    public DbSet<CustomerPaymentEntity> CustomerPayments => Set<CustomerPaymentEntity>();
    public DbSet<BackupEntity> Backups => Set<BackupEntity>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);
        modelBuilder.Entity<SaleItemEntity>()
            .HasOne(i => i.Sale).WithMany(s => s.SaleItems).HasForeignKey(i => i.SaleId).OnDelete(DeleteBehavior.Cascade);
        modelBuilder.Entity<SaleItemEntity>()
            .HasOne(i => i.Product).WithMany().HasForeignKey(i => i.ProductId).OnDelete(DeleteBehavior.Restrict);
        modelBuilder.Entity<ProductEntity>()
            .HasOne(p => p.Category).WithMany(c => c.Products).HasForeignKey(p => p.CategoryId).OnDelete(DeleteBehavior.Restrict);
        modelBuilder.Entity<SaleEntity>()
            .HasOne(s => s.Accountant).WithMany().HasForeignKey(s => s.AccountantId).OnDelete(DeleteBehavior.Restrict);
        modelBuilder.Entity<PurchaseItemEntity>()
            .HasOne(i => i.Purchase).WithMany(p => p.PurchaseItems).HasForeignKey(i => i.PurchaseId).OnDelete(DeleteBehavior.Cascade);
        modelBuilder.Entity<PurchaseItemEntity>()
            .HasOne(i => i.Product).WithMany().HasForeignKey(i => i.ProductId).OnDelete(DeleteBehavior.Restrict);
        modelBuilder.Entity<PurchaseEntity>()
            .HasOne(p => p.Supplier).WithMany().HasForeignKey(p => p.SupplierId).OnDelete(DeleteBehavior.Restrict);
        modelBuilder.Entity<CustomerPaymentEntity>()
            .HasOne(p => p.Sale).WithMany().HasForeignKey(p => p.SaleId).OnDelete(DeleteBehavior.Cascade);
        modelBuilder.Entity<CustomerPaymentEntity>()
            .HasOne(p => p.Accountant).WithMany().HasForeignKey(p => p.AccountantId).OnDelete(DeleteBehavior.Restrict);
        modelBuilder.Entity<CashTransactionEntity>()
            .HasOne(ct => ct.RecordedBy).WithMany().HasForeignKey(ct => ct.RecordedByUserId).OnDelete(DeleteBehavior.SetNull);
    }
}

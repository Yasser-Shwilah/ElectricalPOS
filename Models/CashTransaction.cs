using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace ElectricalPOS.Models
{
    public class CashTransaction
    {
        [Key]
        public int Id { get; set; }

        [Required]
        public DateTime Date { get; set; }

        [Required]
        [MaxLength(50)]
        public string Type { get; set; } = string.Empty; // Income or Expense

        [Required]
        [Column(TypeName = "decimal(18,2)")]
        public decimal Amount { get; set; }

        [MaxLength(500)]
        public string Description { get; set; } = string.Empty;

        [Required]
        [MaxLength(3)]
        public string Currency { get; set; } = "USD";

        [Column(TypeName = "decimal(18,2)")]
        public decimal OriginalAmount { get; set; }

        [Column(TypeName = "decimal(18,6)")]
        public decimal? ExchangeRateAtTransaction { get; set; }

        [NotMapped]
        public decimal DisplayAmount { get; set; }

        [MaxLength(100)]
        public string? ExpenseCategory { get; set;}

        [MaxLength(200)]
        public string? PaidTo { get; set; }

        [MaxLength(100)]
        public string? ReferenceNumber { get; set; }

        public int? RecordedByUserId { get; set; }

        [ForeignKey(nameof(RecordedByUserId))]
        public virtual User? RecordedBy { get; set; }
    }
}

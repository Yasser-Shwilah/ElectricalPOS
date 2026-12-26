using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace ElectricalPOS.Models
{
    public class CustomerPayment
    {
        [Key]
        public int Id { get; set; }

        [Required]
        public int SaleId { get; set; }

        [ForeignKey(nameof(SaleId))]
        public virtual Sale Sale { get; set; } = null!;

        [Column(TypeName = "decimal(18,2)")]
        public decimal OriginalAmount { get; set; }

        [Required]
        [MaxLength(3)]
        public string PaymentCurrency { get; set; } = "USD";

        [Column(TypeName = "decimal(18,6)")]
        public decimal ExchangeRateAtPayment { get; set; }

        [Column(TypeName = "decimal(18,2)")]
        public decimal AmountInUSD { get; set; }

        public DateTime PaymentDate { get; set; } = DateTime.Now;

        [Required]
        public int AccountantId { get; set; }

        [ForeignKey(nameof(AccountantId))]
        public virtual User Accountant { get; set; } = null!;

        [MaxLength(100)]
        public string? PaymentMethod { get; set; }
    }
}

using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace ElectricalPOS.Models
{
    public class ExchangeRate
    {
        [Key]
        public int Id { get; set; }

        [Column(TypeName = "decimal(18,6)")]
        public decimal USDToSYP { get; set; }

        public DateTime EffectiveAt { get; set; }

        public DateTime CreatedAt { get; set; } = DateTime.Now;

        [Required]
        public int CreatedByUserId { get; set; }

        [ForeignKey(nameof(CreatedByUserId))]
        public virtual User? CreatedBy { get; set; }

        public bool IsActive { get; set; }
    }
}

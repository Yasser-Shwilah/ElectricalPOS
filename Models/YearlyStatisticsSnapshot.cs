using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace ElectricalPOS.Models
{
    public class YearlyStatisticsSnapshot
    {
        [Key]
        public int Id { get; set; }

        public int Year { get; set; }

        [Required]
        [Column(TypeName = "nvarchar(max)")]
        public string DataJson { get; set; } = "{}";

        public DateTime CreatedAt { get; set; } = DateTime.Now;

        public DateTime UpdatedAt { get; set; } = DateTime.Now;
    }
}

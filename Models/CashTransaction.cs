using System.ComponentModel;
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace ElectricalPOS.Models
{
    public class CashTransaction : INotifyPropertyChanged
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

        private string _displayAmountText = string.Empty;
        private string _displayNumber = string.Empty;

        [NotMapped]
        public string DisplayAmountText
        {
            get => _displayAmountText;
            set => SetProperty(ref _displayAmountText, value);
        }

        [NotMapped]
        public string DisplayNumber
        {
            get => _displayNumber;
            set => SetProperty(ref _displayNumber, value);
        }

        public event PropertyChangedEventHandler? PropertyChanged;

        private void SetProperty<T>(ref T field, T value, [System.Runtime.CompilerServices.CallerMemberName] string? propertyName = null)
        {
            if (!EqualityComparer<T>.Default.Equals(field, value))
            {
                field = value;
                PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(propertyName));
            }
        }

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

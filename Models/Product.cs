using System.ComponentModel;
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;
using System.Runtime.CompilerServices;

namespace ElectricalPOS.Models
{
    public class Product : INotifyPropertyChanged
    {
        [Key]
        public int Id { get; set; }

        [Required]
        [MaxLength(200)]
        [Column(TypeName = "nvarchar(200)")]  // Explicit NVARCHAR for Arabic support
        public string Name { get; set; } = string.Empty;

        [Required]
        public int CategoryId { get; set; }

        [Required]
        [Column(TypeName = "decimal(18,2)")]
        public decimal PurchasePrice { get; set; }

        [Required]
        [Column(TypeName = "decimal(18,2)")]
        public decimal SalePrice { get; set; }

        private string _displayPurchasePrice = string.Empty;
        private string _displaySalePrice = string.Empty;

        [NotMapped]
        public string DisplayPurchasePrice
        {
            get => _displayPurchasePrice;
            set => SetProperty(ref _displayPurchasePrice, value);
        }

        [NotMapped]
        public string DisplaySalePrice
        {
            get => _displaySalePrice;
            set => SetProperty(ref _displaySalePrice, value);
        }

        public event PropertyChangedEventHandler? PropertyChanged;

        private void SetProperty<T>(ref T field, T value, [CallerMemberName] string? propertyName = null)
        {
            if (!EqualityComparer<T>.Default.Equals(field, value))
            {
                field = value;
                PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(propertyName));
            }
        }

        // Optional Model Number
        [MaxLength(100)]
        [Column(TypeName = "nvarchar(100)")]
        public string? ModelNumber { get; set; }

        [Required]
        public int Quantity { get; set; }

        // Created date for tracking dead stock
        public DateTime CreatedAt { get; set; } = DateTime.Now;

        // Last sale date for tracking dead stock
        public DateTime? LastSaleDate { get; set; }

        // Navigation properties
        [ForeignKey("CategoryId")]
        public virtual Category Category { get; set; } = null!;

        public virtual ICollection<SaleItem> SaleItems { get; set; } = new List<SaleItem>();
        public virtual ICollection<PurchaseItem> PurchaseItems { get; set; } = new List<PurchaseItem>();
        public virtual ICollection<StockMovement> StockMovements { get; set; } = new List<StockMovement>();
    }
}

using ElectricalPOS.Models;
using ElectricalPOS.ViewModels;
using System.Windows.Controls;

namespace ElectricalPOS.Views
{
    public partial class ShopExpensesView : UserControl
    {
        public ShopExpensesView(User currentUser)
        {
            InitializeComponent();
            DataContext = new ShopExpensesViewModel(currentUser);
        }
    }
}

using ElectricalPOS.Models;
using ElectricalPOS.ViewModels;
using System.Windows.Controls;

namespace ElectricalPOS.Views
{
    public partial class ExchangeRateManagementView : UserControl
    {
        public ExchangeRateManagementView(User currentUser)
        {
            InitializeComponent();
            DataContext = new ExchangeRateViewModel(currentUser);
        }
    }
}

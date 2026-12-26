using ElectricalPOS.Models;
using ElectricalPOS.ViewModels;
using System.Windows.Controls;

namespace ElectricalPOS.Views
{
    public partial class InvoicesView : UserControl
    {
        public InvoicesView(User? currentUser = null)
        {
            InitializeComponent();
            DataContext = new InvoicesViewModel(currentUser);
        }
    }
}

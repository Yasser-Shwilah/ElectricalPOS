using ElectricalPOS.Utilities;
using ElectricalPOS.ViewModels;
using System.Windows.Controls;

namespace ElectricalPOS.Views
{
    public partial class BackupManagementView : UserControl
    {
        public BackupManagementView()
        {
            InitializeComponent();
            DataContext = new BackupViewModel();
            Loaded += (_, _) => MotionHelper.AnimateStaggeredChildren(StatsCardsGrid, 60, 280);
        }
    }
}

using ElectricalPOS.Utilities;
using System.Windows.Controls;

namespace ElectricalPOS.Views
{
    public partial class ReportsView : UserControl
    {
        public ReportsView()
        {
            InitializeComponent();
            Loaded += (_, _) => MotionHelper.AnimateStaggeredChildren(KpiGrid, 50, 280);
        }
    }
}

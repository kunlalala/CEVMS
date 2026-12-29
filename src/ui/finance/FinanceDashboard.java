package ui.finance;

import ui.common.BaseDashboard;

/**
 * Main window for the Finance Officer role.
 */
public class FinanceDashboard extends BaseDashboard {

    // Finance only tab
    public FinanceDashboard() {
        super();
        addTab("Fee Management", new FeeManagementPanel());
        addTab("Payment Review", new PaymentReviewPanel());
        addTab("Refunds", new RefundPanel());
        addTab("Financial Summary", new FinancialSummaryPanel());
    }
}

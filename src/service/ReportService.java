package service;

import exception.CEVMSException;

import java.util.List;

/**
 * Event status summary, attendance trends, venue utilisation, financial summaries.
 * Currently implements the Finance Officer financial summary report (Reportable).
 */
public class ReportService implements Reportable {

    private final PaymentService paymentService;

    public ReportService(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Override
    public String getReportTitle() {
        return "Financial Summary by Event";
    }

    @Override
    public String[] getColumnHeaders() {
        return PaymentService.FINANCIAL_SUMMARY_HEADERS.clone(); // Return a copy so callers cannot modify the shared constant array
    }

    @Override
    public List<String[]> generateRows() throws CEVMSException {
        return paymentService.generateFinancialSummaryRows();
    }
}

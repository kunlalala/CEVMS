package ui.finance;

import exception.CEVMSException;
import model.enums.PaymentStatus;
import service.PaymentService;
import service.ServiceFactory;
import ui.common.DetailField;
import ui.common.DetailTablePanel;
import ui.common.UIHelper;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * PaymentReviewPanel: Finance Officer verifies or rejects PENDING payments (R6)
 * using the shared table + details panel. Remarks can be edited in details.
 */
public class PaymentReviewPanel extends JPanel {

    private final PaymentService paymentService = ServiceFactory.getInstance().getPaymentService();
    private final DetailTablePanel tablePanel;

    public PaymentReviewPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        tablePanel = new DetailTablePanel(
                "Payment Submissions (click a row to view details, edit remarks, verify or reject)",
                PaymentService.PAYMENT_REVIEW_HEADERS,
                new String[]{"ALL", "PENDING", "VERIFIED", "REJECTED", "REFUNDED"},
                "Status:",
                filter -> paymentService.getPaymentReviewRows(filter));
        tablePanel.setDetailLoader(this::loadDetails);
        tablePanel.setSaveHandler(this::saveRemarks);

        tablePanel.addDetailAction("Verify",
                paymentId -> paymentService.getPaymentStatusForFinance(paymentId) == PaymentStatus.PENDING,
                paymentId -> {
                    if (!UIHelper.confirm(this, "Verify payment " + paymentId + "?")) {
                        return;
                    }
                    paymentService.verifyPayment(paymentId, tablePanel.getDetailValue("remarks"));
                    UIHelper.showInfo(this, "Payment verified.");
                    tablePanel.refreshData();
                });
        tablePanel.addDetailAction("Reject",
                paymentId -> paymentService.getPaymentStatusForFinance(paymentId) == PaymentStatus.PENDING,
                paymentId -> {
                    paymentService.rejectPayment(paymentId, tablePanel.getDetailValue("remarks"));
                    UIHelper.showInfo(this, "Payment rejected.");
                    tablePanel.refreshData();
                });

        add(tablePanel, BorderLayout.CENTER);
        tablePanel.refreshData();
    }

    private List<DetailField> loadDetails(String paymentId) throws Exception {
        String[] row = findRow(paymentId);
        List<DetailField> fields = new ArrayList<>();
        if (row == null) {
            return fields;
        }
        fields.add(DetailField.readOnly("paymentId", "Payment ID", row[0]));
        fields.add(DetailField.readOnly("registrationId", "Registration ID", row[1]));
        fields.add(DetailField.readOnly("eventId", "Event ID", row[2]));
        fields.add(DetailField.readOnly("eventTitle", "Event Title", row[3]));
        fields.add(DetailField.readOnly("participant", "Participant", row[4]));
        fields.add(DetailField.readOnly("amount", "Amount (RM)", row[5]));
        fields.add(DetailField.readOnly("method", "Method", row[6]));
        fields.add(DetailField.readOnly("referenceNo", "Reference No", row[7]));
        fields.add(DetailField.readOnly("paymentDate", "Payment Date", row[8]));
        fields.add(DetailField.readOnly("status", "Status", row[9]));
        fields.add(DetailField.readOnly("verifiedBy", "Verified By", row[10]));

        String blockReason = paymentService.getPaymentRemarksEditBlockReason(paymentId);
        if (blockReason == null) {
            fields.add(DetailField.editable("remarks", "Remarks", row[11]));
        } else {
            fields.add(DetailField.blocked("remarks", "Remarks", row[11], blockReason));
        }
        return fields;
    }

    private String[] findRow(String paymentId) throws CEVMSException {
        for (String[] row : paymentService.getPaymentReviewRows("ALL")) {
            if (row[0].equals(paymentId)) {
                return row;
            }
        }
        return null;
    }

    private void saveRemarks(String paymentId, Map<String, String> changedValues) throws Exception {
        String remarks = changedValues.get("remarks");
        if (remarks == null) {
            return;
        }
        paymentService.updatePaymentRemarks(paymentId, remarks);
    }
}

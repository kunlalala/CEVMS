package ui.finance;

import exception.CEVMSException;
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

/**
 * RefundPanel: list VERIFIED payments whose registration was withdrawn or whose event
 * was cancelled (D8) and process full refunds (R7) through the shared table +
 * details panel.
 */
public class RefundPanel extends JPanel {

    private final PaymentService paymentService = ServiceFactory.getInstance().getPaymentService();
    private final DetailTablePanel tablePanel;

    public RefundPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        tablePanel = new DetailTablePanel(
                "Refunds Due (VERIFIED payments for withdrawn registrations or cancelled events)",
                PaymentService.REFUND_DUE_HEADERS,
                filter -> paymentService.getRefundDueRows());
        tablePanel.setDetailLoader(this::loadDetails);
        tablePanel.addDetailAction("Process Refund", paymentId -> true, paymentId -> {
            String reason = tablePanel.getDetailValue("reason");
            if (reason == null || reason.isBlank()) {
                reason = "Refund processed";
            }
            if (!UIHelper.confirm(this, "Process full refund for payment " + paymentId + "?")) {
                return;
            }
            paymentService.processRefund(paymentId, reason);
            UIHelper.showInfo(this, "Refund processed.");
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
        fields.add(DetailField.readOnly("reason", "Refund Reason", row[6]));
        fields.add(DetailField.readOnly("paymentDate", "Payment Date", row[7]));
        return fields;
    }

    private String[] findRow(String paymentId) throws CEVMSException {
        for (String[] row : paymentService.getRefundDueRows()) {
            if (row[0].equals(paymentId)) {
                return row;
            }
        }
        return null;
    }
}

package ui.finance;

import exception.CEVMSException;
import service.PaymentService;
import service.ServiceFactory;
import ui.common.DetailField;
import ui.common.DetailTablePanel;
import util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * FeeManagementPanel: view events and edit event fees (R12) through the shared table
 * + details panel.
 */
public class FeeManagementPanel extends JPanel {

    private final PaymentService paymentService = ServiceFactory.getInstance().getPaymentService();
    private final DetailTablePanel tablePanel;

    public FeeManagementPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        tablePanel = new DetailTablePanel(
                "Event Fees (click a row to view details and edit Fee)",
                PaymentService.FEE_MANAGEMENT_HEADERS,
                filter -> paymentService.getFeeManagementRows());
        tablePanel.setDetailLoader(this::loadDetails);
        tablePanel.setSaveHandler(this::saveFee);

        add(tablePanel, BorderLayout.CENTER);
        tablePanel.refreshData();
    }

    // ======================================================================
    // method below is custom implementation (interface) for finance's DetialTablePanel 
    // ======================================================================

    // get the event row with event id (FinanceLookup.EventInfo)
    private String[] findRow(String eventId) throws CEVMSException {
        for (String[] row : paymentService.getFeeManagementRows()) {
            if (row[0].equals(eventId)) {
                return row;
            }
        }
        return null;
    }

    // Detail Panel
    private List<DetailField> loadDetails(String eventId) throws Exception {
        String[] row = findRow(eventId);
        List<DetailField> fields = new ArrayList<>();
        if (row == null) {
            return fields;
        }
        fields.add(DetailField.readOnly("eventId", "Event ID", row[0]));
        fields.add(DetailField.readOnly("title", "Title", row[1]));
        fields.add(DetailField.readOnly("date", "Date", row[2]));
        fields.add(DetailField.readOnly("status", "Status", row[3]));
        String blockReason = paymentService.getFeeEditBlockReason(eventId);
        if (blockReason == null) {
            fields.add(DetailField.editable("fee", "Fee (RM)", row[4]));
        } else {
            fields.add(DetailField.blocked("fee", "Fee (RM)", row[4], blockReason));
        }
        fields.add(DetailField.readOnly("registered", "Registered", row[5]));
        fields.add(DetailField.readOnly("completed", "Completed", row[6]));
        return fields;
    }

    private void saveFee(String eventId, Map<String, String> changedValues) throws Exception {
        String feeText = changedValues.get("fee");
        if (feeText == null) {
            return;
        }
        double fee = Validator.parseAmount(feeText, "Fee");
        paymentService.updateEventFee(eventId, fee);
    }
}

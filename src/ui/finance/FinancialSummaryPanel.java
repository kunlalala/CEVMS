package ui.finance;

import exception.CEVMSException;
import service.ReportService;
import service.ServiceFactory;
import ui.common.DetailField;
import ui.common.DetailTablePanel;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * FinancialSummaryPanel: event-wise payment, refund and outstanding balance summary,
 * using the shared table + details panel.
 */
public class FinancialSummaryPanel extends JPanel {

    private final ReportService reportService = ServiceFactory.getInstance().getReportService();
    private final DetailTablePanel tablePanel;

    public FinancialSummaryPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        tablePanel = new DetailTablePanel(
                reportService.getReportTitle(),
                reportService.getColumnHeaders(),
                filter -> reportService.generateRows());
        tablePanel.setDetailLoader(this::loadDetails);

        add(tablePanel, BorderLayout.CENTER);
        tablePanel.refreshData();
    }

    private List<DetailField> loadDetails(String eventId) throws Exception {
        String[] headers = reportService.getColumnHeaders();
        List<DetailField> fields = new ArrayList<>();
        for (String[] row : reportService.generateRows()) {
            if (row.length > 0 && eventId.equals(row[0])) {
                for (int i = 0; i < headers.length && i < row.length; i++) {
                    fields.add(DetailField.readOnly("col" + i, headers[i], row[i]));
                }
                return fields;
            }
        }
        return fields;
    }
}

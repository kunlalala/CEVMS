package ui.participant;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.Event;
import model.Payment;
import model.Registration;
import model.enums.EventStatus;
import model.enums.PaymentMethod;
import model.enums.PaymentStatus;
import model.enums.RegistrationStatus;
import repository.EventRepository;
import repository.PaymentRepository;
import service.PaymentService;
import service.RegistrationService;
import service.ServiceFactory;
import ui.common.UIHelper;

public class PaymentSubmitPanel extends JPanel {
    private final RegistrationService registrationService;
    private final PaymentService paymentService;
    private final EventRepository eventRepository;
    private final PaymentRepository paymentRepository;
    private final JComboBox<RegistrationItem> registrationBox = new JComboBox<>();
    private final JTextField amountField = new JTextField(12);
    private final JComboBox<PaymentMethodItem> methodBox = new JComboBox<>();
    private final JTextField referenceField = new JTextField(20);
    private final JButton submitBtn = UIHelper.createPrimaryButton("Submit Payment");

    public PaymentSubmitPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.registrationService = factory.getRegistrationService();
        this.paymentService = factory.getPaymentService();
        this.eventRepository = factory.getEventRepository();
        this.paymentRepository = factory.getPaymentRepository();
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(UIHelper.BACKGROUND);
        for (PaymentMethod method : PaymentMethod.values()) {
            methodBox.addItem(new PaymentMethodItem(method));
        }
        amountField.setEditable(false);
        JPanel form = new JPanel(new GridBagLayout());
        UIHelper.styleCard(form);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        int row = 0;
        addRow(form, gbc, row++, "Unpaid Registration", registrationBox);
        addRow(form, gbc, row++, "Amount (RM)", amountField);
        addRow(form, gbc, row++, "Payment Method", methodBox);
        addRow(form, gbc, row++, "Reference No.", referenceField);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setBackground(Color.WHITE);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        JButton clearBtn = UIHelper.createButton("Clear");
        buttons.add(submitBtn);
        buttons.add(refreshBtn);
        buttons.add(clearBtn);
        gbc.gridx = 1;
        gbc.gridy = row;
        form.add(buttons, gbc);
        add(form, BorderLayout.NORTH);
        registrationBox.addActionListener(e -> onRegistrationSelected());
        submitBtn.addActionListener(e -> submitPayment());
        refreshBtn.addActionListener(e -> loadPayableRegistrations());
        clearBtn.addActionListener(e -> referenceField.setText(""));
        loadPayableRegistrations();
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    public void loadPayableRegistrations() {
        registrationBox.removeAllItems();
        amountField.setText("");
        try {
            List<Registration> registrations = registrationService.getMyRegistrations();
            for (Registration reg : registrations) {
                if (reg.getStatus() != RegistrationStatus.REGISTERED) {
                    continue;
                }
                Event ev = eventRepository.findById(reg.getEventId());
                if (ev == null || ev.getStatus() == EventStatus.CANCELLED) {
                    continue;
                }
                if (ev.getFee() <= 0) {
                    continue;
                }
                if (hasActivePayment(reg.getId())) {
                    continue;
                }
                registrationBox.addItem(new RegistrationItem(reg.getId(), ev.getTitle(), ev.getFee()));
            }
            boolean hasItems = registrationBox.getItemCount() > 0;
            submitBtn.setEnabled(hasItems);
            onRegistrationSelected();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void onRegistrationSelected() {
        RegistrationItem selected = (RegistrationItem) registrationBox.getSelectedItem();
        amountField.setText(selected == null ? "" : String.format("%.2f", selected.fee));
    }

    private boolean hasActivePayment(String registrationId) throws CEVMSException {
        List<Payment> payments = paymentRepository.findBy(p -> registrationId.equals(p.getRegistrationId()));
        for (Payment payment : payments) {
            if (payment.getStatus() != PaymentStatus.REJECTED) {
                return true;
            }
        } return false;
    }

    private void submitPayment() {
        RegistrationItem selected = (RegistrationItem) registrationBox.getSelectedItem();
        PaymentMethodItem methodItem = (PaymentMethodItem) methodBox.getSelectedItem();
        if (selected == null) {
            UIHelper.showWarning(this, "No unpaid paid-event registration available.");
            return;
        }
        if (selected.fee <= 0) {
            UIHelper.showWarning(this, "Free events do not require payment.");
            return;
        }
        if (methodItem == null) {
            UIHelper.showWarning(this, "Please select a payment method.");
            return;
        }
        try {
            paymentService.submitPayment(
                    selected.registrationId,
                    selected.fee,
                    methodItem.method,
                    referenceField.getText());
            UIHelper.showInfo(this, "Payment submitted for " + selected.eventTitle + ".");
            referenceField.setText("");
            loadPayableRegistrations();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private static class RegistrationItem {
        private final String registrationId;
        private final String eventTitle;
        private final double fee;
        RegistrationItem(String registrationId, String eventTitle, double fee) {
            this.registrationId = registrationId;
            this.eventTitle = eventTitle;
            this.fee = fee;
        }

        @Override
        public String toString() {
            return registrationId + " - " + eventTitle + " (RM " + String.format("%.2f", fee) + ")";
        }
    }

    private static class PaymentMethodItem {
        private final PaymentMethod method;
        PaymentMethodItem(PaymentMethod method) {
            this.method = method;
        }

        @Override
        public String toString() {
            return method.getDisplayName();
        }
    }
}

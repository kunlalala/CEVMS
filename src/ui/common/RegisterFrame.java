package ui.common;

import exception.CEVMSException;
import service.ServiceFactory;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Participant self-registration window.
 */
public class RegisterFrame extends JFrame {

    private final JTextField nameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JPasswordField confirmField = new JPasswordField(22);

    public RegisterFrame() {
        setTitle("CEVMS - Participant Registration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(460, 360);
        setMinimumSize(new Dimension(420, 340));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(form, gbc, 0, "Name:", nameField);
        addRow(form, gbc, 1, "Email:", emailField);
        addRow(form, gbc, 2, "Phone:", phoneField);
        addRow(form, gbc, 3, "Password:", passwordField);
        addRow(form, gbc, 4, "Confirm Password:", confirmField);
        add(form, BorderLayout.CENTER);

        JButton registerButton = UIHelper.createPrimaryButton("Register");
        registerButton.addActionListener(e -> doRegister());
        JButton cancelButton = UIHelper.createButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttons.add(registerButton);
        buttons.add(cancelButton);
        add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(registerButton);
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, javax.swing.JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    private void doRegister() {
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());
        if (!password.equals(confirm)) {
            UIHelper.showError(this, "Password and confirmation do not match.");
            return;
        }
        try {
            ServiceFactory.getInstance().getAuthService().registerParticipant(
                    nameField.getText(), emailField.getText(), password, phoneField.getText());
            UIHelper.showInfo(this, "Registration successful. You can now log in.");
            dispose();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }
}

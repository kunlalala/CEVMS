package ui.common;

import exception.CEVMSException;
import model.User;
import service.ServiceFactory;
import util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Shared profile management panel (shown in every dashboard).
 */
public class ProfilePanel extends JPanel {

    private final JLabel roleValue = new JLabel("-");
    private final JTextField nameField = new JTextField(24);
    private final JTextField emailField = new JTextField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JPasswordField oldPasswordField = new JPasswordField(24);
    private final JPasswordField newPasswordField = new JPasswordField(24);
    private final JPasswordField confirmPasswordField = new JPasswordField(24);

    public ProfilePanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setBackground(UIHelper.BACKGROUND);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(java.awt.Color.WHITE);
        UIHelper.styleCard(form);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addRow(form, gbc, row++, "Role", roleValue);
        addRow(form, gbc, row++, "Name", nameField);
        addRow(form, gbc, row++, "Email", emailField);
        addRow(form, gbc, row++, "Phone", phoneField);

        JButton saveButton = UIHelper.createPrimaryButton("Save Profile");
        saveButton.addActionListener(e -> saveProfile());
        JPanel saveBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        saveBar.setBackground(java.awt.Color.WHITE);
        saveBar.add(saveButton);
        gbc.gridx = 1;
        gbc.gridy = row++;
        form.add(saveBar, gbc);

        JLabel passwordTitle = new JLabel("Change Password");
        passwordTitle.setFont(UIHelper.HEADING_FONT);
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        form.add(passwordTitle, gbc);
        gbc.gridwidth = 1;

        addRow(form, gbc, row++, "Current Password", oldPasswordField);
        addRow(form, gbc, row++, "New Password", newPasswordField);
        addRow(form, gbc, row++, "Confirm New Password", confirmPasswordField);

        JButton changePasswordButton = UIHelper.createButton("Change Password");
        changePasswordButton.addActionListener(e -> changePassword());
        JPanel passwordBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        passwordBar.setBackground(java.awt.Color.WHITE);
        passwordBar.add(changePasswordButton);
        gbc.gridx = 1;
        gbc.gridy = row;
        form.add(passwordBar, gbc);

        add(form, BorderLayout.NORTH);
        refresh();
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, javax.swing.JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(field, gbc);
    }

    public void refresh() {
        User user = SessionManager.getCurrentUser();
        if (user == null) {
            roleValue.setText("Not logged in");
            return;
        }
        roleValue.setText(user.getRole().name());
        nameField.setText(user.getName() == null ? "" : user.getName());
        emailField.setText(user.getEmail() == null ? "" : user.getEmail());
        phoneField.setText(user.getPhone() == null ? "" : user.getPhone());
        oldPasswordField.setText("");
        newPasswordField.setText("");
        confirmPasswordField.setText("");
    }

    private void saveProfile() {
        User user = SessionManager.getCurrentUser();
        if (user == null) {
            UIHelper.showError(this, "You are not logged in.");
            return;
        }
        try {
            ServiceFactory.getInstance().getAuthService().updateProfile(
                    user.getId(), nameField.getText(), emailField.getText(), phoneField.getText());
            refresh();
            UIHelper.showInfo(this, "Profile updated.");
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void changePassword() {
        User user = SessionManager.getCurrentUser();
        if (user == null) {
            UIHelper.showError(this, "You are not logged in.");
            return;
        }
        String oldPassword = new String(oldPasswordField.getPassword());
        String newPassword = new String(newPasswordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        if (!newPassword.equals(confirmPassword)) {
            UIHelper.showError(this, "New password and confirmation do not match.");
            return;
        }
        try {
            ServiceFactory.getInstance().getAuthService().changePassword(user.getId(), oldPassword, newPassword);
            oldPasswordField.setText("");
            newPasswordField.setText("");
            confirmPasswordField.setText("");
            UIHelper.showInfo(this, "Password changed.");
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }
}

package ui.common;

import exception.CEVMSException;
import model.User;
import service.ServiceFactory;
import util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Login window: validates credentials and opens the dashboard for the user's role.
 */
public class LoginFrame extends JFrame {

    private final JTextField emailField = new JTextField(22); // 22 means input box size 22 (only affect UI, still can input more then 22 char)
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.CENTER);

    public LoginFrame() {
        setTitle("CEVMS - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(460, 340);
        setMinimumSize(new Dimension(420, 320));
        setLocationRelativeTo(null); // display centre (default is 0,0 top left)
        setLayout(new BorderLayout()); // a layout display component with (North, West, East, South, Center)

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIHelper.PRIMARY); // set color
        header.setBorder(BorderFactory.createEmptyBorder(18, 16, 18, 16));
        JLabel title = new JLabel("CEVMS Login", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        header.add(title, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 30));
        GridBagConstraints gbc = new GridBagConstraints(); // gridbaglayout setting
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        form.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        form.add(passwordField, gbc);

        add(form, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 20, 16, 20));

        messageLabel.setForeground(UIHelper.DANGER);
        messageLabel.setFont(UIHelper.NORMAL_FONT);
        bottom.add(messageLabel, BorderLayout.NORTH);

        JButton loginButton = UIHelper.createPrimaryButton("Login");
        loginButton.addActionListener(e -> doLogin());
        JButton registerButton = UIHelper.createButton("Register as Participant");
        registerButton.addActionListener(e -> new RegisterFrame().setVisible(true));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.add(loginButton);
        buttons.add(registerButton);
        bottom.add(buttons, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(loginButton);
    }

    private void doLogin() {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());
        if (Validator.isBlank(email) || password.isEmpty()) {
            messageLabel.setText("Please enter your email and password.");
            return;
        }
        try {
            User user = ServiceFactory.getInstance().getAuthService().login(email, password);
            openDashboard(user);
        } catch (CEVMSException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    private void openDashboard(User user) {
        BaseDashboard dashboard;
        switch (user.getRole()) {
            case EVENT_MANAGER -> dashboard = new ui.manager.ManagerDashboard();
            case EVENT_ORGANISER -> dashboard = new ui.organiser.OrganiserDashboard();
            case PARTICIPANT -> dashboard = new ui.participant.ParticipantDashboard();
            case VENUE_OFFICER -> dashboard = new ui.venue.VenueOfficerDashboard();
            case FINANCE_OFFICER -> dashboard = new ui.finance.FinanceDashboard();
            default -> throw new IllegalStateException("Unsupported role: " + user.getRole()); // system bug, runtime error no need throws, no need to display in UI, only show in terminal 
        }
        dispose(); //close login frame
        dashboard.setVisible(true);
    }
}

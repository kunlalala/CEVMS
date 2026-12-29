package ui.common;

import model.User;
import util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Abstract base window for all role dashboards (layout, tabs and logout).
 * The "Home" and "My Profile" tabs are added automatically.
 * Subclasses just call addTab("Events", new MyEventsPanel()) etc.
 */
public abstract class BaseDashboard extends JFrame {

    protected final User currentUser;
    protected final JTabbedPane tabbedPane;

    protected BaseDashboard() { // default constructor for child
        this(SessionManager.getCurrentUser()); // constructor chaining (User)
    }

    protected BaseDashboard(User user) {
        this.currentUser = user;
        setTitle(buildWindowTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1150, 720);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UIHelper.NORMAL_FONT);
        add(tabbedPane, BorderLayout.CENTER);

        addTab("Home", buildHomePanel());
        if (currentUser != null) {
            addTab("My Profile", new ProfilePanel());
        }
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private String buildWindowTitle() {
        if (currentUser == null) {
            return "CEVMS";
        }
        return "CEVMS - " + currentUser.getDashboardTitle();
    }

    protected void addTab(String title, JComponent panel) {
        tabbedPane.addTab(title, panel);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIHelper.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel titleLabel = new JLabel("Campus Event and Venue Management System");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        header.add(titleLabel, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        if (currentUser != null) {
            JLabel userLabel = new JLabel(currentUser.getName() + " (" + currentUser.getRole().name() + ")");
            userLabel.setForeground(Color.WHITE);
            userLabel.setFont(UIHelper.NORMAL_FONT);
            right.add(userLabel);
        }
        JButton logoutButton = UIHelper.createButton("Logout");
        logoutButton.addActionListener(e -> logout());
        right.add(logoutButton);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setBackground(new Color(235, 238, 242));
        JLabel label = new JLabel("CEVMS | Role-based access: only your permitted functions are shown.");
        label.setFont(UIHelper.NORMAL_FONT);
        footer.add(label);
        return footer;
    }

    private JPanel buildHomePanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        panel.setBackground(UIHelper.BACKGROUND);

        JLabel welcome = new JLabel(currentUser == null
                ? "Welcome to CEVMS"
                : "Welcome, " + currentUser.getName() + "!", SwingConstants.CENTER);
        welcome.setFont(UIHelper.TITLE_FONT);
        panel.add(welcome);

        if (currentUser != null) {
            JLabel role = new JLabel("Role: " + currentUser.getRole().name(), SwingConstants.CENTER);
            role.setFont(UIHelper.HEADING_FONT);
            panel.add(role);
        }

        JLabel hint = new JLabel("Use the tabs above to access your assigned functions. Use the Logout button to sign out.",
                SwingConstants.CENTER);
        hint.setFont(UIHelper.NORMAL_FONT);
        panel.add(hint);
        return panel;
    }

    protected void logout() {
        if (!UIHelper.confirm(this, "Log out now?")) {
            return;
        }
        SessionManager.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }
}

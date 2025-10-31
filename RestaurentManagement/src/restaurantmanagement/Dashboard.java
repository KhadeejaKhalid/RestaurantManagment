package restaurantmanagement;

import javax.swing.*;
import java.awt.*;

public class Dashboard extends JFrame {

    public Dashboard() {
        setTitle("Dashboard - Restaurant Management");
        setSize(800, 560);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        init();
    }

    private void init() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));

        JLabel title = new JLabel("Restaurant Dashboard", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        root.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 20, 20));
        grid.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));

        JButton menuBtn = styledButton("Menu");
        JButton billingBtn = styledButton("Billing");
        JButton reportBtn = styledButton("Reports");
        JButton logoutBtn = styledButton("Logout");

        grid.add(menuBtn);
        grid.add(billingBtn);
        grid.add(reportBtn);
        grid.add(logoutBtn);

        root.add(grid, BorderLayout.CENTER);

        add(root);

        menuBtn.addActionListener(e -> {
            dispose();
            new MenuPage().setVisible(true);
        });

        billingBtn.addActionListener(e -> {
            dispose();
            new BillingPage().setVisible(true);
        });

        reportBtn.addActionListener(e -> {
            dispose();
            new ReportPage().setVisible(true);
        });

        logoutBtn.addActionListener(e -> {
            dispose();
            new Login().setVisible(true);
        });
    }

    private JButton styledButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 20));
        b.setBackground(new Color(30, 130, 76));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        return b;
    }
}

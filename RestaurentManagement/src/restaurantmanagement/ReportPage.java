package restaurantmanagement;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class ReportPage extends JFrame {
    private final DefaultTableModel billModel;
    private final JTable billTable;

    private final DefaultTableModel itemModel;
    private final JTable itemTable;

    private final JLabel revenueLabel = new JLabel("Total Revenue: ₹0.00");
    private final JTextField searchField = new JTextField(15);
    private final JComboBox<String> filterBox = new JComboBox<>(new String[]{"All", "Daily", "Monthly", "Yearly"});

    public ReportPage() {
        // Read-only tables
        billModel = new DefaultTableModel(new String[]{"Bill ID", "Total (₹)", "Time"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        billTable = new JTable(billModel);

        itemModel = new DefaultTableModel(new String[]{"Item Name", "Qty", "Price (₹)", "Subtotal (₹)"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemTable = new JTable(itemModel);

        setTitle("Reports");
        setSize(950, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        initUI();
        loadBills("All");
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Sales Reports", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        root.add(title, BorderLayout.NORTH);

        JPanel top = new JPanel();
        top.add(new JLabel("Search (Bill ID / Date YYYY-MM-DD):"));
        top.add(searchField);
        JButton searchBtn = new JButton("Search");
        JButton refreshBtn = new JButton("Refresh");
        JButton deleteBtn = new JButton("Delete Bill");
        JButton backBtn = new JButton("Back");
        top.add(searchBtn);
        top.add(refreshBtn);
        top.add(filterBox);
        top.add(deleteBtn);
        top.add(backBtn);
        root.add(top, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(billTable), new JScrollPane(itemTable));
        splitPane.setDividerLocation(300);
        root.add(splitPane, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        revenueLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        bottom.add(revenueLabel, BorderLayout.WEST);
        root.add(bottom, BorderLayout.SOUTH);

        add(root);

        // Listeners
        searchBtn.addActionListener(e -> searchBills());
        refreshBtn.addActionListener(e -> loadBills("All"));
        filterBox.addActionListener(e -> loadBills((String) filterBox.getSelectedItem()));
        deleteBtn.addActionListener(e -> deleteSelectedBill());
        backBtn.addActionListener(e -> {
            dispose();
            new Dashboard().setVisible(true);
        });

        billTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadBillItems();
        });
    }

    private void loadBills(String filter) {
        billModel.setRowCount(0);
        itemModel.setRowCount(0);
        double totalRevenue = 0;

        String sql = "SELECT id, total, bill_time FROM bills";
        switch (filter) {
            case "Daily" -> sql += " WHERE DATE(bill_time) = CURDATE()";
            case "Monthly" -> sql += " WHERE MONTH(bill_time) = MONTH(CURDATE()) AND YEAR(bill_time) = YEAR(CURDATE())";
            case "Yearly" -> sql += " WHERE YEAR(bill_time) = YEAR(CURDATE())";
        }
        sql += " ORDER BY bill_time DESC";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                billModel.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getDouble("total"),
                        rs.getTimestamp("bill_time")
                });
                totalRevenue += rs.getDouble("total");
            }

            revenueLabel.setText("Total Revenue (" + filter + "): ₹" + String.format("%.2f", totalRevenue));

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading bills: " + ex.getMessage());
        }
    }

    private void searchBills() {
        String key = searchField.getText().trim();
        if (key.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a Bill ID or Date to search.");
            return;
        }

        billModel.setRowCount(0);
        itemModel.setRowCount(0);
        double total = 0;
        String sql = "SELECT id, total, bill_time FROM bills WHERE id=? OR DATE(bill_time)=? ORDER BY bill_time DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            try {
                ps.setInt(1, Integer.parseInt(key));
            } catch (NumberFormatException e) {
                ps.setInt(1, -1);
            }
            ps.setString(2, key);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    billModel.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getDouble("total"),
                            rs.getTimestamp("bill_time")
                    });
                    total += rs.getDouble("total");
                }
            }

            revenueLabel.setText("Total (Search): ₹" + String.format("%.2f", total));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Search error: " + ex.getMessage());
        }
    }

    private void loadBillItems() {
        int selectedRow = billTable.getSelectedRow();
        if (selectedRow == -1) return;

        int billId = (int) billModel.getValueAt(selectedRow, 0);
        itemModel.setRowCount(0);

        String sql = "SELECT name, quantity, price, subtotal FROM bill_items WHERE bill_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, billId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    itemModel.addRow(new Object[]{
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("price"),
                            rs.getDouble("subtotal")
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading bill items: " + ex.getMessage());
        }
    }

    private void deleteSelectedBill() {
        int selectedRow = billTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Select a bill to delete first.");
            return;
        }

        int billId = (int) billModel.getValueAt(selectedRow, 0);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete Bill ID: " + billId + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM bills WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, billId);
            int rows = ps.executeUpdate();

            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "Bill deleted successfully.");
                loadBills("All");
            } else {
                JOptionPane.showMessageDialog(this, "Bill not found or already deleted.");
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error deleting bill: " + ex.getMessage());
        }
    }
}

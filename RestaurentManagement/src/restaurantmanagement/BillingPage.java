package restaurantmanagement;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BillingPage extends JFrame {
    private final JComboBox<String> itemCombo = new JComboBox<>();
    private final JTextField qtyField = new JTextField("1", 4);
    private final DefaultTableModel billModel = new DefaultTableModel(new String[]{"MenuItemID","Name","Price","Qty","Subtotal"}, 0);
    private final JTable billTable = new JTable(billModel);
    private double total = 0;
    private final JLabel totalLabel = new JLabel("Total: ₹0.00");

    public BillingPage() {
        setTitle("Billing");
        setSize(900,600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        init();
        loadItemsToCombo();
    }

    private void init() {
        JPanel root = new JPanel(new BorderLayout(8,8));
        root.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        JLabel title = new JLabel("Billing", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        root.add(title, BorderLayout.NORTH);

        JPanel top = new JPanel();
        top.add(new JLabel("Item:"));
        top.add(itemCombo);
        top.add(new JLabel("Qty:"));
        top.add(qtyField);

        JButton addBtn = new JButton("Add");
        JButton saveBtn = new JButton("Save Bill");
        JButton clearBtn = new JButton("Clear");
        JButton backBtn = new JButton("Back");
        top.add(addBtn);
        top.add(saveBtn);
        top.add(clearBtn);
        top.add(backBtn);

        root.add(top, BorderLayout.SOUTH);

        billTable.setRowHeight(26);
        JScrollPane scroll = new JScrollPane(billTable);
        root.add(scroll, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout());
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        right.add(totalLabel, BorderLayout.NORTH);
        root.add(right, BorderLayout.EAST);

        add(root);

        addBtn.addActionListener(e -> addToBill());
        clearBtn.addActionListener(e -> clearBill());
        saveBtn.addActionListener(e -> saveBill());
        backBtn.addActionListener(e -> {
            dispose();
            new Dashboard().setVisible(true);
        });
    }

    private void loadItemsToCombo() {
        itemCombo.removeAllItems();
        String sql = "SELECT id, name, price FROM menu_items WHERE availability='Available' ORDER BY name";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                double price = rs.getDouble("price");
                // store "id|name|price" in combo so we can parse later
                itemCombo.addItem(id + "|" + name + "|" + price);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading items: " + ex.getMessage());
        }
    }

    private void addToBill() {
        String sel = (String) itemCombo.getSelectedItem();
        if (sel == null) { JOptionPane.showMessageDialog(this, "No item selected."); return; }

        String[] parts = sel.split("\\|", 3);
        int menuId = Integer.parseInt(parts[0]);
        String name = parts[1];
        double price = Double.parseDouble(parts[2]);

        int qty;
        try {
            qty = Integer.parseInt(qtyField.getText().trim());
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Invalid quantity.");
            return;
        }

        double subtotal = price * qty;
        billModel.addRow(new Object[]{menuId, name, price, qty, subtotal});
        total += subtotal;
        totalLabel.setText("Total: ₹" + String.format("%.2f", total));
    }

    private void clearBill() {
        billModel.setRowCount(0);
        total = 0;
        totalLabel.setText("Total: ₹0.00");
    }

    private void saveBill() {
        if (billModel.getRowCount() == 0) { JOptionPane.showMessageDialog(this, "Bill empty."); return; }

        String insertBill = "INSERT INTO bills (total) VALUES (?)";
        String insertItem = "INSERT INTO bill_items (bill_id, menu_item_id, name, quantity, price, subtotal) VALUES (?,?,?,?,?,?)";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement pb = con.prepareStatement(insertBill, Statement.RETURN_GENERATED_KEYS)) {
                pb.setDouble(1, total);
                pb.executeUpdate();
                try (ResultSet keys = pb.getGeneratedKeys()) {
                    if (keys.next()) {
                        int billId = keys.getInt(1);
                        try (PreparedStatement pi = con.prepareStatement(insertItem)) {
                            for (int i = 0; i < billModel.getRowCount(); i++) {
                                int menuId = (int) billModel.getValueAt(i,0);
                                String name = (String) billModel.getValueAt(i,1);
                                double price = ((Number) billModel.getValueAt(i,2)).doubleValue();
                                int qty = (int) billModel.getValueAt(i,3);
                                double subtotal = ((Number) billModel.getValueAt(i,4)).doubleValue();

                                pi.setInt(1, billId);
                                pi.setInt(2, menuId);
                                pi.setString(3, name);
                                pi.setInt(4, qty);
                                pi.setDouble(5, price);
                                pi.setDouble(6, subtotal);
                                pi.addBatch();
                            }
                            pi.executeBatch();
                        }
                        con.commit();
                        JOptionPane.showMessageDialog(this, "Bill saved (ID: " + billId + ").");
                        clearBill();
                    } else {
                        con.rollback();
                        JOptionPane.showMessageDialog(this, "Failed to generate bill id.");
                    }
                }
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error saving bill: " + ex.getMessage());
        }
    }
}

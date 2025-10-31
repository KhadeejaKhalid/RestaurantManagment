package restaurantmanagement;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class MenuPage extends JFrame {
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID","Name","Category","Price","Availability"}, 0);
    private final JTable table = new JTable(model);

    private final JTextField nameField = new JTextField(15);
    private final JTextField priceField = new JTextField(8);
    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{"Drinks","Starters","Main Course","Dessert","Snacks"});
    private final JComboBox<String> availBox = new JComboBox<>(new String[]{"Available","Not Available"});

    public MenuPage() {
        setTitle("Menu Management");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        init();
        loadData();
    }

    private void init() {
        JPanel root = new JPanel(new BorderLayout(8,8));
        root.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        JLabel title = new JLabel("Manage Menu Items", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        root.add(title, BorderLayout.NORTH);

        // input form
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6,6,6,6);
        g.gridx = 0; g.gridy = 0; form.add(new JLabel("Name:"), g);
        g.gridx = 1; form.add(nameField, g);

        g.gridx = 0; g.gridy = 1; form.add(new JLabel("Category:"), g);
        g.gridx = 1; form.add(categoryBox, g);

        g.gridx = 0; g.gridy = 2; form.add(new JLabel("Price:"), g);
        g.gridx = 1; form.add(priceField, g);

        g.gridx = 0; g.gridy = 3; form.add(new JLabel("Availability:"), g);
        g.gridx = 1; form.add(availBox, g);

        JButton addBtn = new JButton("Add");
        JButton updateBtn = new JButton("Update");
        JButton deleteBtn = new JButton("Delete");
        JButton backBtn = new JButton("Back");

        JPanel btns = new JPanel();
        btns.add(addBtn); btns.add(updateBtn); btns.add(deleteBtn); btns.add(backBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(btns, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);

        table.setRowHeight(26);
        JScrollPane scroll = new JScrollPane(table);
        root.add(scroll, BorderLayout.CENTER);

        add(root);

        // actions
        addBtn.addActionListener(e -> addItem());
        updateBtn.addActionListener(e -> updateItem());
        deleteBtn.addActionListener(e -> deleteItem());
        backBtn.addActionListener(e -> {
            dispose();
            new Dashboard().setVisible(true);
        });

        // on row click populate fields
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int r = table.getSelectedRow();
                if (r >= 0) {
                    nameField.setText(String.valueOf(model.getValueAt(r,1)));
                    categoryBox.setSelectedItem(model.getValueAt(r,2));
                    priceField.setText(String.valueOf(model.getValueAt(r,3)));
                    availBox.setSelectedItem(model.getValueAt(r,4));
                }
            }
        });
    }

    private void loadData() {
        model.setRowCount(0);
        String sql = "SELECT * FROM menu_items ORDER BY id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getDouble("price"),
                        rs.getString("availability")
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading menu: " + ex.getMessage());
        }
    }

    private void addItem() {
        String name = nameField.getText().trim();
        String cat = (String) categoryBox.getSelectedItem();
        String priceTxt = priceField.getText().trim();
        String avail = (String) availBox.getSelectedItem();

        if (name.isEmpty() || priceTxt.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fill name and price.");
            return;
        }

        try {
            double price = Double.parseDouble(priceTxt);
            String sql = "INSERT INTO menu_items (name, category, price, availability) VALUES (?, ?, ?, ?)";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, cat);
                ps.setDouble(3, price);
                ps.setString(4, avail);
                ps.executeUpdate();
            }
            loadData();
            clearForm();
            JOptionPane.showMessageDialog(this, "Item added.");
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Invalid price.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB error: " + ex.getMessage());
        }
    }

    private void updateItem() {
        int r = table.getSelectedRow();
        if (r == -1) { JOptionPane.showMessageDialog(this, "Select row to update."); return; }
        int id = (int) model.getValueAt(r,0);
        String name = nameField.getText().trim();
        String cat = (String) categoryBox.getSelectedItem();
        String priceTxt = priceField.getText().trim();
        String avail = (String) availBox.getSelectedItem();

        try {
            double price = Double.parseDouble(priceTxt);
            String sql = "UPDATE menu_items SET name=?, category=?, price=?, availability=? WHERE id=?";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, cat);
                ps.setDouble(3, price);
                ps.setString(4, avail);
                ps.setInt(5, id);
                ps.executeUpdate();
            }
            loadData();
            clearForm();
            JOptionPane.showMessageDialog(this, "Item updated.");
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Invalid price.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB error: " + ex.getMessage());
        }
    }

    private void deleteItem() {
        int r = table.getSelectedRow();
        if (r == -1) { JOptionPane.showMessageDialog(this, "Select row to delete."); return; }
        int id = (int) model.getValueAt(r,0);

        int conf = JOptionPane.showConfirmDialog(this, "Delete this item?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (conf != JOptionPane.YES_OPTION) return;

        String sql = "DELETE FROM menu_items WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
            loadData();
            clearForm();
            JOptionPane.showMessageDialog(this, "Deleted.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB error: " + ex.getMessage());
        }
    }

    private void clearForm() {
        nameField.setText("");
        priceField.setText("");
        categoryBox.setSelectedIndex(0);
        availBox.setSelectedIndex(0);
    }
}

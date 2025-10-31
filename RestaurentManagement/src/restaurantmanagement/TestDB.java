package restaurantmanagement;

import java.sql.Connection;

public class TestDB {
    public static void main(String[] args) {
        Connection conn = DBConnection.getConnection(); // use connect()
        if (conn != null) {
            System.out.println("✅ Connection Test Successful!");
        } else {
            System.out.println("❌ Connection Test Failed!");
        }
    }
}

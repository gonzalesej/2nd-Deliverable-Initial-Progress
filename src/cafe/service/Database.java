package cafe.service;

import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

// This class connects the app to the database.
public class Database {
    public static Connection connect() throws Exception {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        }
        return DriverManager.getConnection(p.getProperty("url"),
                p.getProperty("user"), p.getProperty("password"));
    }

    // only for testing the connection
    public static void main(String[] args) {
        try (Connection c = connect()) {
            System.out.println("Connected!");
        } catch (Exception e) {
            System.out.println(e);
            System.out.println("CAUSE: " + e.getCause());
        }
    }
}
package ma.uir.awd.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;

public class DatabaseConnectionCheck {

    public static void main(String[] args) throws Exception {
        Map<String, String> config = DatabaseConfig.load();

        try (Connection connection = DriverManager.getConnection(
                DatabaseConfig.jdbcUrl(),
                config.get("DB_USER"),
                config.get("DB_PASSWORD"));
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT DATABASE(), CURRENT_USER(), VERSION()")) {

            if (result.next()) {
                System.out.println("SUCCESS: Rentique connected to MySQL!");
                System.out.println("Database: " + result.getString(1));
                System.out.println("User: " + result.getString(2));
                System.out.println("MySQL version: " + result.getString(3));
            }
        }
    }
}

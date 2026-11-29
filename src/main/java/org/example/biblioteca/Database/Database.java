package org.example.biblioteca.Database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {

    private Connection connection = null;

    public Database() {}

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                initConnection();
            }
            return connection;

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }


    public void initConnection() {
        try {
            connection = DriverManager.getConnection("jdbc:mysql://localhost:3306/biblioteca?user=root&password=admin");
            System.out.println("Conexión establecida");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}

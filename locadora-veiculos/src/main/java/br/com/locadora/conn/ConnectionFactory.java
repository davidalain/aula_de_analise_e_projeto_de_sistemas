package br.com.locadora.conn;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Abre conexões JDBC com o banco (H2). */
public class ConnectionFactory {

    private final String url;

    public ConnectionFactory(String url) {
        this.url = url;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }
}

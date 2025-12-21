package com.keystorm.db.strategy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySQLStrategy implements DatabaseStrategy {
    private static final String URL = "jdbc:mysql://110.42.32.197:8008/javacourse?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASS = "mysql_yHbFjx";

    @Override
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    @Override
    public String getAutoIncrementSql() {
        return "AUTO_INCREMENT";
    }

    @Override
    public String getTextTypeSql() {
        return "VARCHAR(255)";
    }

    @Override
    public boolean isConfigSupported() {
        return false;
    }
}

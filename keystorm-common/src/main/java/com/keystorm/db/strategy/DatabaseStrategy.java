package com.keystorm.db.strategy;

import java.sql.Connection;
import java.sql.SQLException;

public interface DatabaseStrategy {
    Connection getConnection() throws SQLException;

    String getAutoIncrementSql();

    String getTextTypeSql();

    boolean isConfigSupported();
}

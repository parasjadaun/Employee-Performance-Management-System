package com.epms.util;

import java.sql.Connection;
import java.sql.SQLException;

/** Supplies JDBC connections to persistence adapters. */
@FunctionalInterface
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;
}

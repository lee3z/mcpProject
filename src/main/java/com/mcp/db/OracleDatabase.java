package com.mcp.db;

import java.sql.*;
import java.util.*;
import org.apache.log4j.Logger;

public class OracleDatabase {
    private static final Logger logger = Logger.getLogger(OracleDatabase.class);

    private String host;
    private int port;
    private String serviceName;
    private String username;
    private String password;
    private Connection connection;

    public OracleDatabase(String host, int port, String serviceName, String username, String password) {
        this.host = host;
        this.port = port;
        this.serviceName = serviceName;
        this.username = username;
        this.password = password;
    }

    public void connect() throws SQLException {
        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
            String url = String.format("jdbc:oracle:thin:@%s:%d:%s", host, port, serviceName);
            this.connection = DriverManager.getConnection(url, username, password);
            logger.info("Oracle 12c에 연결되었습니다: " + url);
        } catch (ClassNotFoundException e) {
            logger.error("Oracle JDBC 드라이버를 찾을 수 없습니다", e);
            throw new SQLException("Oracle JDBC 드라이버 로드 실패", e);
        }
    }

    public void disconnect() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            logger.info("Oracle 12c 연결을 해제했습니다");
        }
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public List<Map<String, Object>> executeQuery(String sql) throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(metaData.getColumnName(i), rs.getObject(i));
                }
                results.add(row);
            }
        }
        return results;
    }

    public int executeUpdate(String sql) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            return stmt.executeUpdate(sql);
        }
    }

    public List<Map<String, Object>> executePreparedQuery(String sql, Object... params) throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        row.put(metaData.getColumnName(i), rs.getObject(i));
                    }
                    results.add(row);
                }
            }
        }
        return results;
    }

    public int executePreparedUpdate(String sql, Object... params) throws SQLException {
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            return pstmt.executeUpdate();
        }
    }

    public List<String> getTableList() throws SQLException {
        List<String> tables = new ArrayList<>();
        String sql = "SELECT TABLE_NAME FROM USER_TABLES ORDER BY TABLE_NAME";
        List<Map<String, Object>> results = executeQuery(sql);
        
        for (Map<String, Object> row : results) {
            tables.add(row.get("TABLE_NAME").toString());
        }
        
        return tables;
    }

    public Map<String, Object> getTableStructure(String tableName) throws SQLException {
        Map<String, Object> structure = new LinkedHashMap<>();
        String sql = "SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH, NULLABLE FROM USER_TAB_COLUMNS WHERE TABLE_NAME = ? ORDER BY COLUMN_ID";
        
        List<Map<String, Object>> columns = executePreparedQuery(sql, tableName);
        structure.put("table", tableName);
        structure.put("columns", columns);
        
        return structure;
    }

    public Connection getConnection() {
        return connection;
    }
}

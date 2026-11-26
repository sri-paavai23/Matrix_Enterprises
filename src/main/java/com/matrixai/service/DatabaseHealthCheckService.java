package com.matrixai.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

@Service
public class DatabaseHealthCheckService {

    @Autowired
    private DataSource dataSource;

    public Map<String, Object> checkHealth() {
        Map<String, Object> health = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            // 1. Connection & Ping Latency
            try (ResultSet rs = stmt.executeQuery("SELECT 1")) {
                if (rs.next()) {
                    long latency = System.currentTimeMillis() - startTime;
                    health.put("status", "UP");
                    health.put("databaseEngine", conn.getMetaData().getDatabaseProductName() + " " + conn.getMetaData().getDatabaseProductVersion());
                    health.put("pingLatencyMs", latency);
                }
            }

            // 2. Count tables in schema
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS tbl_cnt FROM information_schema.tables WHERE table_schema = DATABASE()")) {
                if (rs.next()) {
                    health.put("tableCount", rs.getInt("tbl_cnt"));
                }
            }

            // 3. Current active transactions / threads
            try (ResultSet rs = stmt.executeQuery("SHOW STATUS LIKE 'Threads_connected'")) {
                if (rs.next()) {
                    health.put("activeDbConnections", rs.getString("Value"));
                }
            }

        } catch (Exception ex) {
            health.put("status", "DOWN");
            health.put("error", ex.getMessage());
        }

        return health;
    }

    public boolean isDatabaseHealthy() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT 1")) {
            return rs.next();
        } catch (Exception e) {
            return false;
        }
    }
}


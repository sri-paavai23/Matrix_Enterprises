package com.matrixai.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Enterprise Role-Based Access Control (RBAC) & Security Service.
 * Strictly enforces two roles:
 *   1. ADMIN - Full uninhibited business, financial, and administrative access.
 *   2. STAFF - Operational access only (POS, OTC, returns, Schedule H1, daily revenue).
 *              Strictly restricted from profit, purchase costs, accounting, and reports.
 */
@Service
public class AccessControlService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private UserSession userSession;

    public AccessControlService() {}

    public AccessControlService(UserSession userSession) {
        this.userSession = userSession;
    }

    public enum Role {
        ADMIN,
        STAFF;

        public static Role fromString(String roleStr) {
            if (roleStr == null || roleStr.trim().isEmpty()) {
                throw new IllegalArgumentException("Role cannot be null or empty.");
            }
            String clean = roleStr.trim().toUpperCase();
            if ("ADMIN".equals(clean)) {
                return ADMIN;
            }
            // All non-admin operational users map strictly to STAFF
            return STAFF;
        }
    }

    public enum Permission {
        // Shared Operational Permissions
        POS_SALE,
        SALES_RETURN,
        VIEW_SCHEDULE_H1,
        VIEW_REVENUE_CHART,
        VIEW_DAILY_REVENUE_SUMMARY,

        // ADMIN-ONLY Restricted Permissions
        VIEW_PROFIT_CHART,
        VIEW_PROFIT_METRICS,
        VIEW_PURCHASE_COST,
        PURCHASE_INWARD,
        STOCK_ADJUSTMENT,
        ACCOUNTING_MODULE,
        ACCOUNTING_VOUCHERS,
        FINANCIAL_YEAR_CLOSE,
        FINANCIAL_TAX_REPORTS,
        TAX_REPORTS,
        SYSTEM_SETTINGS,
        DATABASE_BACKUP,
        USER_MANAGEMENT
    }

    public boolean hasPermission(Role role, Permission permission) {
        if (role == null || permission == null) return false;
        if (role == Role.ADMIN) return true;

        // Role is STAFF: allow only operational permissions
        return switch (permission) {
            case POS_SALE, SALES_RETURN, VIEW_SCHEDULE_H1,
                 VIEW_REVENUE_CHART, VIEW_DAILY_REVENUE_SUMMARY -> true;
            case VIEW_PROFIT_CHART, VIEW_PROFIT_METRICS, VIEW_PURCHASE_COST,
                 PURCHASE_INWARD, STOCK_ADJUSTMENT, ACCOUNTING_MODULE,
                 ACCOUNTING_VOUCHERS, FINANCIAL_YEAR_CLOSE,
                 FINANCIAL_TAX_REPORTS, TAX_REPORTS, SYSTEM_SETTINGS,
                 DATABASE_BACKUP, USER_MANAGEMENT -> false;
        };
    }

    public boolean hasPermission(String roleStr, Permission permission) {
        try {
            Role role = Role.fromString(roleStr);
            return hasPermission(role, permission);
        } catch (Exception e) {
            return false;
        }
    }

    // --- Strict Assertion Guards ---

    public void assertCan(String roleStr, Permission permission) {
        if (!hasPermission(roleStr, permission)) {
            throw new SecurityException(String.format(
                "ACCESS DENIED: Role '%s' is not authorized to perform action '%s'. Administrator privileges required.",
                roleStr, permission));
        }
    }

    public void assertAdmin(String roleStr) {
        Role role = Role.fromString(roleStr);
        if (role != Role.ADMIN) {
            throw new SecurityException("ACCESS DENIED: This operation requires ADMIN role privileges.");
        }
    }

    public void assertAdmin() {
        if (userSession == null || !userSession.isAdmin()) {
            throw new SecurityException("ACCESS DENIED: This operation requires ADMIN role privileges.");
        }
    }

    public void assertCanProcessSale(String roleStr) {
        assertCan(roleStr, Permission.POS_SALE);
    }

    public void assertCanProcessReturn(String roleStr) {
        assertCan(roleStr, Permission.SALES_RETURN);
    }

    public void assertCanInwardPurchase(String roleStr) {
        assertCan(roleStr, Permission.PURCHASE_INWARD);
    }

    public void assertCanViewPurchaseCost(String roleStr) {
        assertCan(roleStr, Permission.VIEW_PURCHASE_COST);
    }

    public void assertCanViewProfit(String roleStr) {
        assertCan(roleStr, Permission.VIEW_PROFIT_METRICS);
    }

    public void assertCanManageAccounting(String roleStr) {
        assertCan(roleStr, Permission.ACCOUNTING_MODULE);
    }

    public void assertCanCloseFinancialYear(String roleStr) {
        assertAdmin(roleStr);
    }

    public void assertCanViewTaxReports(String roleStr) {
        assertCan(roleStr, Permission.FINANCIAL_TAX_REPORTS);
    }

    public void assertCanManageSettings(String roleStr) {
        assertCan(roleStr, Permission.SYSTEM_SETTINGS);
    }

    public void assertCanManageBackups(String roleStr) {
        assertCan(roleStr, Permission.DATABASE_BACKUP);
    }

    // --- Password Security Utilities ---

    public String hashPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        return passwordEncoder.encode(rawPassword);
    }

    public boolean verifyPassword(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) return false;
        if (encodedPassword.startsWith("$2a$") || encodedPassword.startsWith("$2b$") || encodedPassword.startsWith("$2y$")) {
            return passwordEncoder.matches(rawPassword, encodedPassword);
        }
        return rawPassword.equals(encodedPassword);
    }
}

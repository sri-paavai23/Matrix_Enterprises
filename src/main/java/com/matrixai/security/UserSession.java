package com.matrixai.security;

import com.matrixai.entity.FinancialYear;
import com.matrixai.entity.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;

/**
 * Singleton holder for the currently authenticated desktop user session.
 * Enforces two distinct roles:
 *   - ADMIN: Complete system and financial access.
 *   - STAFF: Operational POS and inventory access only.
 */
@Component
public class UserSession {

    private User currentUser;
    private FinancialYear activeFinancialYear;
    private Set<String> permissions = Collections.emptySet();

    public void createSession(User user, FinancialYear activeYear) {
        this.currentUser = user;
        this.activeFinancialYear = activeYear;

        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            this.permissions = Set.of(
                "DASHBOARD", "VIEW_REVENUE_CHART", "VIEW_PROFIT_CHART", "VIEW_PROFIT_METRICS",
                "POS_BILLING", "VIEW_REPORTS", "MANAGE_INVENTORY", "VIEW_PURCHASE_COST",
                "PURCHASE_ENTRY", "SALES_RETURN", "VIEW_SCHEDULE_H1",
                "ACCOUNTING", "MANAGE_USERS", "MANAGE_SETTINGS", "DATABASE_BACKUP", "TAX_REPORTS"
            );
        } else {
            // STAFF role: strictly operational access only
            this.permissions = Set.of(
                "DASHBOARD", "VIEW_REVENUE_CHART", "POS_BILLING", "SALES_RETURN", "VIEW_SCHEDULE_H1"
            );
        }
    }

    public void clearSession() {
        this.currentUser = null;
        this.activeFinancialYear = null;
        this.permissions = Collections.emptySet();
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.getRole());
    }

    public boolean isStaff() {
        return currentUser != null && !"ADMIN".equalsIgnoreCase(currentUser.getRole());
    }

    public boolean canViewProfit() {
        return isAdmin();
    }

    public boolean canViewPurchaseCost() {
        return isAdmin();
    }

    public boolean canAccessAccounting() {
        return isAdmin();
    }

    public boolean canAccessReports() {
        return isAdmin();
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public FinancialYear getActiveFinancialYear() {
        return activeFinancialYear;
    }

    public void setActiveFinancialYear(FinancialYear activeFinancialYear) {
        this.activeFinancialYear = activeFinancialYear;
    }

    public boolean hasPermission(String permission) {
        if (currentUser == null) return false;
        if (isAdmin()) return true;
        return permissions.contains(permission);
    }

    public void assertAuthenticated() {
        if (!isAuthenticated()) {
            throw new SecurityException("AUTHENTICATION REQUIRED: Active user session is required to perform this action.");
        }
    }

    public void assertAdmin() {
        assertAuthenticated();
        if (!isAdmin()) {
            throw new SecurityException("ACCESS DENIED: Administrator privileges are required to perform this action.");
        }
    }

    public String getUserDisplayName() {
        return currentUser != null ? currentUser.getName() : "Guest";
    }

    public String getUserRole() {
        return currentUser != null ? (isAdmin() ? "ADMIN" : "STAFF") : "ANONYMOUS";
    }
}

package com.matrixai;

import com.matrixai.security.AccessControlService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Security, RBAC & Two-Role Access Control Tests")
public class SecurityAndRbacTest {

    private final AccessControlService accessControlService = new AccessControlService();

    @Test
    @DisplayName("Verify RBAC permissions for the Two Roles: ADMIN (full) and STAFF (restricted)")
    void testRbacRolePermissions() {
        // ADMIN has all permissions
        for (AccessControlService.Permission perm : AccessControlService.Permission.values()) {
            assertTrue(accessControlService.hasPermission("ADMIN", perm), "ADMIN must have permission: " + perm);
        }

        // STAFF has operational permissions only
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.POS_SALE));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.SALES_RETURN));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_SCHEDULE_H1));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_REVENUE_CHART));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_DAILY_REVENUE_SUMMARY));

        // STAFF is strictly forbidden from financial, profit, purchase, and accounting permissions
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_PROFIT_CHART));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_PROFIT_METRICS));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_PURCHASE_COST));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.PURCHASE_INWARD));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.STOCK_ADJUSTMENT));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.ACCOUNTING_MODULE));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.FINANCIAL_TAX_REPORTS));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.SYSTEM_SETTINGS));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.DATABASE_BACKUP));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.USER_MANAGEMENT));
    }

    @Test
    @DisplayName("Verify assertion guards throw SecurityException on unauthorized access")
    void testAssertionGuards() {
        assertDoesNotThrow(() -> accessControlService.assertCanProcessSale("STAFF"));
        assertDoesNotThrow(() -> accessControlService.assertCanProcessSale("ADMIN"));
        assertDoesNotThrow(() -> accessControlService.assertCanManageAccounting("ADMIN"));
        assertDoesNotThrow(() -> accessControlService.assertCanCloseFinancialYear("ADMIN"));

        SecurityException ex1 = assertThrows(SecurityException.class, () -> {
            accessControlService.assertCanManageAccounting("STAFF");
        });
        assertTrue(ex1.getMessage().contains("ACCESS DENIED"));

        SecurityException ex2 = assertThrows(SecurityException.class, () -> {
            accessControlService.assertCanCloseFinancialYear("STAFF");
        });
        assertTrue(ex2.getMessage().contains("ACCESS DENIED"));

        SecurityException ex3 = assertThrows(SecurityException.class, () -> {
            accessControlService.assertCanViewProfit("STAFF");
        });
        assertTrue(ex3.getMessage().contains("ACCESS DENIED"));

        SecurityException ex4 = assertThrows(SecurityException.class, () -> {
            accessControlService.assertCanViewPurchaseCost("STAFF");
        });
        assertTrue(ex4.getMessage().contains("ACCESS DENIED"));
    }

    @Test
    @DisplayName("Verify BCrypt password hashing and verification")
    void testBcryptPasswordSecurity() {
        String rawPin = "1111";
        String hashed = accessControlService.hashPassword(rawPin);

        assertNotNull(hashed);
        assertTrue(hashed.startsWith("$2a$") || hashed.startsWith("$2b$"));
        assertTrue(accessControlService.verifyPassword(rawPin, hashed));
        assertFalse(accessControlService.verifyPassword("9999", hashed));
    }
}

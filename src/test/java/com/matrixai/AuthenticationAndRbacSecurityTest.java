package com.matrixai;

import com.matrixai.config.SecurityCredentialsConfig;
import com.matrixai.entity.FinancialYear;
import com.matrixai.entity.User;
import com.matrixai.repository.FinancialYearRepository;
import com.matrixai.repository.UserRepository;
import com.matrixai.security.AccessControlService;
import com.matrixai.security.UserSession;
import com.matrixai.service.AccountingService;
import com.matrixai.service.AuthService;
import com.matrixai.service.GstComplianceService;
import com.matrixai.service.PurchaseInwardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("Mandatory Authentication, Two-Role RBAC & Dashboard Security Tests")
public class AuthenticationAndRbacSecurityTest {

    private UserRepository userRepository;
    private FinancialYearRepository financialYearRepository;
    private UserSession userSession;
    private AuthService authService;
    private AccessControlService accessControlService;
    private BCryptPasswordEncoder encoder;

    private User adminUser;
    private User staffUser;
    private FinancialYear testFy;

    @BeforeEach
    void setUp() {
        userRepository = Mockito.mock(UserRepository.class);
        financialYearRepository = Mockito.mock(FinancialYearRepository.class);
        userSession = new UserSession();
        authService = new AuthService(userRepository, financialYearRepository, userSession);
        accessControlService = new AccessControlService();
        encoder = new BCryptPasswordEncoder();

        adminUser = new User();
        adminUser.setId(SecurityCredentialsConfig.ADMIN_USER_ID);
        adminUser.setName("Dr. Sri (Admin)");
        adminUser.setRole("ADMIN");
        adminUser.setPinCode(encoder.encode("9999"));
        adminUser.setActive(true);

        staffUser = new User();
        staffUser.setId(SecurityCredentialsConfig.STAFF_USER_ID);
        staffUser.setName("Rajesh (Staff)");
        staffUser.setRole("STAFF");
        staffUser.setPinCode(encoder.encode("1111"));
        staffUser.setActive(true);

        testFy = new FinancialYear();
        testFy.setId("fy_2026_2027");
        testFy.setName("2026-27");
        testFy.setActive(true);

        when(financialYearRepository.findByIsActiveTrue()).thenReturn(Optional.of(testFy));
        when(userRepository.findById(SecurityCredentialsConfig.ADMIN_USER_ID)).thenReturn(Optional.of(adminUser));
        when(userRepository.findById(SecurityCredentialsConfig.STAFF_USER_ID)).thenReturn(Optional.of(staffUser));
    }

    @Test
    @DisplayName("Scenario 1: Launch application without login - Must be in unauthenticated state")
    void test1_LaunchWithoutLogin_MustBeUnauthenticated() {
        assertFalse(userSession.isAuthenticated(), "On startup, userSession must be unauthenticated");
        assertEquals("Guest", userSession.getUserDisplayName());
        assertEquals("ANONYMOUS", userSession.getUserRole());
    }

    @Test
    @DisplayName("Scenario 2: Attempt to access internal module without authentication - Must be rejected")
    void test2_AccessModuleWithoutAuth_MustBeRejected() {
        assertThrows(SecurityException.class, () -> userSession.assertAuthenticated(),
                "Access without authentication must throw SecurityException");
        assertThrows(SecurityException.class, () -> userSession.assertAdmin(),
                "Access to Admin features without authentication must throw SecurityException");
    }

    @Test
    @DisplayName("Scenario 3: Admin login - Grants full access")
    void test3_AdminLogin_GrantsFullAccess() {
        boolean loginOk = authService.authenticateWithPin(SecurityCredentialsConfig.ADMIN_USER_ID, "9999");
        assertTrue(loginOk, "Admin login with correct PIN must succeed");
        assertTrue(userSession.isAuthenticated());
        assertTrue(userSession.isAdmin());
        assertFalse(userSession.isStaff());
        assertEquals("ADMIN", userSession.getUserRole());

        // Admin has all permissions
        assertTrue(userSession.canViewProfit());
        assertTrue(userSession.canViewPurchaseCost());
        assertTrue(userSession.canAccessAccounting());
        assertTrue(userSession.canAccessReports());
        for (AccessControlService.Permission p : AccessControlService.Permission.values()) {
            assertTrue(accessControlService.hasPermission("ADMIN", p));
        }
    }

    @Test
    @DisplayName("Scenario 4: Staff login - Restricted access only")
    void test4_StaffLogin_RestrictedAccess() {
        boolean loginOk = authService.authenticateWithPin(SecurityCredentialsConfig.STAFF_USER_ID, "1111");
        assertTrue(loginOk, "Staff login with correct PIN must succeed");
        assertTrue(userSession.isAuthenticated());
        assertFalse(userSession.isAdmin());
        assertTrue(userSession.isStaff());
        assertEquals("STAFF", userSession.getUserRole());

        // Operational permissions allowed
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.POS_SALE));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.SALES_RETURN));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_SCHEDULE_H1));
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_REVENUE_CHART));
    }

    @Test
    @DisplayName("Scenario 5: Admin dashboard - Revenue and profit charts visible")
    void test5_AdminDashboard_RevenueAndProfitChartsVisible() {
        authService.authenticateWithPin(SecurityCredentialsConfig.ADMIN_USER_ID, "9999");
        assertTrue(userSession.canViewProfit(), "Admin must be authorized to view profit charts and metrics");
        assertTrue(accessControlService.hasPermission("ADMIN", AccessControlService.Permission.VIEW_PROFIT_CHART));
        assertTrue(accessControlService.hasPermission("ADMIN", AccessControlService.Permission.VIEW_REVENUE_CHART));
    }

    @Test
    @DisplayName("Scenario 6: Staff dashboard - Revenue chart ONLY, profit chart hidden & restricted")
    void test6_StaffDashboard_RevenueChartOnly() {
        authService.authenticateWithPin(SecurityCredentialsConfig.STAFF_USER_ID, "1111");
        assertFalse(userSession.canViewProfit(), "Staff must NOT be authorized to view profit metrics");
        assertTrue(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_REVENUE_CHART));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_PROFIT_CHART));
        assertFalse(accessControlService.hasPermission("STAFF", AccessControlService.Permission.VIEW_PROFIT_METRICS));
    }

    @Test
    @DisplayName("Scenario 7: Staff opens Purchase Invoice Details - Access Denied")
    void test7_StaffOpensPurchaseInvoiceDetails_AccessDenied() {
        authService.authenticateWithPin(SecurityCredentialsConfig.STAFF_USER_ID, "1111");
        assertFalse(userSession.canViewPurchaseCost());
        assertThrows(SecurityException.class, () -> accessControlService.assertCanInwardPurchase("STAFF"));
        assertThrows(SecurityException.class, () -> accessControlService.assertCanViewPurchaseCost("STAFF"));
    }

    @Test
    @DisplayName("Scenario 8: Staff opens Profit Details - Access Denied")
    void test8_StaffOpensProfitDetails_AccessDenied() {
        authService.authenticateWithPin(SecurityCredentialsConfig.STAFF_USER_ID, "1111");
        assertThrows(SecurityException.class, () -> accessControlService.assertCanViewProfit("STAFF"));
    }

    @Test
    @DisplayName("Scenario 9: Staff opens Accounts Tab - Access Denied")
    void test9_StaffOpensAccountsTab_AccessDenied() {
        authService.authenticateWithPin(SecurityCredentialsConfig.STAFF_USER_ID, "1111");
        assertFalse(userSession.canAccessAccounting());
        assertThrows(SecurityException.class, () -> accessControlService.assertCanManageAccounting("STAFF"));
    }

    @Test
    @DisplayName("Scenario 10: Staff attempts to access restricted reports - Access Denied")
    void test10_StaffAttemptsToAccessRestrictedReports_AccessDenied() {
        authService.authenticateWithPin(SecurityCredentialsConfig.STAFF_USER_ID, "1111");
        assertFalse(userSession.canAccessReports());
        assertThrows(SecurityException.class, () -> accessControlService.assertCanViewTaxReports("STAFF"));
    }

    @Test
    @DisplayName("Scenario 11: Logout - Session cleared and returns to login state")
    void test11_Logout_SessionCleared() {
        authService.authenticateWithPin(SecurityCredentialsConfig.ADMIN_USER_ID, "9999");
        assertTrue(userSession.isAuthenticated());

        authService.logout();
        assertFalse(userSession.isAuthenticated(), "Session must be cleared on logout");
        assertNull(userSession.getCurrentUser());
        assertEquals("ANONYMOUS", userSession.getUserRole());
    }

    @Test
    @DisplayName("Scenario 12: Restart application - Authentication required again")
    void test12_RestartApplication_FreshAuthenticationRequired() {
        authService.authenticateWithPin(SecurityCredentialsConfig.ADMIN_USER_ID, "9999");
        assertTrue(userSession.isAuthenticated());

        // Simulate app restart by instantiating fresh UserSession
        UserSession freshRestartSession = new UserSession();
        assertFalse(freshRestartSession.isAuthenticated(), "On fresh restart, session must be completely unauthenticated");
    }

    @Test
    @DisplayName("Scenario 13: Invalid password or inactive account - Login rejected")
    void test13_InvalidPasswordOrInactive_LoginRejected() {
        // Wrong password
        boolean wrongPin = authService.authenticateWithPin(SecurityCredentialsConfig.ADMIN_USER_ID, "0000");
        assertFalse(wrongPin, "Login with invalid password must be rejected");
        assertFalse(userSession.isAuthenticated());

        // Inactive account
        User inactiveUser = new User();
        inactiveUser.setId("usr_inactive");
        inactiveUser.setName("Deactivated Cashier");
        inactiveUser.setRole("STAFF");
        inactiveUser.setPinCode(encoder.encode("1234"));
        inactiveUser.setActive(false);
        when(userRepository.findById("usr_inactive")).thenReturn(Optional.of(inactiveUser));

        boolean inactiveLogin = authService.authenticateWithPin("usr_inactive", "1234");
        assertFalse(inactiveLogin, "Login with deactivated user must be rejected");
        assertFalse(userSession.isAuthenticated());
    }
}

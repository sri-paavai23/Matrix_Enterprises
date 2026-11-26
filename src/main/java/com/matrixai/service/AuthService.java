package com.matrixai.service;

import com.matrixai.config.SecurityCredentialsConfig;
import com.matrixai.entity.FinancialYear;
import com.matrixai.entity.User;
import com.matrixai.repository.FinancialYearRepository;
import com.matrixai.repository.UserRepository;
import com.matrixai.security.UserSession;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final FinancialYearRepository financialYearRepository;
    private final UserSession userSession;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository userRepository,
                       FinancialYearRepository financialYearRepository,
                       UserSession userSession) {
        this.userRepository = userRepository;
        this.financialYearRepository = financialYearRepository;
        this.userSession = userSession;
    }

    /**
     * Synchronizes source-level credentials on application boot.
     * Ensures exactly two roles (ADMIN and STAFF) exist, updates hashes from SecurityCredentialsConfig,
     * and guarantees no plaintext passwords remain in the database.
     */
    @PostConstruct
    @Transactional
    public void syncConfiguredCredentials() {
        log.info("Synchronizing source-configured credentials and normalizing user roles...");

        // 1. Ensure or update Master Admin
        Optional<User> masterAdminOpt = userRepository.findById(SecurityCredentialsConfig.ADMIN_USER_ID);
        if (masterAdminOpt.isEmpty()) {
            masterAdminOpt = userRepository.findAll().stream()
                    .filter(u -> "ADMIN".equalsIgnoreCase(u.getRole()))
                    .findFirst();
        }

        User adminUser;
        if (masterAdminOpt.isPresent()) {
            adminUser = masterAdminOpt.get();
        } else {
            adminUser = new User();
            adminUser.setId(SecurityCredentialsConfig.ADMIN_USER_ID);
            adminUser.setCreatedAt(LocalDateTime.now());
        }
        adminUser.setName(SecurityCredentialsConfig.ADMIN_USER_NAME);
        adminUser.setRole("ADMIN");
        adminUser.setPinCode(SecurityCredentialsConfig.ADMIN_PASSWORD_HASH);
        adminUser.setActive(true);
        userRepository.save(adminUser);

        // 2. Ensure or update Master Staff
        Optional<User> masterStaffOpt = userRepository.findById(SecurityCredentialsConfig.STAFF_USER_ID);
        if (masterStaffOpt.isEmpty()) {
            masterStaffOpt = userRepository.findAll().stream()
                    .filter(u -> "STAFF".equalsIgnoreCase(u.getRole()) || "CASHIER".equalsIgnoreCase(u.getRole()))
                    .findFirst();
        }

        User staffUser;
        if (masterStaffOpt.isPresent()) {
            staffUser = masterStaffOpt.get();
        } else {
            staffUser = new User();
            staffUser.setId(SecurityCredentialsConfig.STAFF_USER_ID);
            staffUser.setCreatedAt(LocalDateTime.now());
        }
        staffUser.setName(SecurityCredentialsConfig.STAFF_USER_NAME);
        staffUser.setRole("STAFF");
        staffUser.setPinCode(SecurityCredentialsConfig.STAFF_PASSWORD_HASH);
        staffUser.setActive(true);
        userRepository.save(staffUser);

        // 3. Normalize all other database users to the two-role system and ensure BCrypt hashing
        List<User> allUsers = userRepository.findAll();
        for (User u : allUsers) {
            boolean modified = false;

            // Enforce two roles: ADMIN or STAFF
            if (!"ADMIN".equalsIgnoreCase(u.getRole()) && !"STAFF".equalsIgnoreCase(u.getRole())) {
                u.setRole("STAFF");
                modified = true;
            } else if ("ADMIN".equalsIgnoreCase(u.getRole()) && !"ADMIN".equals(u.getRole())) {
                u.setRole("ADMIN");
                modified = true;
            }

            // Ensure pinCode is a valid BCrypt hash ($2a$, $2b$, or $2y$)
            String currentPin = u.getPinCode();
            if (currentPin != null && !currentPin.startsWith("$2a$") && !currentPin.startsWith("$2b$") && !currentPin.startsWith("$2y$")) {
                u.setPinCode(passwordEncoder.encode(currentPin));
                modified = true;
                log.info("Securely migrated user '{}' password to BCrypt hash.", u.getName());
            }

            if (modified) {
                userRepository.save(u);
            }
        }

        log.info("Credential synchronization complete. Two-role RBAC active (ADMIN & STAFF).");
    }

    public List<User> getActiveUsers() {
        return userRepository.findAll().stream()
                .filter(User::isActive)
                .toList();
    }

    public boolean authenticateWithPin(String userId, String pin) {
        if (userId == null || pin == null || pin.trim().isEmpty()) {
            log.warn("Authentication rejected: Empty userId or pin provided");
            return false;
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            log.warn("Authentication rejected: User ID '{}' not found", userId);
            return false;
        }

        User user = userOpt.get();
        if (!user.isActive()) {
            log.warn("Authentication rejected: User '{}' is deactivated", user.getName());
            return false;
        }

        String storedPinHash = user.getPinCode();
        boolean valid = false;

        if (storedPinHash != null) {
            try {
                if (storedPinHash.startsWith("$2a$") || storedPinHash.startsWith("$2b$") || storedPinHash.startsWith("$2y$")) {
                    valid = passwordEncoder.matches(pin, storedPinHash);
                } else {
                    valid = storedPinHash.equals(pin);
                }
            } catch (Exception e) {
                log.error("Error during password verification for user {}", user.getName(), e);
                valid = false;
            }
        }

        if (valid) {
            FinancialYear fy = getOrCreateActiveFinancialYear();
            userSession.createSession(user, fy);
            log.info("User '{}' [{}] authenticated successfully. Session created.", user.getName(), user.getRole());
            return true;
        }

        log.warn("Authentication failed: Invalid credentials for user '{}'", user.getName());
        return false;
    }

    public FinancialYear getOrCreateActiveFinancialYear() {
        return financialYearRepository.findByIsActiveTrue()
                .orElseGet(() -> {
                    LocalDate now = LocalDate.now();
                    int startYear = (now.getMonthValue() >= 4) ? now.getYear() : now.getYear() - 1;
                    String name = "FY " + startYear + "-" + (startYear + 1);

                    FinancialYear fy = new FinancialYear();
                    fy.setId("fy_" + System.currentTimeMillis());
                    fy.setName(name);
                    fy.setStartDate(LocalDate.of(startYear, 4, 1));
                    fy.setEndDate(LocalDate.of(startYear + 1, 3, 31));
                    fy.setActive(true);
                    fy.setClosed(false);
                    return financialYearRepository.save(fy);
                });
    }

    public void logout() {
        if (userSession.isAuthenticated()) {
            log.info("Logging out user '{}'", userSession.getUserDisplayName());
        }
        userSession.clearSession();
    }
}

package com.matrixai.config;

import org.springframework.context.annotation.Configuration;

/**
 * ==============================================================================
 * MATRIX PHARMACY ERP - SOURCE-LEVEL CREDENTIAL CONFIGURATION
 * ==============================================================================
 * This configuration class defines the official, administrator-controlled
 * BCrypt password hashes for ADMIN and STAFF roles.
 *
 * HOW TO CHANGE PASSWORDS DIRECTLY IN SOURCE CODE:
 * ------------------------------------------------------------------------------
 * 1. Plaintext passwords are NEVER stored in code or in the database.
 * 2. To change a password, generate a new BCrypt hash using the helper main()
 * method at the bottom of this file, or using standard BCrypt with strength 10.
 * 3. Replace the respective hash constant below:
 * - ADMIN_PASSWORD_HASH for the Administrator (Default PIN: 9999 or admin123)
 * - STAFF_PASSWORD_HASH for Staff / Cashiers (Default PIN: 1111 or staff123)
 * 4. Rebuild or restart the application.
 * On startup, AuthService automatically synchronizes and updates the database
 * user records with the newly configured hash.
 * 5. Users cannot change, reset, or override passwords through the application
 * UI.
 * ==============================================================================
 */
@Configuration
public class SecurityCredentialsConfig {

    // Default Administrator BCrypt Hash (Default PIN: 9999)
    public static final String ADMIN_PASSWORD_HASH = "$2a$10$ArG8xrzApyjrzp5tXeKLi.ZAg2Q9ZkLLcmEKnFo7qFoedZJRGI9Nu";

    // Default Staff BCrypt Hash (Default PIN: 1111)
    public static final String STAFF_PASSWORD_HASH = "$2a$10$MKEkEUXAgWUSaWlVUfqUcO/uZNUTw1/b1nAjKoOkJf80Yqk6tmtWi";

    // Standard Accounts
    public static final String ADMIN_USER_ID = "usr_admin_master";
    public static final String ADMIN_USER_NAME = "Administrator";

    public static final String STAFF_USER_ID = "usr_staff_counter";
    public static final String STAFF_USER_NAME = "Staff Cashier";

    /**
     * Helper utility to generate BCrypt hashes for updating credentials in source
     * code.
     * Execute this method to obtain hash strings to paste above.
     */
    public static void main(String[] args) {
        org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        String newAdminPin = "9999";
        String newStaffPin = "1111";

        System.out.println("Generated BCrypt Hash for Admin ('" + newAdminPin + "'): " + encoder.encode(newAdminPin));
        System.out.println("Generated BCrypt Hash for Staff ('" + newStaffPin + "'): " + encoder.encode(newStaffPin));
    }
}

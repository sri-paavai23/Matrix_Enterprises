package com.matrixai.service;

import com.matrixai.entity.AuditLog;
import com.matrixai.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private final AuditLogRepository auditLogRepository;

    @Value("${pharmacy.backup.dir:backups}")
    private String backupDirectoryPath;

    public BackupService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public static class BackupMetadata {
        public final String fileName;
        public final String filePath;
        public final long fileSizeBytes;
        public final String sha256Checksum;
        public final LocalDateTime createdAt;
        public final boolean isValid;

        public BackupMetadata(String fileName, String filePath, long fileSizeBytes,
                              String sha256Checksum, LocalDateTime createdAt, boolean isValid) {
            this.fileName = fileName;
            this.filePath = filePath;
            this.fileSizeBytes = fileSizeBytes;
            this.sha256Checksum = sha256Checksum;
            this.createdAt = createdAt;
            this.isValid = isValid;
        }
    }

    /**
     * Compute SHA-256 hex checksum for a given file.
     */
    public String computeSha256Checksum(Path filePath) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream is = Files.newInputStream(filePath)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        byte[] hash = digest.digest();
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    /**
     * Create verified snapshot backup with manifest & SHA-256 checksum
     */
    public BackupMetadata createSnapshotBackup(String backupContent, String actorId, String actorName, String actorRole) throws IOException, NoSuchAlgorithmException {
        Path backupDir = Paths.get(backupDirectoryPath);
        if (!Files.exists(backupDir)) {
            Files.createDirectories(backupDir);
        }

        String timestamp = LocalDateTime.now().format(FILE_DATE_FMT);
        String fileName = "pharmacy_db_backup_" + timestamp + ".json";
        Path backupFile = backupDir.resolve(fileName);

        Files.writeString(backupFile, backupContent);

        String checksum = computeSha256Checksum(backupFile);
        long size = Files.size(backupFile);

        // Write checksum manifest file alongside
        Path manifestFile = backupDir.resolve(fileName + ".sha256");
        Files.writeString(manifestFile, checksum + " *" + fileName);

        if (auditLogRepository != null) {
            AuditLog audit = new AuditLog();
            audit.setId(UUID.randomUUID().toString());
            audit.setAction("DATABASE_BACKUP_CREATED");
            audit.setEntityType("DATABASE");
            audit.setEntityId(fileName);
            audit.setActorId(actorId);
            audit.setActorName(actorName);
            audit.setActorRole(actorRole);
            audit.setReason("On-demand checksum-verified database backup created");
            audit.setDetails(String.format("{\"file\":\"%s\",\"bytes\":%d,\"sha256\":\"%s\"}", fileName, size, checksum));
            audit.setTimestamp(LocalDateTime.now());
            auditLogRepository.save(audit);
        }

        log.info("Backup created successfully: {} (SHA-256: {})", fileName, checksum);
        return new BackupMetadata(fileName, backupFile.toAbsolutePath().toString(), size, checksum, LocalDateTime.now(), true);
    }

    /**
     * Verify backup file integrity against stored or expected SHA-256 checksum.
     */
    public boolean verifyBackupIntegrity(Path backupFile, String expectedChecksum) {
        try {
            if (!Files.exists(backupFile)) return false;
            String actualChecksum = computeSha256Checksum(backupFile);
            return actualChecksum.equalsIgnoreCase(expectedChecksum);
        } catch (Exception e) {
            log.error("Failed to verify backup integrity for {}: {}", backupFile, e.getMessage());
            return false;
        }
    }

    /**
     * List all available backups in the backup directory with integrity check.
     */
    public List<BackupMetadata> listBackups() {
        List<BackupMetadata> list = new ArrayList<>();
        Path backupDir = Paths.get(backupDirectoryPath);
        if (!Files.exists(backupDir)) return list;

        File[] files = backupDir.toFile().listFiles((dir, name) -> name.endsWith(".json") || name.endsWith(".sql"));
        if (files == null) return list;

        for (File f : files) {
            try {
                Path p = f.toPath();
                String checksum = computeSha256Checksum(p);
                Path manifest = p.resolveSibling(f.getName() + ".sha256");
                boolean valid = true;
                if (Files.exists(manifest)) {
                    String stored = Files.readString(manifest).trim().split("\\s+")[0];
                    valid = stored.equalsIgnoreCase(checksum);
                }
                list.add(new BackupMetadata(f.getName(), f.getAbsolutePath(), f.length(), checksum,
                        LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(f.lastModified()), java.time.ZoneId.systemDefault()),
                        valid));
            } catch (Exception e) {
                log.warn("Error inspecting backup file: {}", f.getName());
            }
        }

        list.sort(Comparator.comparing((BackupMetadata b) -> b.createdAt).reversed());
        return list;
    }
}


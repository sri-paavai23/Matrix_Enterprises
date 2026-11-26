package com.matrixai.service;

import com.matrixai.entity.AuditLog;
import com.matrixai.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog logAction(String action, String entityType, String entityId,
                              String actorId, String actorName, String actorRole,
                              String reason, String details) {
        AuditLog log = new AuditLog();
        log.setId(UUID.randomUUID().toString());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setActorId(actorId != null ? actorId : "SYSTEM");
        log.setActorName(actorName != null ? actorName : "System Engine");
        log.setActorRole(actorRole != null ? actorRole : "SYSTEM");
        log.setReason(reason);
        log.setDetails(details);
        log.setTimestamp(LocalDateTime.now());
        return auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> findRecentLogs(int limit) {
        return auditLogRepository.findAll().stream()
                .sorted(Comparator.comparing(AuditLog::getTimestamp).reversed())
                .limit(limit)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLog> findByEntityType(String entityType) {
        return auditLogRepository.findAll().stream()
                .filter(l -> entityType != null && entityType.equalsIgnoreCase(l.getEntityType()))
                .sorted(Comparator.comparing(AuditLog::getTimestamp).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLog> findByAction(String action) {
        return auditLogRepository.findAll().stream()
                .filter(l -> action != null && action.equalsIgnoreCase(l.getAction()))
                .sorted(Comparator.comparing(AuditLog::getTimestamp).reversed())
                .toList();
    }
}


package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditlog", indexes = {
    @Index(name = "AuditLog_action_idx", columnList = "action"),
    @Index(name = "AuditLog_entity_idx", columnList = "entityType, entityId"),
    @Index(name = "AuditLog_actor_idx", columnList = "actorId"),
    @Index(name = "AuditLog_timestamp_idx", columnList = "timestamp")
})
public class AuditLog {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "actorId")
    private String actorId;

    @Column(name = "actorName")
    private String actorName;

    @Column(name = "actorRole")
    private String actorRole;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "entityType", nullable = false)
    private String entityType;

    @Column(name = "entityId")
    private String entityId;

    @Lob
    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Lob
    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "ipAddress")
    private String ipAddress;

    @Column(name = "correlationId")
    private String correlationId;

    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime timestamp = LocalDateTime.now();

    public AuditLog() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }
    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }
    public String getActorRole() { return actorRole; }
    public void setActorRole(String actorRole) { this.actorRole = actorRole; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}


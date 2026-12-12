package com.laawe.purchasing.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogRequest {
    private UUID auditLogIdf;
    private String auditLogTableName;
    private String auditLogServiceName;

    /* Data */
    private String auditLogAction;
    private UUID auditLogRecordIdf;
    private Map<String, Object> auditLogOldData;
    private Map<String, Object> auditLogNewData;
    private String auditLogFieldName;
    private LocalDateTime auditLogChangedAt;
    private String auditLogDescription;

    /* User data */
    private String auditLogIpAddress;
    private String auditLogUserAgent;
    private UUID auditLogRoleId;
    private String auditLogRoleName;
    private UUID auditLogUserId;
    private String auditLogUsername;
    private String auditLogUserFullName;
}

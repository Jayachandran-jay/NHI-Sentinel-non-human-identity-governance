package com.nhisentinel.audit.service;

import com.nhisentinel.audit.dto.AuditEventResponse;
import com.nhisentinel.audit.entity.AuditEvent;
import com.nhisentinel.audit.repository.AuditEventRepository;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.security.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional
    public void record(UUID organizationId, UUID actorUserId, String actorEmail,
                       String action, String targetType, String targetId,
                       String outcome, Map<String, Object> details) {
        AuditEvent event = new AuditEvent();
        event.setOrganizationId(organizationId);
        event.setActorUserId(actorUserId);
        event.setActorEmail(actorEmail);
        event.setAction(action);
        event.setTargetType(targetType);
        event.setTargetId(targetId);
        event.setOutcome(outcome);
        event.setDetails(details != null ? details : Map.of());
        auditEventRepository.save(event);
    }

    @Transactional
    public void recordCurrentActor(String action, String targetType, String targetId,
                                   String outcome, Map<String, Object> details) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        record(principal.organizationId(), principal.userId(), principal.email(),
                action, targetType, targetId, outcome, details);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditEventResponse> listEvents(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        var result = auditEventRepository.findByOrganizationIdOrderByCreatedAtDesc(
                orgId, PageRequest.of(Math.max(page, 0), clampedSize)
        );
        return PageResponse.from(result.map(AuditEventResponse::from));
    }
}


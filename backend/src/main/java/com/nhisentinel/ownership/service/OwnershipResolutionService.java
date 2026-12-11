package com.nhisentinel.ownership.service;

import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import com.nhisentinel.ownership.entity.OwnershipRecord;
import com.nhisentinel.ownership.entity.WorkloadAssociation;
import com.nhisentinel.ownership.repository.OwnershipRecordRepository;
import com.nhisentinel.ownership.repository.WorkloadAssociationRepository;
import com.nhisentinel.risk.service.RiskAssessmentService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class OwnershipResolutionService {

    private final OwnershipRecordRepository ownershipRepository;
    private final WorkloadAssociationRepository workloadRepository;
    private final NhiIdentityRepository identityRepository;
    private final AuditService auditService;
    private final RiskAssessmentService riskAssessmentService;

    public OwnershipResolutionService(
            OwnershipRecordRepository ownershipRepository,
            WorkloadAssociationRepository workloadRepository,
            NhiIdentityRepository identityRepository,
            AuditService auditService,
            @Lazy RiskAssessmentService riskAssessmentService) {
        this.ownershipRepository = ownershipRepository;
        this.workloadRepository = workloadRepository;
        this.identityRepository = identityRepository;
        this.auditService = auditService;
        this.riskAssessmentService = riskAssessmentService;
    }

    @Transactional
    public void resolveInferredOwnership(NhiIdentity identity) {
        UUID orgId = identity.getOrganizationId();
        UUID identityId = identity.getId();

        // Refresh workload associations from discovery metadata
        workloadRepository.deleteByOrganizationIdAndIdentityId(orgId, identityId);
        List<WorkloadAssociation> workloads = extractWorkloads(identity);
        if (!workloads.isEmpty()) {
            workloadRepository.saveAll(workloads);
            if (identity.getWorkloadAssociation() == null || identity.getWorkloadAssociation().isBlank()) {
                identity.setWorkloadAssociation(workloads.get(0).getWorkloadName());
                identity = identityRepository.save(identity);
        riskAssessmentService.assessIdentityInternal(identity);
            }
        }

        // Remove stale inferred records before recomputing; never delete VERIFIED ownership
        ownershipRepository.deleteByOrganizationIdAndIdentityIdAndOwnershipType(orgId, identityId, "INFERRED");

        InferredCandidate candidate = inferFromHierarchy(identity, workloads);
        if (candidate != null) {
            OwnershipRecord record = new OwnershipRecord();
            record.setOrganizationId(orgId);
            record.setIdentityId(identityId);
            record.setOwnershipType("INFERRED");
            record.setResolutionSource(candidate.source());
            record.setOwnerName(candidate.ownerName());
            record.setOwnerEmail(candidate.ownerEmail());
            record.setConfidenceScore(candidate.confidence());
            record.setEvidence(candidate.evidence());
            ownershipRepository.save(record);
        }
    }

    @Transactional
    public OwnershipRecord assignVerifiedOwner(UUID identityId, String ownerName, String ownerEmail, String workloadName) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        NhiIdentity identity = identityRepository.findByIdAndOrganizationId(identityId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Non-human identity not found"));

        ownershipRepository.deleteByOrganizationIdAndIdentityIdAndOwnershipType(orgId, identityId, "VERIFIED");

        OwnershipRecord verified = new OwnershipRecord();
        verified.setOrganizationId(orgId);
        verified.setIdentityId(identityId);
        verified.setOwnershipType("VERIFIED");
        verified.setResolutionSource("ADMIN_ASSIGNMENT");
        verified.setOwnerName(ownerName.trim());
        verified.setOwnerEmail(ownerEmail != null && !ownerEmail.isBlank() ? ownerEmail.trim() : null);
        verified.setConfidenceScore(new BigDecimal("100.00"));
        verified.setVerifiedByUserId(principal.userId());
        verified.setVerifiedAt(Instant.now());
        verified.setEvidence(Map.of("assignedBy", principal.email()));
        verified = ownershipRepository.save(verified);

        identity.setOwnerName(verified.getOwnerName());
        identity.setOwnerEmail(verified.getOwnerEmail());
        if (workloadName != null && !workloadName.isBlank()) {
            identity.setWorkloadAssociation(workloadName.trim());
        }
        if (identity.getLifecycleState() == LifecycleState.DISCOVERED) {
            identity.setLifecycleState(LifecycleState.CLASSIFIED);
        }
        identity = identityRepository.save(identity);
        riskAssessmentService.assessIdentityInternal(identity);

        auditService.recordCurrentActor(
                "OWNERSHIP_VERIFIED",
                "NHI_IDENTITY",
                identityId.toString(),
                "SUCCESS",
                Map.of("ownerName", verified.getOwnerName(), "ownerEmail", String.valueOf(verified.getOwnerEmail()))
        );

        return verified;
    }

    @Transactional(readOnly = true)
    public List<OwnershipRecord> getOwnershipHistory(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return ownershipRepository.findByOrganizationIdAndIdentityIdOrderByUpdatedAtDesc(orgId, identityId);
    }

    @Transactional(readOnly = true)
    public boolean hasVerifiedOwner(UUID organizationId, UUID identityId) {
        return ownershipRepository.findFirstByOrganizationIdAndIdentityIdAndOwnershipType(
                organizationId, identityId, "VERIFIED"
        ).isPresent();
    }

    @SuppressWarnings("unchecked")
    private List<WorkloadAssociation> extractWorkloads(NhiIdentity identity) {
        List<WorkloadAssociation> list = new ArrayList<>();
        Map<String, Object> discovery = identity.getDiscoveryMetadata();
        if (discovery == null) return list;

        Object profilesObj = discovery.get("instanceProfiles");
        if (profilesObj instanceof List<?> profiles) {
            for (Object p : profiles) {
                String arn = String.valueOf(p);
                String name = arn.contains("/") ? arn.substring(arn.lastIndexOf('/') + 1) : arn;
                WorkloadAssociation wa = new WorkloadAssociation();
                wa.setOrganizationId(identity.getOrganizationId());
                wa.setIdentityId(identity.getId());
                wa.setWorkloadName(name);
                wa.setWorkloadType("EC2_INSTANCE_PROFILE");
                wa.setResourceIdentifier(arn);
                wa.setAssociationSource("CLOUD_RESOURCE_ASSOCIATION");
                wa.setConfidenceScore(new BigDecimal("85.00"));
                wa.setMetadata(Map.of("instanceProfileArn", arn));
                list.add(wa);
            }
        }

        Map<String, String> tags = extractTags(discovery);
        String appTag = firstNonBlank(tags.get("Application"), tags.get("Service"), tags.get("Workload"), tags.get("App"));
        if (appTag != null) {
            WorkloadAssociation wa = new WorkloadAssociation();
            wa.setOrganizationId(identity.getOrganizationId());
            wa.setIdentityId(identity.getId());
            wa.setWorkloadName(appTag);
            wa.setWorkloadType("TAGGED_APPLICATION");
            wa.setAssociationSource("RESOURCE_TAGS");
            wa.setConfidenceScore(new BigDecimal("75.00"));
            wa.setMetadata(Map.of("tagValue", appTag));
            list.add(wa);
        }

        return list;
    }

    private InferredCandidate inferFromHierarchy(NhiIdentity identity, List<WorkloadAssociation> workloads) {
        Map<String, String> tags = extractTags(identity.getDiscoveryMetadata());
        String nameLower = identity.getDisplayName().toLowerCase(Locale.ROOT);

        // Tier 2: Cloud resource association
        if (!workloads.isEmpty() && "CLOUD_RESOURCE_ASSOCIATION".equals(workloads.get(0).getAssociationSource())) {
            return new InferredCandidate(
                    "CLOUD_RESOURCE_ASSOCIATION",
                    workloads.get(0).getWorkloadName() + " (EC2 Workload)",
                    null,
                    new BigDecimal("75.00"),
                    Map.of("instanceProfile", workloads.get(0).getResourceIdentifier())
            );
        }

        // Tier 3: Application / workload registry tag
        String appTag = firstNonBlank(tags.get("Application"), tags.get("Service"), tags.get("Workload"));
        if (appTag != null) {
            return new InferredCandidate(
                    "WORKLOAD_REGISTRY",
                    appTag + " Maintainers",
                    tags.get("OwnerEmail"),
                    new BigDecimal("70.00"),
                    Map.of("applicationTag", appTag)
            );
        }

        // Tier 4: CI/CD metadata
        if (nameLower.contains("github") || nameLower.contains("gitlab") || nameLower.contains("jenkins")
                || nameLower.startsWith("ci-") || nameLower.contains("terraform")) {
            return new InferredCandidate(
                    "CICD_METADATA",
                    "DevOps / CI-CD Automation",
                    null,
                    new BigDecimal("65.00"),
                    Map.of("matchedPattern", identity.getDisplayName())
            );
        }

        // Tier 5: Cloud resource tags
        String ownerTag = firstNonBlank(tags.get("Owner"), tags.get("Team"), tags.get("Maintainer"), tags.get("owner"));
        if (ownerTag != null) {
            return new InferredCandidate(
                    "RESOURCE_TAGS",
                    ownerTag,
                    firstNonBlank(tags.get("OwnerEmail"), tags.get("owner_email")),
                    new BigDecimal("70.00"),
                    Map.of("ownerTag", ownerTag)
            );
        }

        // Tier 6: Naming conventions (<team>-<service>-role)
        String[] parts = identity.getDisplayName().split("[-_]");
        if (parts.length >= 2 && parts[0].length() >= 2) {
            return new InferredCandidate(
                    "NAMING_CONVENTION",
                    parts[0] + " team (inferred)",
                    null,
                    new BigDecimal("45.00"),
                    Map.of("prefix", parts[0])
            );
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> extractTags(Map<String, Object> discovery) {
        if (discovery == null) return Map.of();
        Object tagsObj = discovery.get("tags");
        if (tagsObj instanceof Map<?, ?> rawMap) {
            Map<String, String> out = new LinkedHashMap<>();
            rawMap.forEach((k, v) -> {
                if (k != null && v != null) out.put(String.valueOf(k), String.valueOf(v));
            });
            return out;
        }
        return Map.of();
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }

    private record InferredCandidate(
            String source,
            String ownerName,
            String ownerEmail,
            BigDecimal confidence,
            Map<String, Object> evidence
    ) {}
}


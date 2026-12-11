package com.nhisentinel.discovery.service;

import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.cloudaccount.dto.ScanJobResponse;
import com.nhisentinel.cloudaccount.entity.CloudAccount;
import com.nhisentinel.cloudaccount.entity.CloudConnection;
import com.nhisentinel.cloudaccount.entity.ConnectionStatus;
import com.nhisentinel.cloudaccount.entity.ScanJob;
import com.nhisentinel.cloudaccount.repository.CloudAccountRepository;
import com.nhisentinel.cloudaccount.repository.CloudConnectionRepository;
import com.nhisentinel.cloudaccount.repository.ScanJobRepository;
import com.nhisentinel.common.exception.ConflictException;
import com.nhisentinel.common.exception.DomainException;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.connector.CloudIdentityDiscoveryConnector;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.ConnectionValidationRequest;
import com.nhisentinel.connector.DiscoveredIdentityRecord;
import com.nhisentinel.connector.DiscoveryBatchResult;
import com.nhisentinel.inventory.entity.IdentityObservation;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.repository.IdentityObservationRepository;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import com.nhisentinel.normalization.IdentityNormalizer;
import com.nhisentinel.normalization.NormalizedIdentity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DiscoveryService {

    private final CloudAccountRepository accountRepository;
    private final CloudConnectionRepository connectionRepository;
    private final ScanJobRepository scanJobRepository;
    private final NhiIdentityRepository identityRepository;
    private final IdentityObservationRepository observationRepository;
    private final IdentityNormalizer normalizer;
    private final AuditService auditService;
    private final List<CloudIdentityDiscoveryConnector> connectors;
    private final com.nhisentinel.ownership.service.OwnershipResolutionService ownershipService;
    private final com.nhisentinel.permission.service.PermissionAnalysisService permissionService;
    private final com.nhisentinel.credential.service.CredentialAnalysisService credentialService;
    private final com.nhisentinel.activity.service.ActivityAnalysisService activityService;
    private final com.nhisentinel.risk.service.RiskAssessmentService riskService;

    public DiscoveryService(
            CloudAccountRepository accountRepository,
            CloudConnectionRepository connectionRepository,
            ScanJobRepository scanJobRepository,
            NhiIdentityRepository identityRepository,
            IdentityObservationRepository observationRepository,
            IdentityNormalizer normalizer,
            AuditService auditService,
            List<CloudIdentityDiscoveryConnector> connectors,
            com.nhisentinel.ownership.service.OwnershipResolutionService ownershipService,
            com.nhisentinel.permission.service.PermissionAnalysisService permissionService,
            com.nhisentinel.credential.service.CredentialAnalysisService credentialService,
            com.nhisentinel.activity.service.ActivityAnalysisService activityService,
            com.nhisentinel.risk.service.RiskAssessmentService riskService) {
        this.accountRepository = accountRepository;
        this.connectionRepository = connectionRepository;
        this.scanJobRepository = scanJobRepository;
        this.identityRepository = identityRepository;
        this.observationRepository = observationRepository;
        this.normalizer = normalizer;
        this.auditService = auditService;
        this.connectors = connectors;
        this.ownershipService = ownershipService;
        this.permissionService = permissionService;
        this.credentialService = credentialService;
        this.activityService = activityService;
        this.riskService = riskService;
    }

    @Transactional
    public ScanJobResponse runDiscoveryScan(UUID accountId) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        CloudAccount account = accountRepository.findByIdAndOrganizationId(accountId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found"));

        if (account.getConnectionStatus() != ConnectionStatus.CONNECTED) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "ACCOUNT_NOT_VALIDATED",
                    "Cloud account connection must be validated before initiating a discovery scan"
            );
        }

        if (scanJobRepository.existsByCloudAccountIdAndOrganizationIdAndStatus(accountId, orgId, "RUNNING")) {
            throw new ConflictException("A discovery scan is already running for this cloud account");
        }

        CloudConnection connection = connectionRepository.findByCloudAccountIdAndOrganizationId(accountId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud connection configuration not found"));

        CloudIdentityDiscoveryConnector connector = connectors.stream()
                .filter(c -> c.provider() == account.getProvider())
                .findFirst()
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER",
                        "No discovery connector registered for provider " + account.getProvider()));

        ScanJob job = new ScanJob();
        job.setOrganizationId(orgId);
        job.setCloudAccountId(accountId);
        job.setStatus("RUNNING");
        job.setScanType(account.getProvider().name() + "_IAM_DISCOVERY");
        job.setTriggeredByUserId(principal.userId());
        job = scanJobRepository.save(job);

        try {
            DiscoveryBatchResult batch = connector.discover(new ConnectionValidationRequest(
                    account.getAccountIdentifier(),
                    connection.getRoleArn(),
                    connection.getExternalId(),
                    connection.getRegion()
            ));

            Instant now = Instant.now();
            Set<String> seenNativeIds = new HashSet<>();

            for (DiscoveredIdentityRecord raw : batch.identities()) {
                NormalizedIdentity normalized = normalizer.normalize(raw, account.getEnvironment());
                seenNativeIds.add(normalized.nativeIdentityId());

                NhiIdentity entity = identityRepository
                        .findByOrganizationIdAndCloudAccountIdAndProviderAndNativeIdentityId(
                                orgId, accountId, normalized.provider(), normalized.nativeIdentityId())
                        .orElseGet(NhiIdentity::new);

                boolean isNew = entity.getId() == null;
                entity.setOrganizationId(orgId);
                entity.setCloudAccountId(accountId);
                entity.setProvider(normalized.provider());
                entity.setNativeIdentityId(normalized.nativeIdentityId());
                entity.setIdentityType(normalized.identityType());
                entity.setDisplayName(normalized.displayName());
                entity.setEnvironment(normalized.environment());
                if (isNew) {
                    entity.setLifecycleState(LifecycleState.DISCOVERED);
                }
                entity.setPresentInLastScan(true);
                entity.setPermissionsMetadata(normalized.permissionsMetadata());
                entity.setCredentialMetadata(normalized.credentialMetadata());
                entity.setActivityMetadata(normalized.activityMetadata());
                entity.setDiscoveryMetadata(normalized.discoveryMetadata());
                entity.setLastObservedAt(now);

                entity = identityRepository.save(entity);

                ownershipService.resolveInferredOwnership(entity);
                permissionService.analyzeIdentity(entity);
                credentialService.analyzeIdentity(entity);
                activityService.analyzeIdentity(entity);
                riskService.assessIdentityInternal(entity);

                IdentityObservation observation = new IdentityObservation();
                observation.setOrganizationId(orgId);
                observation.setIdentityId(entity.getId());
                observation.setScanJobId(job.getId());
                observation.setIdentityType(entity.getIdentityType());
                observation.setDisplayName(entity.getDisplayName());
                observation.setLifecycleState(entity.getLifecycleState());
                observation.setPresentInScan(true);
                observation.setSnapshot(Map.of(
                        "permissionsMetadata", normalized.permissionsMetadata(),
                        "credentialMetadata", normalized.credentialMetadata()
                ));
                observationRepository.save(observation);
            }

            // Only a complete (non-partial) scan may reconcile missing identities
            if (!batch.partial()) {
                List<NhiIdentity> existing = identityRepository.findByOrganizationIdAndCloudAccountId(orgId, accountId);
                for (NhiIdentity candidate : existing) {
                    if (!seenNativeIds.contains(candidate.getNativeIdentityId()) && candidate.isPresentInLastScan()) {
                        candidate.setPresentInLastScan(false);
                        identityRepository.save(candidate);
                    }
                }
            }

            job.setDiscoveredCount(batch.identities().size());
            job.setPartialScan(batch.partial());
            job.setStatus(batch.partial() ? "COMPLETED_PARTIAL" : "COMPLETED");
            if (!batch.warnings().isEmpty()) {
                job.setErrorSummary(String.join("; ", batch.warnings()));
            }
            job.setCompletedAt(now);
            job = scanJobRepository.save(job);

            account.setLastScanAt(now);
            accountRepository.save(account);

            auditService.recordCurrentActor(
                    "CLOUD_DISCOVERY_SCAN_COMPLETED",
                    "CLOUD_ACCOUNT",
                    accountId.toString(),
                    "SUCCESS",
                    Map.of(
                            "scanJobId", job.getId().toString(),
                            "discoveredCount", job.getDiscoveredCount(),
                            "partialScan", job.isPartialScan()
                    )
            );

            return ScanJobResponse.from(job);
        } catch (RuntimeException ex) {
            job.setStatus("FAILED");
            job.setPartialScan(true);
            job.setErrorSummary(ex.getMessage());
            job.setCompletedAt(Instant.now());
            scanJobRepository.save(job);

            auditService.recordCurrentActor(
                    "CLOUD_DISCOVERY_SCAN_FAILED",
                    "CLOUD_ACCOUNT",
                    accountId.toString(),
                    "FAILURE",
                    Map.of("scanJobId", job.getId().toString(), "error", String.valueOf(ex.getMessage()))
            );
            throw ex;
        }
    }
}

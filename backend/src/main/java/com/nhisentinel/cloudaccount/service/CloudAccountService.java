package com.nhisentinel.cloudaccount.service;

import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.cloudaccount.dto.*;
import com.nhisentinel.cloudaccount.entity.CloudAccount;
import com.nhisentinel.cloudaccount.entity.CloudConnection;
import com.nhisentinel.cloudaccount.entity.ConnectionStatus;
import com.nhisentinel.cloudaccount.repository.CloudAccountRepository;
import com.nhisentinel.cloudaccount.repository.CloudConnectionRepository;
import com.nhisentinel.cloudaccount.repository.ScanJobRepository;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.exception.ConflictException;
import com.nhisentinel.common.exception.DomainException;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.connector.CloudConnectionValidator;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.ConnectionValidationRequest;
import com.nhisentinel.connector.ConnectionValidationResult;
import com.nhisentinel.discovery.service.DiscoveryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CloudAccountService {

    private final CloudAccountRepository accountRepository;
    private final CloudConnectionRepository connectionRepository;
    private final ScanJobRepository scanJobRepository;
    private final Map<CloudProvider, CloudConnectionValidator> validatorsByProvider;
    private final AuditService auditService;
    private final DiscoveryService discoveryService;

    public CloudAccountService(
            CloudAccountRepository accountRepository,
            CloudConnectionRepository connectionRepository,
            ScanJobRepository scanJobRepository,
            List<CloudConnectionValidator> validators,
            AuditService auditService,
            @Lazy DiscoveryService discoveryService) {
        this.accountRepository = accountRepository;
        this.connectionRepository = connectionRepository;
        this.scanJobRepository = scanJobRepository;
        this.validatorsByProvider = validators.stream()
                .collect(Collectors.toMap(CloudConnectionValidator::provider, Function.identity()));
        this.auditService = auditService;
        this.discoveryService = discoveryService;
    }

    @Transactional
    public CloudAccountResponse createAccount(CreateCloudAccountRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();

        if (request.provider() != CloudProvider.AWS) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER",
                    "Currently only AWS is supported for cloud account onboarding");
        }

        if (accountRepository.existsByOrganizationIdAndProviderAndAccountIdentifier(
                orgId, request.provider(), request.accountIdentifier())) {
            throw new ConflictException("Cloud account " + request.accountIdentifier() + " is already registered in this organization");
        }

        CloudAccount account = new CloudAccount();
        account.setOrganizationId(orgId);
        account.setProvider(request.provider());
        account.setAccountIdentifier(request.accountIdentifier().trim());
        account.setDisplayName(request.displayName().trim());
        account.setEnvironment(request.environment());
        account.setConnectionStatus(ConnectionStatus.PENDING_VALIDATION);
        account.setMetadata(Map.of("onboardingMethod", "STS_ASSUME_ROLE"));
        account = accountRepository.save(account);

        CloudConnection connection = new CloudConnection();
        connection.setOrganizationId(orgId);
        connection.setCloudAccount(account);
        connection.setAuthMethod("STS_ASSUME_ROLE");
        connection.setRoleArn(request.roleArn().trim());
        connection.setExternalId(request.externalId().trim());
        connection.setRegion(request.region().trim());
        connection.setValidationStatus("PENDING");
        connection = connectionRepository.save(connection);

        auditService.recordCurrentActor(
                "CLOUD_ACCOUNT_REGISTERED",
                "CLOUD_ACCOUNT",
                account.getId().toString(),
                "SUCCESS",
                Map.of(
                        "provider", account.getProvider().name(),
                        "accountIdentifier", account.getAccountIdentifier(),
                        "environment", account.getEnvironment().name()
                )
        );

        return CloudAccountResponse.from(account, connection);
    }

    @Transactional(readOnly = true)
    public PageResponse<CloudAccountResponse> listAccounts(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        var accounts = accountRepository.findByOrganizationIdOrderByCreatedAtDesc(
                orgId, PageRequest.of(Math.max(page, 0), clampedSize)
        );
        return PageResponse.from(accounts.map(account -> {
            CloudConnection conn = connectionRepository
                    .findByCloudAccountIdAndOrganizationId(account.getId(), orgId)
                    .orElse(null);
            return CloudAccountResponse.from(account, conn);
        }));
    }

    @Transactional(readOnly = true)
    public CloudAccountResponse getAccount(UUID accountId) {
        UUID orgId = TenantContext.requireOrganizationId();
        CloudAccount account = accountRepository.findByIdAndOrganizationId(accountId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found"));
        CloudConnection conn = connectionRepository
                .findByCloudAccountIdAndOrganizationId(account.getId(), orgId)
                .orElse(null);
        return CloudAccountResponse.from(account, conn);
    }

    @Transactional
    public ConnectionValidationResponse validateConnection(UUID accountId) {
        UUID orgId = TenantContext.requireOrganizationId();
        CloudAccount account = accountRepository.findByIdAndOrganizationId(accountId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found"));
        CloudConnection connection = connectionRepository.findByCloudAccountIdAndOrganizationId(accountId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud connection configuration not found"));

        CloudConnectionValidator validator = validatorsByProvider.get(account.getProvider());
        if (validator == null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER",
                    "No connection validator registered for provider " + account.getProvider());
        }

        ConnectionValidationResult result = validator.validate(new ConnectionValidationRequest(
                account.getAccountIdentifier(),
                connection.getRoleArn(),
                connection.getExternalId(),
                connection.getRegion()
        ));

        Instant now = Instant.now();
        connection.setValidatedAt(now);
        account.setLastValidatedAt(now);

        if (result.valid()) {
            account.setConnectionStatus(ConnectionStatus.CONNECTED);
            connection.setValidationStatus("VALIDATED");
            connection.setLastErrorMessage(null);
        } else {
            account.setConnectionStatus(ConnectionStatus.VALIDATION_FAILED);
            connection.setValidationStatus("FAILED");
            connection.setLastErrorMessage(result.message());
        }

        accountRepository.save(account);
        connectionRepository.save(connection);

        auditService.recordCurrentActor(
                "CLOUD_CONNECTION_VALIDATED",
                "CLOUD_ACCOUNT",
                account.getId().toString(),
                result.valid() ? "SUCCESS" : "FAILURE",
                Map.of(
                        "accountIdentifier", account.getAccountIdentifier(),
                        "connectionStatus", account.getConnectionStatus().name(),
                        "errorCode", result.errorCode() != null ? result.errorCode() : "NONE"
                )
        );

        return new ConnectionValidationResponse(
                account.getId(),
                result.valid(),
                account.getConnectionStatus(),
                result.verifiedAccountId(),
                result.callerArn(),
                result.errorCode(),
                result.message(),
                now
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<ScanJobResponse> listScans(UUID accountId, int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        accountRepository.findByIdAndOrganizationId(accountId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found"));

        int clampedSize = Math.min(Math.max(size, 1), 100);
        var scans = scanJobRepository.findByCloudAccountIdAndOrganizationIdOrderByStartedAtDesc(
                accountId, orgId, PageRequest.of(Math.max(page, 0), clampedSize)
        );
        return PageResponse.from(scans.map(ScanJobResponse::from));
    }

    public ScanJobResponse triggerScan(UUID accountId) {
        return discoveryService.runDiscoveryScan(accountId);
    }
}


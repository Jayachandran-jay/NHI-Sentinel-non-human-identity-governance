package com.nhisentinel.inventory.controller;

import com.nhisentinel.activity.dto.ActivityRecordResponse;
import com.nhisentinel.activity.service.ActivityAnalysisService;
import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.credential.dto.CredentialMetadataResponse;
import com.nhisentinel.credential.service.CredentialAnalysisService;
import com.nhisentinel.inventory.dto.IdentityObservationResponse;
import com.nhisentinel.inventory.dto.NhiIdentityResponse;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.inventory.service.InventoryService;
import com.nhisentinel.lifecycle.dto.LifecycleEventResponse;
import com.nhisentinel.lifecycle.dto.PeriodicReviewRequest;
import com.nhisentinel.lifecycle.service.LifecycleService;
import com.nhisentinel.ownership.dto.AssignOwnerRequest;
import com.nhisentinel.ownership.dto.OwnershipRecordResponse;
import com.nhisentinel.ownership.service.OwnershipResolutionService;
import com.nhisentinel.permission.dto.IdentityPermissionResponse;
import com.nhisentinel.permission.service.PermissionAnalysisService;
import com.nhisentinel.risk.dto.FindingResponse;
import com.nhisentinel.risk.dto.RiskAssessmentResponse;
import com.nhisentinel.risk.service.FindingService;
import com.nhisentinel.risk.service.RiskAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/identities")
@Tag(name = "NHI Inventory", description = "Normalized non-human identity inventory and historical observations")
public class InventoryController {

    private final InventoryService inventoryService;
    private final OwnershipResolutionService ownershipService;
    private final PermissionAnalysisService permissionService;
    private final CredentialAnalysisService credentialService;
    private final ActivityAnalysisService activityService;
    private final RiskAssessmentService riskService;
    private final FindingService findingService;
    private final LifecycleService lifecycleService;

    public InventoryController(
            InventoryService inventoryService,
            OwnershipResolutionService ownershipService,
            PermissionAnalysisService permissionService,
            CredentialAnalysisService credentialService,
            ActivityAnalysisService activityService,
            RiskAssessmentService riskService,
            FindingService findingService,
            LifecycleService lifecycleService) {
        this.inventoryService = inventoryService;
        this.ownershipService = ownershipService;
        this.permissionService = permissionService;
        this.credentialService = credentialService;
        this.activityService = activityService;
        this.riskService = riskService;
        this.findingService = findingService;
        this.lifecycleService = lifecycleService;
    }

    @GetMapping
    @Operation(summary = "Search, filter, and paginate non-human identities")
    public PageResponse<NhiIdentityResponse> listIdentities(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(required = false) IdentityType identityType,
            @RequestParam(required = false) EnvironmentType environment,
            @RequestParam(required = false) LifecycleState lifecycleState,
            @RequestParam(required = false) RiskSeverity riskSeverity,
            @RequestParam(defaultValue = "lastObservedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return inventoryService.listIdentities(
                search, provider, identityType, environment, lifecycleState, riskSeverity, sortBy, sortDir, page, size
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get non-human identity details")
    public NhiIdentityResponse getIdentity(@PathVariable UUID id) {
        return inventoryService.getIdentity(id);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Get historical discovery observations for a non-human identity")
    public PageResponse<IdentityObservationResponse> getHistory(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return inventoryService.getHistory(id, page, size);
    }

    @GetMapping("/{id}/permissions")
    @Operation(summary = "Get analyzed permission records for a non-human identity")
    public List<IdentityPermissionResponse> getPermissions(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return permissionService.getPermissionsForIdentity(id).stream()
                .map(IdentityPermissionResponse::from)
                .toList();
    }

    @GetMapping("/{id}/credentials")
    @Operation(summary = "Get analyzed credential metadata for a non-human identity")
    public List<CredentialMetadataResponse> getCredentials(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return credentialService.getCredentialsForIdentity(id).stream()
                .map(CredentialMetadataResponse::from)
                .toList();
    }

    @GetMapping("/{id}/activity")
    @Operation(summary = "Get activity telemetry records for a non-human identity")
    public List<ActivityRecordResponse> getActivity(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return activityService.getActivityForIdentity(id).stream()
                .map(ActivityRecordResponse::from)
                .toList();
    }

    @GetMapping("/{id}/ownership")
    @Operation(summary = "Get verified and inferred ownership records for a non-human identity")
    public List<OwnershipRecordResponse> getOwnership(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return ownershipService.getOwnershipHistory(id).stream()
                .map(OwnershipRecordResponse::from)
                .toList();
    }

    @GetMapping("/{id}/risk")
    @Operation(summary = "Get latest 5-dimension risk assessment for a non-human identity")
    public RiskAssessmentResponse getRisk(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return RiskAssessmentResponse.from(riskService.getLatestForIdentity(id));
    }

    @GetMapping("/{id}/findings")
    @Operation(summary = "Get security findings for a non-human identity")
    public List<FindingResponse> getFindings(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return findingService.getFindingsForIdentity(id).stream()
                .map(FindingResponse::from)
                .toList();
    }

    @GetMapping("/{id}/lifecycle")
    @Operation(summary = "Get lifecycle transition history for a non-human identity")
    public List<LifecycleEventResponse> getLifecycleHistory(@PathVariable UUID id) {
        inventoryService.getIdentity(id);
        return lifecycleService.getEventsForIdentity(id).stream()
                .map(LifecycleEventResponse::from)
                .toList();
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Complete a periodic governance review for a non-human identity")
    public LifecycleEventResponse reviewIdentity(
            @PathVariable UUID id,
            @Valid @RequestBody PeriodicReviewRequest request) {
        return LifecycleEventResponse.from(lifecycleService.completePeriodicReview(id, request));
    }

    @PatchMapping("/{id}/owner")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Assign a verified administrative owner to a non-human identity")
    public OwnershipRecordResponse assignOwner(
            @PathVariable UUID id,
            @Valid @RequestBody AssignOwnerRequest request) {
        return OwnershipRecordResponse.from(
                ownershipService.assignVerifiedOwner(id, request.ownerName(), request.ownerEmail(), request.workloadAssociation())
        );
    }
}


package com.nhisentinel.cloudaccount.controller;

import com.nhisentinel.cloudaccount.dto.*;
import com.nhisentinel.cloudaccount.service.CloudAccountService;
import com.nhisentinel.common.api.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts")
@Tag(name = "Cloud Accounts", description = "Cloud account onboarding, STS connection validation, and scan history")
public class CloudAccountController {

    private final CloudAccountService cloudAccountService;

    public CloudAccountController(CloudAccountService cloudAccountService) {
        this.cloudAccountService = cloudAccountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Register a new cloud account")
    public CloudAccountResponse createAccount(@Valid @RequestBody CreateCloudAccountRequest request) {
        return cloudAccountService.createAccount(request);
    }

    @GetMapping
    @Operation(summary = "List cloud accounts for the current organization")
    public PageResponse<CloudAccountResponse> listAccounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return cloudAccountService.listAccounts(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a cloud account by ID")
    public CloudAccountResponse getAccount(@PathVariable UUID id) {
        return cloudAccountService.getAccount(id);
    }

    @PostMapping("/{id}/validate")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Validate cloud account connectivity via STS AssumeRole and GetCallerIdentity")
    public ConnectionValidationResponse validateConnection(@PathVariable UUID id) {
        return cloudAccountService.validateConnection(id);
    }

    @PostMapping("/{id}/scans")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Initiate an NHI discovery scan for a validated cloud account")
    public ScanJobResponse triggerScan(@PathVariable UUID id) {
        return cloudAccountService.triggerScan(id);
    }

    @GetMapping("/{id}/scans")
    @Operation(summary = "List discovery scan history for a cloud account")
    public PageResponse<ScanJobResponse> listScans(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return cloudAccountService.listScans(id, page, size);
    }
}


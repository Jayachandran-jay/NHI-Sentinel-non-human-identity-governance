package com.nhisentinel.remediation.controller;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.remediation.dto.*;
import com.nhisentinel.remediation.entity.RemediationPlanStatus;
import com.nhisentinel.remediation.service.RemediationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/remediations")
@Tag(name = "Remediation & Approvals", description = "Approval-bound remediation plans, stale-plan detection, and safe execution")
public class RemediationController {

    private final RemediationService remediationService;

    public RemediationController(RemediationService remediationService) {
        this.remediationService = remediationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Propose a remediation plan")
    public RemediationPlanResponse createPlan(@Valid @RequestBody CreateRemediationPlanRequest request) {
        return remediationService.createPlan(request);
    }

    @GetMapping
    @Operation(summary = "List remediation plans for the current organization")
    public PageResponse<RemediationPlanResponse> listPlans(
            @RequestParam(required = false) RemediationPlanStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return remediationService.listPlans(status, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get remediation plan details with approvals and execution logs")
    public RemediationPlanResponse getPlan(@PathVariable UUID id) {
        return remediationService.getPlan(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'APPROVER')")
    @Operation(summary = "Approve a remediation plan bound to its exact action and target hash")
    public RemediationPlanResponse approvePlan(
            @PathVariable UUID id,
            @RequestBody(required = false) ApprovalDecisionRequest request) {
        return remediationService.approvePlan(id, request);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'APPROVER')")
    @Operation(summary = "Reject a remediation plan")
    public RemediationPlanResponse rejectPlan(
            @PathVariable UUID id,
            @RequestBody(required = false) ApprovalDecisionRequest request) {
        return remediationService.rejectPlan(id, request);
    }

    @PostMapping("/{id}/execute")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Execute an approved remediation plan with idempotency and post-execution verification")
    public RemediationExecutionResponse executePlan(
            @PathVariable UUID id,
            @RequestBody(required = false) ExecuteRemediationRequest request) {
        return remediationService.executePlan(id, request);
    }
}


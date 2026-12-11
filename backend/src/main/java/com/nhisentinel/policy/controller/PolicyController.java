package com.nhisentinel.policy.controller;

import com.nhisentinel.policy.dto.PolicyResponse;
import com.nhisentinel.policy.dto.UpdatePolicyRequest;
import com.nhisentinel.policy.service.PolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/policies")
@Tag(name = "Policy Management", description = "Deterministic governance policies and versioning")
public class PolicyController {

    private final PolicyService policyService;

    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    @GetMapping
    @Operation(summary = "List governance policies for the current organization")
    public List<PolicyResponse> listPolicies() {
        return policyService.listPolicies().stream().map(PolicyResponse::from).toList();
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update policy configuration and create a new policy version")
    public PolicyResponse updatePolicy(@PathVariable UUID id, @Valid @RequestBody UpdatePolicyRequest request) {
        return PolicyResponse.from(policyService.updatePolicy(id, request));
    }
}


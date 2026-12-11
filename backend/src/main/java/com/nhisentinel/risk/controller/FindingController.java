package com.nhisentinel.risk.controller;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.risk.dto.FindingResponse;
import com.nhisentinel.risk.dto.UpdateFindingStatusRequest;
import com.nhisentinel.risk.entity.FindingStatus;
import com.nhisentinel.risk.service.FindingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/findings")
@Tag(name = "Risk Findings", description = "Explainable security findings with evidence and lifecycle status")
public class FindingController {

    private final FindingService findingService;

    public FindingController(FindingService findingService) {
        this.findingService = findingService;
    }

    @GetMapping
    @Operation(summary = "Search and filter security findings")
    public PageResponse<FindingResponse> listFindings(
            @RequestParam(required = false) RiskSeverity severity,
            @RequestParam(required = false) FindingStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = findingService.listFindings(severity, status, search, page, size);
        return new PageResponse<>(
                result.items().stream().map(FindingResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get finding details with evidence")
    public FindingResponse getFinding(@PathVariable UUID id) {
        return FindingResponse.from(findingService.getFinding(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Update finding triage status")
    public FindingResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateFindingStatusRequest request) {
        return FindingResponse.from(findingService.updateStatus(id, request.status()));
    }
}


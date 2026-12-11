package com.nhisentinel.risk.controller;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.risk.dto.RiskAssessmentResponse;
import com.nhisentinel.risk.dto.RunRiskAssessmentRequest;
import com.nhisentinel.risk.service.RiskAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/risk/assessments")
@Tag(name = "Risk Assessments", description = "5-dimension explainable NHI risk scoring")
public class RiskController {

    private final RiskAssessmentService riskService;

    public RiskController(RiskAssessmentService riskService) {
        this.riskService = riskService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    @Operation(summary = "Run risk assessment for an identity or entire organization")
    public List<RiskAssessmentResponse> runAssessments(@RequestBody(required = false) RunRiskAssessmentRequest request) {
        var identityId = request != null ? request.identityId() : null;
        return riskService.assessOrganization(identityId).stream()
                .map(RiskAssessmentResponse::from)
                .toList();
    }

    @GetMapping
    @Operation(summary = "List risk assessments for the current organization")
    public PageResponse<RiskAssessmentResponse> listAssessments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = riskService.listAssessments(page, size);
        return new PageResponse<>(
                result.items().stream().map(RiskAssessmentResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}


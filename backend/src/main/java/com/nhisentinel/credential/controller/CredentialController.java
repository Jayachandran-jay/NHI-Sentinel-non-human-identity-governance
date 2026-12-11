package com.nhisentinel.credential.controller;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.credential.dto.CredentialMetadataResponse;
import com.nhisentinel.credential.service.CredentialAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/credentials")
@Tag(name = "Credential Analysis", description = "Credential age, rotation compliance, and anomaly metadata")
public class CredentialController {

    private final CredentialAnalysisService credentialService;

    public CredentialController(CredentialAnalysisService credentialService) {
        this.credentialService = credentialService;
    }

    @GetMapping
    @Operation(summary = "List credential metadata records for the current organization")
    public PageResponse<CredentialMetadataResponse> listCredentials(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = credentialService.listAllCredentials(page, size);
        return new PageResponse<>(
                result.items().stream().map(CredentialMetadataResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}


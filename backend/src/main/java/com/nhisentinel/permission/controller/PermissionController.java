package com.nhisentinel.permission.controller;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.permission.dto.IdentityPermissionResponse;
import com.nhisentinel.permission.service.PermissionAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/permissions")
@Tag(name = "Permission Analysis", description = "Analyzed policies, wildcards, and trust relationships")
public class PermissionController {

    private final PermissionAnalysisService permissionService;

    public PermissionController(PermissionAnalysisService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @Operation(summary = "List permission analysis records for the current organization")
    public PageResponse<IdentityPermissionResponse> listPermissions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = permissionService.listAllPermissions(page, size);
        return new PageResponse<>(
                result.items().stream().map(IdentityPermissionResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}


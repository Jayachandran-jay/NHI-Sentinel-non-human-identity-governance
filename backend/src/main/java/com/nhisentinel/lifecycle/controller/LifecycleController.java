package com.nhisentinel.lifecycle.controller;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.lifecycle.dto.LifecycleEventResponse;
import com.nhisentinel.lifecycle.service.LifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lifecycle")
@Tag(name = "Lifecycle Management", description = "Identity lifecycle state transitions and periodic reviews")
public class LifecycleController {

    private final LifecycleService lifecycleService;

    public LifecycleController(LifecycleService lifecycleService) {
        this.lifecycleService = lifecycleService;
    }

    @GetMapping("/events")
    @Operation(summary = "List lifecycle transition events for the current organization")
    public PageResponse<LifecycleEventResponse> listEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = lifecycleService.listEvents(page, size);
        return new PageResponse<>(
                result.items().stream().map(LifecycleEventResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}


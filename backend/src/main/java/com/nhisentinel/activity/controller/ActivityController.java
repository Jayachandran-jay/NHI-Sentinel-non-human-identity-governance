package com.nhisentinel.activity.controller;

import com.nhisentinel.activity.dto.ActivityRecordResponse;
import com.nhisentinel.activity.service.ActivityAnalysisService;
import com.nhisentinel.common.api.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/activity")
@Tag(name = "Activity Analysis", description = "Telemetry coverage, last-used timestamps, and inactivity candidates")
public class ActivityController {

    private final ActivityAnalysisService activityService;

    public ActivityController(ActivityAnalysisService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    @Operation(summary = "List activity telemetry records for the current organization")
    public PageResponse<ActivityRecordResponse> listActivity(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = activityService.listAllActivity(page, size);
        return new PageResponse<>(
                result.items().stream().map(ActivityRecordResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}


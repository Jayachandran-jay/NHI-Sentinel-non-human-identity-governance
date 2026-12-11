package com.nhisentinel.ownership.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignOwnerRequest(
        @NotBlank(message = "Owner name is required")
        @Size(max = 150)
        String ownerName,

        @Email(message = "Invalid owner email format")
        @Size(max = 255)
        String ownerEmail,

        @Size(max = 255)
        String workloadAssociation
) {}


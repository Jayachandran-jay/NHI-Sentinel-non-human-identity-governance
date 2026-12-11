package com.nhisentinel.cloudaccount.dto;

import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.connector.CloudProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCloudAccountRequest(
        @NotNull(message = "Provider is required")
        CloudProvider provider,

        @NotBlank(message = "Account identifier is required")
        @Pattern(regexp = "^\\d{12}$", message = "AWS Account ID must be a 12-digit number")
        String accountIdentifier,

        @NotBlank(message = "Display name is required")
        @Size(min = 2, max = 150)
        String displayName,

        @NotNull(message = "Environment is required")
        EnvironmentType environment,

        @NotBlank(message = "IAM Role ARN is required")
        @Pattern(
                regexp = "^arn:aws:iam::\\d{12}:role/[\\w+=,.@/-]+$",
                message = "Role ARN must be a valid AWS IAM Role ARN (arn:aws:iam::<12-digit-account>:role/<name>)"
        )
        String roleArn,

        @NotBlank(message = "External ID is required for secure cross-account assumption")
        @Size(min = 8, max = 128, message = "External ID must be between 8 and 128 characters")
        String externalId,

        @NotBlank(message = "AWS region is required")
        @Size(max = 40)
        String region
) {}


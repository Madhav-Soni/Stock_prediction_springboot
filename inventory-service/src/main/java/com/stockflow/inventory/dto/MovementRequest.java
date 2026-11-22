package com.stockflow.inventory.dto;

import com.stockflow.inventory.entity.MovementType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MovementRequest(
        @NotNull(message = "Type is required (IN or OUT)")
        MovementType type,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 1000000, message = "Quantity must be at most 1,000,000")
        Integer quantity,

        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason
) {}

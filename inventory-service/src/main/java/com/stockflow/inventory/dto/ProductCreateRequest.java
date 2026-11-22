package com.stockflow.inventory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductCreateRequest(
        @NotBlank(message = "SKU is required")
        @Size(max = 64, message = "SKU must be at most 64 characters")
        String sku,

        @NotBlank(message = "Name is required")
        @Size(max = 150, message = "Name must be at most 150 characters")
        String name,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @NotBlank(message = "Unit is required")
        @Size(max = 20, message = "Unit must be at most 20 characters")
        String unit,

        @Min(value = 0, message = "Reorder level cannot be negative")
        @Max(value = 100000000, message = "Reorder level is too large")
        Integer reorderLevel,

        @Min(value = 0, message = "Initial quantity cannot be negative")
        @Max(value = 100000000, message = "Initial quantity is too large")
        Integer initialQuantity
) {}

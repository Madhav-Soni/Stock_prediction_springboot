package com.stockflow.inventory.controller;

import com.stockflow.inventory.dto.MovementRequest;
import com.stockflow.inventory.dto.MovementResponse;
import com.stockflow.inventory.dto.PageResponse;
import com.stockflow.inventory.dto.ProductCreateRequest;
import com.stockflow.inventory.dto.ProductResponse;
import com.stockflow.inventory.dto.ProductUpdateRequest;
import com.stockflow.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ProductResponse createProduct(@Valid @RequestBody ProductCreateRequest request,
                                         Authentication authentication) {
        return inventoryService.createProduct(request, authentication.getName());
    }

    @GetMapping("/products")
    public PageResponse<ProductResponse> listProducts(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean lowStock,
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return inventoryService.listProducts(q, lowStock, pageable);
    }

    @GetMapping("/products/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return inventoryService.getProduct(id);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ProductResponse updateProduct(@PathVariable Long id,
                                         @Valid @RequestBody ProductUpdateRequest request) {
        return inventoryService.updateProduct(id, request);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deactivateProduct(@PathVariable Long id) {
        inventoryService.deactivateProduct(id);
    }

    @PostMapping("/products/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public MovementResponse recordMovement(@PathVariable Long id,
                                           @Valid @RequestBody MovementRequest request,
                                           Authentication authentication) {
        return inventoryService.recordMovement(id, request, authentication.getName());
    }

    @GetMapping("/products/{id}/movements")
    public PageResponse<MovementResponse> listMovements(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @ParameterObject @PageableDefault(size = 50) Pageable pageable) {
        Instant start = from != null ? from : Instant.EPOCH;
        Instant end = to != null ? to : Instant.now().plus(1, ChronoUnit.DAYS);
        return inventoryService.listMovements(id, start, end, pageable);
    }
}
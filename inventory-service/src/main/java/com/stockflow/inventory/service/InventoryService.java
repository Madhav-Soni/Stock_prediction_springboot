package com.stockflow.inventory.service;

import com.stockflow.inventory.dto.MovementRequest;
import com.stockflow.inventory.dto.MovementResponse;
import com.stockflow.inventory.dto.PageResponse;
import com.stockflow.inventory.dto.ProductCreateRequest;
import com.stockflow.inventory.dto.ProductResponse;
import com.stockflow.inventory.dto.ProductUpdateRequest;
import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.Product;
import com.stockflow.inventory.entity.StockMovement;
import com.stockflow.inventory.exception.DuplicateSkuException;
import com.stockflow.inventory.exception.StockConflictException;
import com.stockflow.inventory.messaging.LowStockEvent;
import com.stockflow.inventory.messaging.LowStockEventPublisher;
import com.stockflow.inventory.repository.ProductRepository;
import com.stockflow.inventory.repository.StockMovementRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class InventoryService {
    private final ProductRepository productRepository;
    private final StockMovementRepository movementRepository;
    private final LowStockEventPublisher eventPublisher;

    public InventoryService(ProductRepository productRepository,
                            StockMovementRepository movementRepository,
                            LowStockEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request, String username) {
        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (productRepository.existsBySku(sku)) {
            throw new DuplicateSkuException(sku);
        }

        Product product = new Product(
                sku,
                request.name().trim(),
                blankToNull(request.description()),
                request.unit().trim(),
                valueOrZero(request.reorderLevel()));
        int initialQuantity = valueOrZero(request.initialQuantity());
        product.setQuantityOnHand(initialQuantity);

        Product saved = productRepository.save(product);
        if (initialQuantity > 0) {
            movementRepository.save(new StockMovement(
                    saved, MovementType.IN, initialQuantity, initialQuantity, "Initial stock", username));
        }
        return toProductResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> listProducts(String query, boolean lowStockOnly, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        Page<Product> page = lowStockOnly
                ? productRepository.findLowStock(q, pageable)
                : productRepository.search(q, pageable);
        return PageResponse.from(page.map(this::toProductResponse));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return toProductResponse(requireActive(id));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductUpdateRequest request) {
        Product product = requireActive(id);
        product.setName(request.name().trim());
        product.setDescription(blankToNull(request.description()));
        product.setUnit(request.unit().trim());
        product.setReorderLevel(request.reorderLevel());
        return toProductResponse(product);
    }

    /** Soft delete: the product and its movement history are kept for forecasting. */
    @Transactional
    public void deactivateProduct(Long id) {
        requireActive(id).setActive(false);
    }

    @Transactional
    public MovementResponse recordMovement(Long productId, MovementRequest request, String username) {
        Product product = productRepository.findByIdForUpdate(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> notFound(productId));

        int quantity = request.quantity();
        int onHand = product.getQuantityOnHand();
        long newQuantity = request.type() == MovementType.IN
                ? (long) onHand + quantity
                : (long) onHand - quantity;

        if (newQuantity < 0) {
            throw new StockConflictException(
                    "Insufficient stock: " + onHand + " on hand, " + quantity + " requested.");
        }
        if (newQuantity > Integer.MAX_VALUE) {
            throw new StockConflictException("Resulting stock would exceed the maximum supported quantity.");
        }

        product.setQuantityOnHand((int) newQuantity);
        StockMovement movement = movementRepository.save(new StockMovement(
                product, request.type(), quantity, (int) newQuantity,
                blankToNull(request.reason()), username));

        // Publish async low-stock event when an OUT movement drops stock to/below reorder level.
        if (request.type() == MovementType.OUT && newQuantity <= product.getReorderLevel()) {
            eventPublisher.publish(new LowStockEvent(
                    product.getId(),
                    product.getSku(),
                    product.getName(),
                    (int) newQuantity,
                    product.getReorderLevel(),
                    username,
                    Instant.now()
            ));
        }

        return toMovementResponse(movement);
    }

    @Transactional(readOnly = true)
    public PageResponse<MovementResponse> listMovements(Long productId, Instant from, Instant to, Pageable pageable) {
        requireActive(productId);
        Page<StockMovement> page = movementRepository
                .findByProductIdAndCreatedAtBetweenOrderByCreatedAtDesc(productId, from, to, pageable);
        return PageResponse.from(page.map(this::toMovementResponse));
    }

    private Product requireActive(Long id) {
        return productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> notFound(id));
    }

    private EntityNotFoundException notFound(Long id) {
        return new EntityNotFoundException("Product " + id + " was not found.");
    }

    private ProductResponse toProductResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getUnit(),
                product.getReorderLevel(),
                product.getQuantityOnHand(),
                product.getQuantityOnHand(),
                product.getQuantityOnHand() <= product.getReorderLevel(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }

    private MovementResponse toMovementResponse(StockMovement movement) {
        return new MovementResponse(
                movement.getId(),
                movement.getProduct().getId(),
                movement.getType(),
                movement.getQuantity(),
                movement.getQuantityAfter(),
                movement.getReason(),
                movement.getPerformedBy(),
                movement.getCreatedAt());
    }

    private static int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

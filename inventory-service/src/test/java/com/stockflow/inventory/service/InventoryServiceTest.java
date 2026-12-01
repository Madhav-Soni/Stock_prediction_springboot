package com.stockflow.inventory.service;

import com.stockflow.inventory.dto.MovementRequest;
import com.stockflow.inventory.dto.MovementResponse;
import com.stockflow.inventory.dto.ProductCreateRequest;
import com.stockflow.inventory.dto.ProductResponse;
import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.Product;
import com.stockflow.inventory.entity.StockMovement;
import com.stockflow.inventory.exception.DuplicateSkuException;
import com.stockflow.inventory.exception.StockConflictException;
import com.stockflow.inventory.repository.ProductRepository;
import com.stockflow.inventory.repository.StockMovementRepository;
import com.stockflow.inventory.messaging.LowStockEventPublisher;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryServiceTest {
    private ProductRepository productRepository;
    private StockMovementRepository movementRepository;
    private LowStockEventPublisher eventPublisher;
    private InventoryService service;
    private Product product;

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        movementRepository = mock(StockMovementRepository.class);
        eventPublisher = mock(LowStockEventPublisher.class);
        service = new InventoryService(productRepository, movementRepository, eventPublisher);

        product = new Product("SKU-1", "Widget", null, "pcs", 5);
        product.setQuantityOnHand(10);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));
        when(movementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void stockInIncreasesQuantityAndRecordsMovement() {
        MovementResponse response = service.recordMovement(1L, new MovementRequest(MovementType.IN, 5, "restock"), "m@x");

        assertThat(product.getQuantityOnHand()).isEqualTo(15);
        assertThat(response.quantityAfter()).isEqualTo(15);
        assertThat(response.performedBy()).isEqualTo("m@x");
    }

    @Test
    void stockOutDecreasesQuantity() {
        MovementResponse response = service.recordMovement(1L, new MovementRequest(MovementType.OUT, 4, null), "m@x");

        assertThat(product.getQuantityOnHand()).isEqualTo(6);
        assertThat(response.quantityAfter()).isEqualTo(6);
    }

    @Test
    void stockOutBeyondOnHandIsRejectedAndNothingIsSaved() {
        assertThatThrownBy(() -> service.recordMovement(1L, new MovementRequest(MovementType.OUT, 11, null), "m@x"))
                .isInstanceOf(StockConflictException.class);

        assertThat(product.getQuantityOnHand()).isEqualTo(10);
        verify(movementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void movementOnUnknownProductIsNotFound() {
        when(productRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recordMovement(99L, new MovementRequest(MovementType.IN, 1, null), "m@x"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void movementOnDeactivatedProductIsNotFound() {
        product.setActive(false);

        assertThatThrownBy(() -> service.recordMovement(1L, new MovementRequest(MovementType.IN, 1, null), "m@x"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void duplicateSkuIsRejectedCaseInsensitively() {
        when(productRepository.existsBySku("ABC-1")).thenReturn(true);

        assertThatThrownBy(() -> service.createProduct(
                new ProductCreateRequest(" abc-1 ", "Name", null, "pcs", 0, 0), "a@x"))
                .isInstanceOf(DuplicateSkuException.class);
    }

    @Test
    void createWithInitialQuantityRecordsAnInitialMovement() {
        when(productRepository.existsBySku("NEW-1")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = service.createProduct(
                new ProductCreateRequest("new-1", "Bolt", null, "box", 10, 25), "a@x");

        assertThat(response.sku()).isEqualTo("NEW-1");
        assertThat(response.quantityOnHand()).isEqualTo(25);
        assertThat(response.lowStock()).isFalse();
        verify(movementRepository).save(any(StockMovement.class));
    }
}

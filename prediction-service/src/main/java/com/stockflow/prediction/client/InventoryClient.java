package com.stockflow.prediction.client;

import com.stockflow.prediction.dto.InventoryMovement;
import com.stockflow.prediction.dto.InventoryProduct;
import com.stockflow.prediction.dto.PageDto;
import com.stockflow.prediction.exception.InventoryServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Calls the inventory service on behalf of the user, forwarding the user's own JWT. */
@Component
public class InventoryClient {
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 100;

    private final RestClient restClient;

    public InventoryClient(@Value("${stockflow.inventory.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public InventoryProduct getProduct(Long productId, String authorization) {
        InventoryProduct product = call(() -> restClient.get()
                .uri("/api/inventory/products/{id}", productId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(InventoryProduct.class));
        if (product == null) {
            throw new InventoryServiceException(HttpStatus.BAD_GATEWAY, "Inventory service returned an empty response.");
        }
        return product;
    }

    /**
     * Movements are returned newest first, so paging stops as soon as a movement older
     * than {@code since} is seen.
     */
    public List<InventoryMovement> getMovementsSince(Long productId, Instant since, String authorization) {
        List<InventoryMovement> result = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            final int pageNumber = page;
            PageDto<InventoryMovement> body = call(() -> restClient.get()
                    .uri(uri -> uri.path("/api/inventory/products/{id}/movements")
                            .queryParam("page", pageNumber)
                            .queryParam("size", PAGE_SIZE)
                            .build(productId))
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(new ParameterizedTypeReference<PageDto<InventoryMovement>>() {}));

            if (body == null || body.items() == null || body.items().isEmpty()) {
                break;
            }
            boolean reachedOlderMovements = false;
            for (InventoryMovement movement : body.items()) {
                if (movement.createdAt() != null && movement.createdAt().isBefore(since)) {
                    reachedOlderMovements = true;
                } else {
                    result.add(movement);
                }
            }
            if (reachedOlderMovements || pageNumber + 1 >= body.totalPages()) {
                break;
            }
        }
        return result;
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            if (status == 404) {
                throw new InventoryServiceException(HttpStatus.NOT_FOUND, "Product was not found in the inventory service.");
            }
            if (status == 401 || status == 403) {
                throw new InventoryServiceException(HttpStatus.valueOf(status), "The inventory service rejected the request (status " + status + ").");
            }
            throw new InventoryServiceException(HttpStatus.BAD_GATEWAY, "The inventory service returned an error (status " + status + ").");
        } catch (ResourceAccessException exception) {
            throw new InventoryServiceException(HttpStatus.SERVICE_UNAVAILABLE, "The inventory service is not reachable.");
        }
    }
}

package com.stockflow.gateway.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.net.URI;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;

/**
 * Reverse proxy controller for the API Gateway.
 * Routes incoming authenticated requests to the appropriate downstream microservice.
 */
@RestController
public class GatewayProxyController {

    private static final Logger log = LoggerFactory.getLogger(GatewayProxyController.class);

    private static final Set<String> HOP_BY_HOP_HEADERS = Set.of(
            "connection", "keep-alive", "proxy-authenticate",
            "proxy-authorization", "te", "trailers", "transfer-encoding", "upgrade",
            "host", "content-length"
    );

    private final String authServiceUrl;
    private final String inventoryServiceUrl;
    private final String predictionServiceUrl;
    private final RestClient restClient;

    public GatewayProxyController(
            @Value("${stockflow.services.auth:http://localhost:8081}") String authServiceUrl,
            @Value("${stockflow.services.inventory:http://localhost:8082}") String inventoryServiceUrl,
            @Value("${stockflow.services.prediction:http://localhost:8083}") String predictionServiceUrl) {
        this.authServiceUrl = authServiceUrl;
        this.inventoryServiceUrl = inventoryServiceUrl;
        this.predictionServiceUrl = predictionServiceUrl;
        this.restClient = RestClient.builder().build();
    }

    @RequestMapping(value = {
            "/api/auth/**",
            "/api/inventory/**",
            "/api/prediction/**"
    })
    public ResponseEntity<byte[]> proxy(HttpServletRequest request) throws IOException {
        String path = request.getRequestURI();
        String queryString = request.getQueryString();
        String targetBaseUrl = resolveTargetServiceUrl(path);

        if (targetBaseUrl == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(("Gateway: No service mapped for path " + path).getBytes());
        }

        String targetUrl = targetBaseUrl + path + (queryString != null && !queryString.isBlank() ? "?" + queryString : "");
        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        byte[] body = StreamUtils.copyToByteArray(request.getInputStream());

        log.debug("Gateway proxying {} {} -> {}", method, path, targetUrl);

        try {
            return restClient.method(method)
                    .uri(URI.create(targetUrl))
                    .headers(headers -> copyHeaders(request, headers))
                    .body(body.length > 0 ? body : null)
                    .exchange((req, res) -> {
                        byte[] responseBody = StreamUtils.copyToByteArray(res.getBody());
                        HttpHeaders responseHeaders = new HttpHeaders();
                        res.getHeaders().forEach((name, values) -> {
                            if (!HOP_BY_HOP_HEADERS.contains(name.toLowerCase())) {
                                responseHeaders.put(name, values);
                            }
                        });
                        responseHeaders.set("X-Gateway-Auth", "verified");
                        return new ResponseEntity<>(responseBody, responseHeaders, res.getStatusCode());
                    });
        } catch (RestClientResponseException ex) {
            HttpHeaders errorHeaders = new HttpHeaders();
            ex.getResponseHeaders().forEach((name, values) -> {
                if (!HOP_BY_HOP_HEADERS.contains(name.toLowerCase())) {
                    errorHeaders.put(name, values);
                }
            });
            errorHeaders.set("X-Gateway-Auth", "verified");
            return new ResponseEntity<>(ex.getResponseBodyAsByteArray(), errorHeaders, ex.getStatusCode());
        } catch (Exception ex) {
            log.error("Gateway error proxying request to {}: {}", targetUrl, ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(("Gateway error connecting to downstream service: " + ex.getMessage()).getBytes());
        }
    }

    private String resolveTargetServiceUrl(String path) {
        if (path.startsWith("/api/auth")) {
            return authServiceUrl;
        } else if (path.startsWith("/api/inventory")) {
            return inventoryServiceUrl;
        } else if (path.startsWith("/api/prediction")) {
            return predictionServiceUrl;
        }
        return null;
    }

    private void copyHeaders(HttpServletRequest request, HttpHeaders headers) {
        Enumeration<String> headerNames = request.getHeaderNames();
        if (headerNames != null) {
            while (headerNames.hasMoreElements()) {
                String name = headerNames.nextElement();
                if (!HOP_BY_HOP_HEADERS.contains(name.toLowerCase())) {
                    Enumeration<String> values = request.getHeaders(name);
                    while (values.hasMoreElements()) {
                        headers.add(name, values.nextElement());
                    }
                }
            }
        }
        // Forward authenticated user context verified by Gateway
        Object email = request.getAttribute("gateway_user_email");
        Object role = request.getAttribute("gateway_user_role");
        if (email != null) {
            headers.set("X-User-Email", email.toString());
        }
        if (role != null) {
            headers.set("X-User-Role", role.toString());
        }
        headers.set("X-Forwarded-By", "StockFlow-API-Gateway");
    }
}

package com.stockflow.prediction.controller;

import com.stockflow.prediction.dto.ForecastResponse;
import com.stockflow.prediction.entity.ForecastResult;
import com.stockflow.prediction.service.PredictionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prediction")
public class PredictionController {
    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    /**
     * Generate a forecast for one product and persist the result.
     * Available to every logged-in role.
     *
     * @param days         history window used for the moving average (7-365)
     * @param horizonDays  how far ahead to forecast demand (1-90)
     * @param leadTimeDays days a supplier takes to deliver (0-90)
     */
    @GetMapping("/products/{id}/forecast")
    public ForecastResponse forecast(@PathVariable Long id,
                                     @RequestParam(defaultValue = "30") int days,
                                     @RequestParam(defaultValue = "14") int horizonDays,
                                     @RequestParam(defaultValue = "7") int leadTimeDays,
                                     HttpServletRequest request,
                                     Authentication authentication) {
        String requestedBy = authentication != null ? authentication.getName() : "anonymous";
        return predictionService.forecast(id, days, horizonDays, leadTimeDays,
                request.getHeader(HttpHeaders.AUTHORIZATION), requestedBy);
    }

    /**
     * Retrieve saved forecast history for a product from the prediction DB.
     * Available to every logged-in role.
     */
    @GetMapping("/products/{id}/history")
    public Page<ForecastResult> forecastHistory(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return predictionService.getForecastHistory(id, pageable);
    }

    /**
     * Retrieve all forecasts requested by the currently logged-in user.
     */
    @GetMapping("/my-forecasts")
    public Page<ForecastResult> myForecasts(
            Authentication authentication,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return predictionService.getForecastHistoryByUser(authentication.getName(), pageable);
    }
}

package com.stockflow.prediction.controller;

import com.stockflow.prediction.dto.ForecastResponse;
import com.stockflow.prediction.service.PredictionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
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
     * Forecast for one product. Available to every logged-in role.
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
                                     HttpServletRequest request) {
        return predictionService.forecast(id, days, horizonDays, leadTimeDays,
                request.getHeader(HttpHeaders.AUTHORIZATION));
    }
}

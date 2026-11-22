package com.stockflow.prediction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PageDto<T>(List<T> items, int page, int size, long totalElements, int totalPages) {}

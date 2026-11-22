package com.stockflow.auth.dto;

import com.stockflow.auth.entity.Role;

public record UserResponse(Long id, String name, String email, Role role) {}

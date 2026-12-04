package com.javasync.dto;

import com.javasync.model.AuthType;
import com.javasync.model.PaginationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SourceConfigRequest(
 @NotBlank String name, @NotBlank String baseUrl, @NotBlank String endpoint,
 String dataPath, @NotBlank String idPath,
 @NotNull AuthType authType, String authHeader, String authValue,
 String username, String password, @NotNull PaginationType paginationType,
 String pageParam, String sizeParam, Integer pageSize, Integer maxPages, Boolean enabled
) {}

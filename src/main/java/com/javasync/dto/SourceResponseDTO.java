
package com.javasync.dto;

import com.javasync.model.AuthType;
import com.javasync.model.PaginationType;
import java.time.LocalDateTime;

public class SourceResponseDTO {

    private Long id;
    private String name;
    private String baseUrl;
    private String endpoint;
    private String dataPath;
    private String idPath;
    private AuthType authType;
    private PaginationType paginationType;
    private String pageParam;
    private String sizeParam;
    private Integer pageSize;
    private Integer maxPages;
    private Boolean enabled;
    private LocalDateTime createdAt;

    public SourceResponseDTO(
            Long id,
            String name,
            String baseUrl,
            String endpoint,
            String dataPath,
            String idPath,
            AuthType authType,
            PaginationType paginationType,
            String pageParam,
            String sizeParam,
            Integer pageSize,
            Integer maxPages,
            Boolean enabled,
            LocalDateTime createdAt) {

        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.endpoint = endpoint;
        this.dataPath = dataPath;
        this.idPath = idPath;
        this.authType = authType;
        this.paginationType = paginationType;
        this.pageParam = pageParam;
        this.sizeParam = sizeParam;
        this.pageSize = pageSize;
        this.maxPages = maxPages;
        this.enabled = enabled;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getBaseUrl() { return baseUrl; }
    public String getEndpoint() { return endpoint; }
    public String getDataPath() { return dataPath; }
    public String getIdPath() { return idPath; }
    public AuthType getAuthType() { return authType; }
    public PaginationType getPaginationType() { return paginationType; }
    public String getPageParam() { return pageParam; }
    public String getSizeParam() { return sizeParam; }
    public Integer getPageSize() { return pageSize; }
    public Integer getMaxPages() { return maxPages; }
    public Boolean getEnabled() { return enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

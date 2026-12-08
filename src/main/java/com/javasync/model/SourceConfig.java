
package com.javasync.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Table(name = "source_configs")
public class SourceConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @NotBlank
    private String baseUrl;

    @NotBlank
    private String endpoint;

    private String dataPath = "";

    @NotBlank
    private String idPath;

    @Enumerated(EnumType.STRING)
    @NotNull
    private AuthType authType = AuthType.NONE;

    @Column(name = "auth_header", length = 2048)
    private String authHeader;

    @Column(name = "auth_value", length = 2048)
    private String authValue;

    @Column(name = "username", length = 2048)
    private String username;

    @Column(name = "password", length = 2048)
    private String password;

    @Enumerated(EnumType.STRING)
    @NotNull
    private PaginationType paginationType = PaginationType.NONE;

    private String pageParam = "page";
    private String sizeParam = "limit";
    private Integer pageSize = 100;
    private Integer maxPages = 20;
    private Boolean enabled = true;
    private LocalDateTime createdAt = LocalDateTime.now();

    // Nullable to preserve existing source configurations.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String v) {
        baseUrl = v;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String v) {
        endpoint = v;
    }

    public String getDataPath() {
        return dataPath;
    }

    public void setDataPath(String v) {
        dataPath = v;
    }

    public String getIdPath() {
        return idPath;
    }

    public void setIdPath(String v) {
        idPath = v;
    }

    public AuthType getAuthType() {
        return authType;
    }

    public void setAuthType(AuthType v) {
        authType = v;
    }

    public String getAuthHeader() {
        return authHeader;
    }

    public void setAuthHeader(String v) {
        authHeader = v;
    }

    public String getAuthValue() {
        return authValue;
    }

    public void setAuthValue(String v) {
        authValue = v;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String v) {
        username = v;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String v) {
        password = v;
    }

    public PaginationType getPaginationType() {
        return paginationType;
    }

    public void setPaginationType(PaginationType v) {
        paginationType = v;
    }

    public String getPageParam() {
        return pageParam;
    }

    public void setPageParam(String v) {
        pageParam = v;
    }

    public String getSizeParam() {
        return sizeParam;
    }

    public void setSizeParam(String v) {
        sizeParam = v;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer v) {
        pageSize = v;
    }

    public Integer getMaxPages() {
        return maxPages;
    }

    public void setMaxPages(Integer v) {
        maxPages = v;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean v) {
        enabled = v;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime v) {
        createdAt = v;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }
}

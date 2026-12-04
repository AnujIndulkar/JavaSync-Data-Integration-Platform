
package com.javasync.service;

import com.javasync.dto.SourceConfigRequest;
import com.javasync.model.SourceConfig;
import com.javasync.repository.SourceConfigRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SourceConfigService {

    private final SourceConfigRepository repository;
    private final CredentialEncryptionService encryptionService;

    public SourceConfigService(
            SourceConfigRepository repository,
            CredentialEncryptionService encryptionService
    ) {
        this.repository = repository;
        this.encryptionService = encryptionService;
    }

    public List<SourceConfig> findAll() {
        return repository.findAll();
    }

    public SourceConfig findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Source not found: " + id)
                );
    }

    public SourceConfig create(SourceConfigRequest request) {
        return repository.save(map(new SourceConfig(), request));
    }

    public SourceConfig update(Long id, SourceConfigRequest request) {
        SourceConfig existingSource = findById(id);
        return repository.save(map(existingSource, request));
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    private SourceConfig map(
            SourceConfig source,
            SourceConfigRequest request
    ) {

        source.setName(request.name());
        source.setBaseUrl(request.baseUrl());
        source.setEndpoint(request.endpoint());

        source.setDataPath(
                request.dataPath() == null ? "" : request.dataPath()
        );

        source.setIdPath(request.idPath());
        source.setAuthType(request.authType());

        // Only update credentials when they are supplied.
        // Null means preserve the existing value.
        // Empty string means clear the credential.

        if (request.authHeader() != null) {
            source.setAuthHeader(
                    encryptionService.encrypt(request.authHeader())
            );
        }

        if (request.authValue() != null) {
            source.setAuthValue(
                    encryptionService.encrypt(request.authValue())
            );
        }

        if (request.username() != null) {
            source.setUsername(
                    encryptionService.encrypt(request.username())
            );
        }

        if (request.password() != null) {
            source.setPassword(
                    encryptionService.encrypt(request.password())
            );
        }

        source.setPaginationType(request.paginationType());

        source.setPageParam(
                request.pageParam() == null ? "page" : request.pageParam()
        );

        source.setSizeParam(
                request.sizeParam() == null ? "limit" : request.sizeParam()
        );

        source.setPageSize(
                request.pageSize() == null ? 100 : request.pageSize()
        );

        source.setMaxPages(
                request.maxPages() == null ? 20 : request.maxPages()
        );

        source.setEnabled(
                request.enabled() == null || request.enabled()
        );

        return source;
    }
}

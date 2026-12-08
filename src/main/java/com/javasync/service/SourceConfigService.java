
package com.javasync.service;

import com.javasync.dto.SourceConfigRequest;
import com.javasync.model.SourceConfig;
import com.javasync.model.User;
import com.javasync.repository.SourceConfigRepository;
import com.javasync.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SourceConfigService {

    private final SourceConfigRepository repository;
    private final UserRepository userRepository;
    private final CredentialEncryptionService encryptionService;

    public SourceConfigService(
            SourceConfigRepository repository,
            UserRepository userRepository,
            CredentialEncryptionService encryptionService
    ) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.encryptionService = encryptionService;
    }

    public List<SourceConfig> findAll() {
        User currentUser = getCurrentUser();
        return repository.findAllByOwner_Id(currentUser.getId());
    }

    public SourceConfig findById(Long id) {
        User currentUser = getCurrentUser();

        return repository.findByIdAndOwner_Id(id, currentUser.getId())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Source not found"
                        )
                );
    }

    public SourceConfig create(SourceConfigRequest request) {
        User currentUser = getCurrentUser();

        SourceConfig source = map(new SourceConfig(), request);
        source.setOwner(currentUser);

        return repository.save(source);
    }

    public SourceConfig update(Long id, SourceConfigRequest request) {
        SourceConfig existingSource = findById(id);

        return repository.save(map(existingSource, request));
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    private User getCurrentUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {
            throw new IllegalStateException("User is not authenticated");
        }

        return userRepository.findByEmail(
                authentication.getName().trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalStateException("Authenticated user not found")
        );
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

        // Null preserves existing credentials; empty clears them.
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

        // Preserve the existing value when enabled is omitted on update.
        if (request.enabled() != null) {
            source.setEnabled(request.enabled());
        } else if (source.getEnabled() == null) {
            source.setEnabled(true);
        }

        return source;
    }
}

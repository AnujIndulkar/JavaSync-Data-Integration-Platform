
package com.javasync.service;

import com.javasync.model.*;
import com.javasync.repository.SourceConfigRepository;
import com.javasync.repository.SyncExecutionRepository;
import com.javasync.repository.UserRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SyncService {

    private final SourceConfigRepository sources;
    private final SyncExecutionRepository executions;
    private final ConnectorEngine engine;
    private final UserRepository users;

    private final Set<Long> activeSourceIds =
            ConcurrentHashMap.newKeySet();

    public SyncService(
            SourceConfigRepository sources,
            SyncExecutionRepository executions,
            ConnectorEngine engine,
            UserRepository users
    ) {
        this.sources = sources;
        this.executions = executions;
        this.engine = engine;
        this.users = users;
    }

    public Long currentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {
            throw new IllegalStateException("User is not authenticated");
        }

        return users.findByEmail(
                authentication.getName().trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalStateException("Authenticated user not found")
        ).getId();
    }

    public List<SyncExecution> history(Long ownerId) {
        return executions.findLatestHistoryByOwnerId(ownerId);
    }

    public List<SyncExecution> history() {
        return executions.findTop50ByOrderByStartedAtDesc();
    }

    // Validate ownership before returning an accepted response.
    public void validateOwnership(Long sourceId, Long ownerId) {

        sources.findByIdAndOwner_Id(sourceId, ownerId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Source not found"
                        )
                );
    }

    // Runs asynchronously after the controller validates ownership.
    @Async("syncExecutor")
    public void triggerAsync(Long sourceId, Long ownerId) {

        SourceConfig source =
                sources.findByIdAndOwner_Id(sourceId, ownerId)
                        .orElse(null);

        if (source != null) {
            run(sourceId);
        }
    }

    // Retained for internal scheduler and existing tests.
    @Async("syncExecutor")
    public void triggerAsync(Long sourceId) {
        run(sourceId);
    }

    @Async("syncExecutor")
    public void runAllEnabled(Long ownerId) {

        List<SourceConfig> enabledSources =
                sources.findByEnabledTrueAndOwner_Id(ownerId);

        for (SourceConfig source : enabledSources) {
            run(source.getId());
        }
    }

    // Global scheduler operation; keeps legacy sources available internally.
    @Async("syncExecutor")
    public void runAllEnabled() {

        List<SourceConfig> enabledSources =
                sources.findByEnabledTrue();

        for (SourceConfig source : enabledSources) {
            run(source.getId());
        }
    }

    public SyncExecution run(Long sourceId) {

        SourceConfig source = sources.findById(sourceId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Source not found"
                        )
                );

        if (!activeSourceIds.add(sourceId)) {

            SyncExecution rejected = new SyncExecution();
            LocalDateTime now = LocalDateTime.now();

            rejected.setSourceId(source.getId());
            rejected.setSourceName(source.getName());
            rejected.setStatus(SyncStatus.FAILED);
            rejected.setStartedAt(now);
            rejected.setFinishedAt(now);
            rejected.setMessage(
                    "Sync already in progress for this source"
            );

            return executions.save(rejected);
        }

        try {

            SyncExecution execution = new SyncExecution();
            execution.setSourceId(source.getId());
            execution.setSourceName(source.getName());
            execution.setStatus(SyncStatus.RUNNING);
            execution.setStartedAt(LocalDateTime.now());
            execution.setMessage("Sync started");

            executions.save(execution);

            try {

                SyncResult result = engine.sync(source);

                execution.setRecordsRead(result.recordsRead());
                execution.setRecordsWritten(result.recordsWritten());
                execution.setStatus(SyncStatus.SUCCESS);
                execution.setMessage("Sync completed");

            } catch (Exception ex) {

                execution.setStatus(SyncStatus.FAILED);
                execution.setMessage(
                        "Sync failed. Check application logs for details."
                );

            } finally {

                execution.setFinishedAt(LocalDateTime.now());
                executions.save(execution);
            }

            return execution;

        } finally {
            activeSourceIds.remove(sourceId);
        }
    }
}

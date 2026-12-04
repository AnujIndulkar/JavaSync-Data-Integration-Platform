
package com.javasync.service;

import com.javasync.model.*;
import com.javasync.repository.SourceConfigRepository;
import com.javasync.repository.SyncExecutionRepository;
import org.springframework.scheduling.annotation.Async;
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

    // Tracks source IDs that currently have a running sync.
    private final Set<Long> activeSourceIds = ConcurrentHashMap.newKeySet();

    public SyncService(SourceConfigRepository sources,
                       SyncExecutionRepository executions,
                       ConnectorEngine engine) {
        this.sources = sources;
        this.executions = executions;
        this.engine = engine;
    }

    public List<SyncExecution> history() {
        return executions.findTop50ByOrderByStartedAtDesc();
    }

    @Async("syncExecutor")
    public void triggerAsync(Long sourceId) {
        run(sourceId);
    }

    @Async("syncExecutor")
    public void runAllEnabled() {
        List<SourceConfig> enabledSources = sources.findByEnabledTrue();

        for (SourceConfig source : enabledSources) {
            run(source.getId());
        }
    }

    public SyncExecution run(Long sourceId) {

        SourceConfig source = sources.findById(sourceId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Source not found: " + sourceId));

        // Reject another sync if this source is already running.
        if (!activeSourceIds.add(sourceId)) {

            SyncExecution rejected = new SyncExecution();
            LocalDateTime now = LocalDateTime.now();

            rejected.setSourceId(source.getId());
            rejected.setSourceName(source.getName());
            rejected.setStatus(SyncStatus.FAILED);
            rejected.setStartedAt(now);
            rejected.setFinishedAt(now);
            rejected.setMessage("Sync already in progress for this source");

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

                String errorMessage = ex.getMessage();

                execution.setMessage(errorMessage == null
                        ? "Sync failed due to an unexpected error"
                        : errorMessage);

            } finally {

                execution.setFinishedAt(LocalDateTime.now());
                executions.save(execution);
            }

            return execution;

        } finally {
            // Always release the lock, even if an unexpected error occurs.
            activeSourceIds.remove(sourceId);
        }
    }
}

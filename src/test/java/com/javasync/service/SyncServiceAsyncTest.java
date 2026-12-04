
package com.javasync.service;

import com.javasync.model.*;
import com.javasync.repository.SourceConfigRepository;
import com.javasync.repository.SyncExecutionRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
class SyncServiceAsyncTest {

    @Autowired
    private SyncService syncService;

    @MockBean
    private SourceConfigRepository sources;

    @MockBean
    private SyncExecutionRepository executions;

    @MockBean
    private ConnectorEngine engine;

    @Test
    void shouldExecuteSyncOnBackgroundThread() throws Exception {

        SourceConfig source = createSource(1L, "Test Source");

        when(sources.findById(1L))
                .thenReturn(Optional.of(source));

        CountDownLatch syncStarted = new CountDownLatch(1);
        CountDownLatch releaseSync = new CountDownLatch(1);
        CountDownLatch syncFinished = new CountDownLatch(1);

        AtomicReference<String> threadName = new AtomicReference<>();

        when(engine.sync(source)).thenAnswer(invocation -> {

            threadName.set(Thread.currentThread().getName());

            syncStarted.countDown();

            try {
                if (!releaseSync.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Test timed out");
                }

                return new SyncResult(10, 10);

            } finally {
                syncFinished.countDown();
            }
        });

        CompletableFuture<Void> caller = CompletableFuture.runAsync(
                () -> syncService.triggerAsync(1L)
        );

        try {
            // The caller should return without waiting for the sync.
            caller.get(2, TimeUnit.SECONDS);

            assertTrue(
                    syncStarted.await(2, TimeUnit.SECONDS),
                    "Background sync did not start"
            );

            assertNotNull(threadName.get());

            assertTrue(
                    threadName.get().startsWith("javasync-"),
                    "Sync should execute using the configured background executor"
            );

        } finally {
            releaseSync.countDown();
        }

        assertTrue(
                syncFinished.await(2, TimeUnit.SECONDS),
                "Background sync did not finish"
        );
    }

    @Test
    void shouldContinueSyncingWhenOneSourceFails() throws Exception {

        SourceConfig firstSource = createSource(1L, "First Source");
        SourceConfig secondSource = createSource(2L, "Second Source");

        when(sources.findByEnabledTrue())
                .thenReturn(List.of(firstSource, secondSource));

        // run() fetches each source again by ID.
        when(sources.findById(1L))
                .thenReturn(Optional.of(firstSource));

        when(sources.findById(2L))
                .thenReturn(Optional.of(secondSource));

        CountDownLatch completedExecutions = new CountDownLatch(2);

        List<SyncStatus> finalStatuses = new CopyOnWriteArrayList<>();

        doAnswer(invocation -> {

            SyncExecution execution = invocation.getArgument(0);

            if (execution.getStatus() == SyncStatus.SUCCESS
                    || execution.getStatus() == SyncStatus.FAILED) {

                finalStatuses.add(execution.getStatus());
                completedExecutions.countDown();
            }

            return execution;

        }).when(executions).save(any(SyncExecution.class));

        when(engine.sync(any(SourceConfig.class))).thenAnswer(invocation -> {

            SourceConfig requestedSource = invocation.getArgument(0);

            if (requestedSource.getId().equals(1L)) {
                throw new RuntimeException("First source failed");
            }

            return new SyncResult(5, 5);
        });

        CompletableFuture<Void> caller = CompletableFuture.runAsync(
                () -> syncService.runAllEnabled()
        );

        caller.get(2, TimeUnit.SECONDS);

        assertTrue(
                completedExecutions.await(5, TimeUnit.SECONDS),
                "Both source executions should finish"
        );

        verify(engine).sync(firstSource);
        verify(engine).sync(secondSource);

        assertEquals(2, finalStatuses.size());

        assertTrue(finalStatuses.contains(SyncStatus.FAILED));
        assertTrue(finalStatuses.contains(SyncStatus.SUCCESS));
    }

    private SourceConfig createSource(Long id, String name) {

        SourceConfig source = new SourceConfig();

        source.setId(id);
        source.setName(name);
        source.setEnabled(true);

        return source;
    }
}

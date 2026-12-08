
package com.javasync.service;

import com.javasync.model.*;
import com.javasync.repository.SourceConfigRepository;
import com.javasync.repository.SyncExecutionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    @Mock
    private SourceConfigRepository sources;

    @Mock
    private SyncExecutionRepository executions;

    @Mock
    private ConnectorEngine engine;

    @InjectMocks
    private SyncService syncService;

    private SourceConfig source;

    @BeforeEach
    void setUp() {
        source = new SourceConfig();
        source.setId(1L);
        source.setName("Test Source");
        source.setEnabled(true);
    }

    @Test
    void shouldReturnExecutionHistory() {

        List<SyncExecution> history = List.of(new SyncExecution());

        when(executions.findTop50ByOrderByStartedAtDesc())
                .thenReturn(history);

        List<SyncExecution> result = syncService.history();

        assertEquals(1, result.size());

        verify(executions).findTop50ByOrderByStartedAtDesc();
    }

    @Test
    void shouldCompleteSyncSuccessfully() throws Exception {

        when(sources.findById(1L)).thenReturn(Optional.of(source));

        when(engine.sync(source))
                .thenReturn(new SyncResult(12, 10));

        SyncExecution result = syncService.run(1L);

        assertEquals(SyncStatus.SUCCESS, result.getStatus());
        assertEquals(12, result.getRecordsRead());
        assertEquals(10, result.getRecordsWritten());
        assertEquals("Sync completed", result.getMessage());

        assertNotNull(result.getStartedAt());
        assertNotNull(result.getFinishedAt());

        verify(executions, times(2)).save(any(SyncExecution.class));
    }

    @Test
    void shouldMarkExecutionAsFailedWhenSyncFails() throws Exception {

        when(sources.findById(1L)).thenReturn(Optional.of(source));

        when(engine.sync(source))
                .thenThrow(new RuntimeException("External API failed"));

        SyncExecution result = syncService.run(1L);

        assertEquals(SyncStatus.FAILED, result.getStatus());
        assertEquals(
                "Sync failed. Check application logs for details.",
                result.getMessage()
        );

        assertNotNull(result.getStartedAt());
        assertNotNull(result.getFinishedAt());

        verify(executions, times(2)).save(any(SyncExecution.class));
    }

    @Test
    void shouldThrowExceptionWhenSourceDoesNotExist() {

        when(sources.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> syncService.run(99L)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals("Source not found", exception.getReason());

        verify(executions, never()).save(any(SyncExecution.class));
        verifyNoInteractions(engine);
    }

    @Test
    void shouldRejectDuplicateSyncForSameSource() throws Exception {

        when(sources.findById(1L)).thenReturn(Optional.of(source));

        when(executions.save(any(SyncExecution.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CountDownLatch syncStarted = new CountDownLatch(1);
        CountDownLatch allowSyncToFinish = new CountDownLatch(1);

        when(engine.sync(source)).thenAnswer(invocation -> {

            syncStarted.countDown();

            if (!allowSyncToFinish.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Test timed out");
            }

            return new SyncResult(10, 10);
        });

        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {

            // Start the first sync in a separate thread.
            Future<SyncExecution> firstSync =
                    executor.submit(() -> syncService.run(1L));

            // Wait until the first sync reaches the engine.
            assertTrue(
                    syncStarted.await(3, TimeUnit.SECONDS),
                    "First sync did not start in time"
            );

            // Attempt another sync for the same source.
            SyncExecution secondSync = syncService.run(1L);

            assertEquals(SyncStatus.FAILED, secondSync.getStatus());

            assertEquals(
                    "Sync already in progress for this source",
                    secondSync.getMessage()
            );

            // The engine should only have been called once so far.
            verify(engine, times(1)).sync(source);

            // Allow the first sync to finish.
            allowSyncToFinish.countDown();

            SyncExecution firstResult =
                    firstSync.get(3, TimeUnit.SECONDS);

            assertEquals(SyncStatus.SUCCESS, firstResult.getStatus());

            verify(engine, times(1)).sync(source);

        } finally {

            // Ensure the waiting thread is released even if an assertion fails.
            allowSyncToFinish.countDown();
            executor.shutdownNow();
        }
    }
}

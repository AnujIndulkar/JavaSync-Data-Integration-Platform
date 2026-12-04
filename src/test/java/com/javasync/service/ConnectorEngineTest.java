
package com.javasync.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.javasync.model.AuthType;
import com.javasync.model.PaginationType;
import com.javasync.model.SourceConfig;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ConnectorEngineTest {

    // Creates a mock persistence service.
    // It returns the number of records received.
    private RecordPersistenceService mockPersistenceService() {

        RecordPersistenceService persistenceService =
                mock(RecordPersistenceService.class);

        when(persistenceService.persistRecords(anyList()))
                .thenAnswer(invocation ->
                        ((List<?>) invocation.getArgument(0)).size()
                );

        return persistenceService;
    }

    // Creates ConnectorEngine with short retry delays.
    private ConnectorEngine createEngine(
            RestClient client,
            RecordPersistenceService persistenceService
    ) {

        CredentialEncryptionService encryptionService =
                new CredentialEncryptionService();

        ConnectorEngine engine = new ConnectorEngine(
                client,
                new ObjectMapper(),
                persistenceService,
                encryptionService
        );

        ReflectionTestUtils.setField(engine, "maxAttempts", 3);
        ReflectionTestUtils.setField(engine, "initialDelay", 1L);

        return engine;
    }

    // Creates a common source configuration.
    private SourceConfig createSource(String name, String endpoint) {

        SourceConfig source = new SourceConfig();

        source.setId(1L);
        source.setName(name);
        source.setBaseUrl("https://example.com");
        source.setEndpoint(endpoint);
        source.setDataPath("");
        source.setIdPath("/id");
        source.setAuthType(AuthType.NONE);
        source.setPaginationType(PaginationType.NONE);
        source.setEnabled(true);

        return source;
    }

    @Test
    void shouldRetryFailedRequestAndSucceedOnThirdAttempt() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Retry Test", "/users");

        String url = "https://example.com/users";

        server.expect(requestTo(url))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        server.expect(requestTo(url))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        server.expect(requestTo(url))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":\"Test User\"}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(1, result.recordsRead());
        assertEquals(1, result.recordsWritten());

        server.verify();

        verify(persistenceService, times(1))
                .persistRecords(argThat(list -> list.size() == 1));
    }

    @Test
    void shouldSendApiKeyInRequestHeader() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("API Key Test", "/users");

        source.setAuthType(AuthType.API_KEY);
        source.setAuthHeader("X-Test-Key");
        source.setAuthValue("secret123");

        server.expect(requestTo("https://example.com/users"))
                .andExpect(header("X-Test-Key", "secret123"))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":\"Test User\"}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(1, result.recordsRead());
        assertEquals(1, result.recordsWritten());

        server.verify();

        verify(persistenceService).persistRecords(
                argThat(list -> list.size() == 1)
        );
    }

    @Test
    void shouldSendBearerTokenInRequestHeader() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Bearer Token Test", "/users");

        source.setAuthType(AuthType.BEARER);
        source.setAuthValue("my-secret-token");

        server.expect(requestTo("https://example.com/users"))
                .andExpect(header(
                        "Authorization",
                        "Bearer my-secret-token"
                ))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":\"Test User\"}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(1, result.recordsRead());
        assertEquals(1, result.recordsWritten());

        server.verify();

        verify(persistenceService).persistRecords(
                argThat(list -> list.size() == 1)
        );
    }

    @Test
    void shouldSendBasicAuthenticationHeader() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Basic Auth Test", "/users");

        source.setAuthType(AuthType.BASIC);
        source.setUsername("testuser");
        source.setPassword("testpass");

        String expectedHeader = "Basic " +
                java.util.Base64.getEncoder().encodeToString(
                        "testuser:testpass".getBytes(
                                java.nio.charset.StandardCharsets.UTF_8
                        )
                );

        server.expect(requestTo("https://example.com/users"))
                .andExpect(header("Authorization", expectedHeader))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":\"Test User\"}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(1, result.recordsRead());
        assertEquals(1, result.recordsWritten());

        server.verify();

        verify(persistenceService).persistRecords(
                argThat(list -> list.size() == 1)
        );
    }

    @Test
    void shouldFetchMultiplePagesAndSaveRecords() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Pagination Test", "/users");

        source.setPaginationType(PaginationType.PAGE);
        source.setPageParam("page");
        source.setSizeParam("limit");
        source.setPageSize(2);
        source.setMaxPages(2);

        server.expect(requestTo(
                        "https://example.com/users?page=1&limit=2"
                ))
                .andRespond(withSuccess(
                        "[{\"id\":1},{\"id\":2}]",
                        MediaType.APPLICATION_JSON
                ));

        server.expect(requestTo(
                        "https://example.com/users?page=2&limit=2"
                ))
                .andRespond(withSuccess(
                        "[{\"id\":3},{\"id\":4}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(4, result.recordsRead());
        assertEquals(4, result.recordsWritten());

        server.verify();

        verify(persistenceService).persistRecords(
                argThat(list -> list.size() == 4)
        );
    }

    @Test
    void shouldSendUpdatedRecordPayloadToPersistenceService()
            throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Upsert Test", "/users");

        server.expect(requestTo("https://example.com/users"))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":\"Updated User\"}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(1, result.recordsRead());
        assertEquals(1, result.recordsWritten());

        verify(persistenceService).persistRecords(
                argThat(list ->
                        list.size() == 1 &&
                                list.get(0).getExternalId().equals("1") &&
                                list.get(0).getPayload().equals(
                                        "{\"id\":1,\"name\":\"Updated User\"}"
                                )
                )
        );

        server.verify();
    }

    @Test
    void shouldNotRetryWhenApiReturns404() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("404 Test", "/invalid");

        server.expect(requestTo("https://example.com/invalid"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(
                RestClientResponseException.class,
                () -> engine.sync(source)
        );

        server.verify();

        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldFailWhenDataPathDoesNotExist() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Invalid DataPath Test", "/users");

        source.setDataPath("/products");

        server.expect(requestTo("https://example.com/users"))
                .andRespond(withSuccess(
                        "{\"users\":[{\"id\":1,\"name\":\"Anuj\"}]}",
                        MediaType.APPLICATION_JSON
                ));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> engine.sync(source)
        );

        assertEquals(
                "dataPath not found: /products",
                exception.getMessage()
        );

        server.verify();

        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldFailWhenDataPathDoesNotPointToArray() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Invalid Array Test", "/users");

        source.setDataPath("/users");

        server.expect(requestTo("https://example.com/users"))
                .andRespond(withSuccess(
                        "{\"users\":{\"id\":1,\"name\":\"Anuj\"}}",
                        MediaType.APPLICATION_JSON
                ));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> engine.sync(source)
        );

        assertEquals(
                "Configured dataPath must point to a JSON array",
                exception.getMessage()
        );

        server.verify();

        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldFailWhenApiReturnsInvalidJson() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Invalid JSON Test", "/users");

        server.expect(requestTo("https://example.com/users"))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":",
                        MediaType.APPLICATION_JSON
                ));

        assertThrows(
                RestClientException.class,
                () -> engine.sync(source)
        );

        server.verify();

        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldHandleEmptyApiResponse() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Empty Response Test", "/users");

        server.expect(requestTo("https://example.com/users"))
                .andRespond(withSuccess(
                        "[]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        assertEquals(0, result.recordsRead());
        assertEquals(0, result.recordsWritten());

        server.verify();

        verifyNoInteractions(persistenceService);
    }

    // New test: all API items are counted, but records without IDs
    // are not sent to the persistence service.
    @Test
    void shouldCountRecordsWithoutExternalIdAsReadButNotWritten()
            throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Missing External ID Test", "/users");

        server.expect(requestTo("https://example.com/users"))
                .andRespond(withSuccess(
                        "[{\"id\":1,\"name\":\"Valid User\"}," +
                                "{\"name\":\"User Without ID\"}]",
                        MediaType.APPLICATION_JSON
                ));

        SyncResult result = engine.sync(source);

        // Both API response items were read.
        assertEquals(2, result.recordsRead());

        // Only the record with an external ID was written.
        assertEquals(1, result.recordsWritten());

        server.verify();

        verify(persistenceService, times(1)).persistRecords(
                argThat(list ->
                        list.size() == 1 &&
                                list.get(0).getExternalId().equals("1")
                )
        );
    }

    @Test
    void shouldStopAtConfiguredMaximumPages() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Maximum Pages Test", "/users");

        source.setPaginationType(PaginationType.PAGE);
        source.setPageParam("page");
        source.setSizeParam("limit");
        source.setPageSize(2);
        source.setMaxPages(3);

        for (int page = 1; page <= 3; page++) {

            server.expect(requestTo(
                    "https://example.com/users?page=" + page + "&limit=2"
            )).andRespond(withSuccess(
                    "[{\"id\":" + (page * 2 - 1) +
                            "},{\"id\":" + (page * 2) + "}]",
                    MediaType.APPLICATION_JSON
            ));
        }

        SyncResult result = engine.sync(source);

        assertEquals(6, result.recordsRead());
        assertEquals(6, result.recordsWritten());

        server.verify();

        verify(persistenceService).persistRecords(
                argThat(list -> list.size() == 6)
        );
    }

    @Test
    void shouldStopPaginationWhenPageIsNotFull() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Incomplete Page Test", "/users");

        source.setPaginationType(PaginationType.PAGE);
        source.setPageParam("page");
        source.setSizeParam("limit");
        source.setPageSize(2);
        source.setMaxPages(5);

        server.expect(requestTo(
                "https://example.com/users?page=1&limit=2"
        )).andRespond(withSuccess(
                "[{\"id\":1,\"name\":\"Anuj\"}]",
                MediaType.APPLICATION_JSON
        ));

        SyncResult result = engine.sync(source);

        assertEquals(1, result.recordsRead());
        assertEquals(1, result.recordsWritten());

        server.verify();

        verify(persistenceService).persistRecords(
                argThat(list -> list.size() == 1)
        );
    }

    @Test
    void shouldNotPersistRecordsWhenLaterPageFails() throws Exception {

        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestClient client = builder.build();

        RecordPersistenceService persistenceService =
                mockPersistenceService();

        ConnectorEngine engine =
                createEngine(client, persistenceService);

        SourceConfig source =
                createSource("Partial Sync Failure Test", "/users");

        source.setPaginationType(PaginationType.PAGE);
        source.setPageParam("page");
        source.setSizeParam("limit");
        source.setPageSize(2);
        source.setMaxPages(2);

        // Page 1 succeeds and returns two records.
        server.expect(requestTo(
                "https://example.com/users?page=1&limit=2"
        )).andRespond(withSuccess(
                "[{\"id\":1},{\"id\":2}]",
                MediaType.APPLICATION_JSON
        ));

        // Page 2 fails on all three retry attempts.
        String page2Url =
                "https://example.com/users?page=2&limit=2";

        for (int attempt = 1; attempt <= 3; attempt++) {
            server.expect(requestTo(page2Url))
                    .andRespond(withStatus(
                            HttpStatus.INTERNAL_SERVER_ERROR
                    ));
        }

        // Sync should fail after exhausting retries.
        assertThrows(
                IllegalStateException.class,
                () -> engine.sync(source)
        );

        server.verify();

        // No records should be persisted, even though page 1 succeeded.
        verifyNoInteractions(persistenceService);
    }
}


package com.javasync.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javasync.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class ConnectorEngine {

    private final RestClient client;
    private final ObjectMapper mapper;
    private final RecordPersistenceService persistenceService;
    private final CredentialEncryptionService encryptionService;

    @Value("${javasync.retry.max-attempts:3}")
    private int maxAttempts;

    @Value("${javasync.retry.initial-delay-ms:1000}")
    private long initialDelay;

    public ConnectorEngine(
            RestClient client,
            ObjectMapper mapper,
            RecordPersistenceService persistenceService,
            CredentialEncryptionService encryptionService
    ) {
        this.client = client;
        this.mapper = mapper;
        this.persistenceService = persistenceService;
        this.encryptionService = encryptionService;
    }

    public SyncResult sync(SourceConfig source) throws Exception {

        if (Boolean.FALSE.equals(source.getEnabled())) {
            throw new IllegalStateException("Source is disabled");
        }

        List<StoredRecord> pendingRecords = new ArrayList<>();
        int recordsRead = 0;

        int pages = source.getPaginationType() == PaginationType.PAGE
                ? source.getMaxPages()
                : 1;

        for (int page = 1; page <= pages; page++) {

            String url = buildUrl(source, page);

            JsonNode root = fetchWithRetry(source, url);

            JsonNode data = source.getDataPath().isBlank()
                    ? root
                    : root.at(source.getDataPath());

            if (data.isMissingNode() || data.isNull()) {
                throw new IllegalStateException(
                        "dataPath not found: " + source.getDataPath()
                );
            }

            if (!data.isArray()) {
                throw new IllegalStateException(
                        "Configured dataPath must point to a JSON array"
                );
            }

            if (data.isEmpty()) {
                break;
            }

            recordsRead += data.size();

            for (JsonNode item : data) {

                JsonNode idNode = item.at(source.getIdPath());

                if (idNode.isMissingNode() || idNode.isNull()) {
                    continue;
                }

                StoredRecord record = new StoredRecord();

                record.setSourceId(source.getId());
                record.setExternalId(idNode.asText());
                record.setPayload(mapper.writeValueAsString(item));
                record.setSyncedAt(LocalDateTime.now());

                pendingRecords.add(record);
            }

            if (source.getPaginationType() == PaginationType.NONE
                    || data.size() < source.getPageSize()) {
                break;
            }
        }

        if (pendingRecords.isEmpty()) {
            return new SyncResult(recordsRead, 0);
        }

        int recordsWritten =
                persistenceService.persistRecords(pendingRecords);

        return new SyncResult(recordsRead, recordsWritten);
    }

    private String buildUrl(SourceConfig s, int page) {

        String base = s.getBaseUrl().replaceAll("/+$", "");
        String endpoint = s.getEndpoint().replaceAll("^/+", "");

        String url = base + "/" + endpoint;

        if (s.getPaginationType() == PaginationType.PAGE) {

            String separator = url.contains("?") ? "&" : "?";

            url += separator
                    + s.getPageParam() + "=" + page
                    + "&" + s.getSizeParam() + "=" + s.getPageSize();
        }

        return url;
    }

    private JsonNode fetchWithRetry(SourceConfig source, String url)
            throws Exception {

        long delay = initialDelay;
        Exception last = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            try {

                RestClient.RequestHeadersSpec<?> request =
                        client.get()
                                .uri(url)
                                .headers(h -> applyAuth(h, source));

                return request.retrieve().body(JsonNode.class);

            } catch (RestClientResponseException ex) {

                last = ex;

                int status = ex.getStatusCode().value();

                if (status != 429 && status < 500) {
                    throw ex;
                }

                if (attempt == maxAttempts) {
                    break;
                }

                String retryAfter = ex.getResponseHeaders() != null
                        ? ex.getResponseHeaders().getFirst("Retry-After")
                        : null;

                long wait = delay;

                if (retryAfter != null) {
                    try {
                        wait = Math.max(
                                wait,
                                Long.parseLong(retryAfter) * 1000
                        );
                    } catch (NumberFormatException ignored) {
                    }
                }

                Thread.sleep(Math.min(wait, 15000));
                delay = Math.min(delay * 2, 15000);

            } catch (ResourceAccessException ex) {

                last = ex;

                if (attempt == maxAttempts) {
                    break;
                }

                Thread.sleep(Math.min(delay, 15000));
                delay = Math.min(delay * 2, 15000);
            }
        }

        throw new IllegalStateException(
                "Request failed after " + maxAttempts
                        + " attempts: "
                        + (last == null ? "unknown" : last.getMessage()),
                last
        );
    }

    private void applyAuth(HttpHeaders headers, SourceConfig s) {

        switch (s.getAuthType()) {

            case API_KEY -> {

                String authHeader =
                        encryptionService.decryptIfEncrypted(s.getAuthHeader());

                String authValue =
                        encryptionService.decryptIfEncrypted(s.getAuthValue());

                headers.set(
                        authHeader == null || authHeader.isBlank()
                                ? "X-API-Key"
                                : authHeader,
                        authValue
                );
            }

            case BEARER -> {

                String token =
                        encryptionService.decryptIfEncrypted(s.getAuthValue());

                headers.setBearerAuth(token);
            }

            case BASIC -> {

                String username =
                        encryptionService.decryptIfEncrypted(s.getUsername());

                String password =
                        encryptionService.decryptIfEncrypted(s.getPassword());

                String raw = (username == null ? "" : username)
                        + ":"
                        + (password == null ? "" : password);

                headers.set(
                        HttpHeaders.AUTHORIZATION,
                        "Basic " + Base64.getEncoder().encodeToString(
                                raw.getBytes(StandardCharsets.UTF_8)
                        )
                );
            }

            case NONE -> {
            }
        }
    }
}

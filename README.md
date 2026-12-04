# JavaSync – Multi-Source REST API Data Connector

JavaSync is a learning/portfolio project that demonstrates a configurable connector engine:
- Multiple REST API source configurations
- NONE, API_KEY, BEARER and BASIC authentication
- Page-number pagination
- JSON extraction using JSON Pointer paths
- Retry with exponential backoff for network errors, HTTP 429 and 5xx responses
- MySQL persistence with source + external ID deduplication/upsert
- Asynchronous sync execution using a bounded thread pool
- Optional scheduled syncs
- Sync execution history and record browsing APIs

> This is a portfolio-grade starter, not production-ready infrastructure. Before production use, add secret encryption, authorization, per-source concurrency locks, robust cursor/offset pagination, transaction batching, metrics, distributed scheduling, SSRF protection, schema evolution, and integration tests.

## Requirements
- Java 17+
- Maven 3.8+
- Docker Desktop (recommended) or MySQL 8

## Run MySQL
```bash
docker compose up -d
```
Default database credentials are root/root for local development only.

## Run application
```bash
mvn spring-boot:run
```
API base URL: `http://localhost:8080`

## Create a JSONPlaceholder connector
JSONPlaceholder returns an array at the root. The JSON Pointer for the root array is an empty string, but this starter validates `dataPath` as non-empty. Use `/`? JSON Pointer `/` selects a property with an empty key, so instead create an API wrapper returning an object with an array field, or change the DTO/entity validation and configure an empty dataPath to use the root array.

Example source request:
```json
{
  "name": "JSONPlaceholder Posts",
  "baseUrl": "https://jsonplaceholder.typicode.com",
  "endpoint": "posts",
  "dataPath": "",
  "idPath": "/id",
  "authType": "NONE",
  "paginationType": "NONE",
  "pageParam": "page",
  "sizeParam": "limit",
  "pageSize": 100,
  "maxPages": 1,
  "enabled": true
}
```
For APIs returning `{ "data": [...] }`, set `dataPath` to `/data`.

### API endpoints
| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/sources` | List source configurations |
| POST | `/api/sources` | Create a connector |
| GET | `/api/sources/{id}` | Get a connector |
| PUT | `/api/sources/{id}` | Update a connector |
| DELETE | `/api/sources/{id}` | Delete a connector |
| POST | `/api/sync/{sourceId}` | Queue one sync |
| POST | `/api/sync/all` | Queue all enabled sources |
| GET | `/api/sync/history` | Latest 50 sync executions |
| GET | `/api/records?page=0&size=50` | Browse stored records |
| GET | `/api/records/count/{sourceId}` | Count records for source |

## Example cURL
```bash
curl -X POST http://localhost:8080/api/sources   -H "Content-Type: application/json"   -d '{
    "name":"Demo Posts",
    "baseUrl":"https://jsonplaceholder.typicode.com",
    "endpoint":"posts",
    "dataPath":"",
    "idPath":"/id",
    "authType":"NONE",
    "paginationType":"NONE",
    "pageSize":100,
    "maxPages":1,
    "enabled":true
  }'
```
Then:
```bash
curl -X POST http://localhost:8080/api/sync/1
curl http://localhost:8080/api/sync/history
curl "http://localhost:8080/api/records?page=0&size=20"
```

## Pagination
The initial implementation supports page-number pagination using query parameters:
`?page=1&limit=100`, then `page=2`, etc. Many APIs use different conventions; adapt the connector for each source.

## Security warning
Do not expose this application publicly as-is. It intentionally has no user authentication. Do not use real production API secrets. Keep credentials in local environment variables or a secret manager and add encryption before storing credentials in a database.

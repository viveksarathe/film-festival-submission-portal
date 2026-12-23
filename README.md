# Film Festival Submission Portal

Spring Boot Lab 03 API for filmmaker profiles and draft film entries. A filmmaker can own multiple entries. Each entry must reference an existing filmmaker.

## Run locally

Prerequisites are Java 21 and internet access for the first Maven build. The included Maven Wrapper downloads Maven. On Windows, use `mvnw.cmd` in place of `./mvnw`.

```bash
./mvnw clean verify
./mvnw spring-boot:run
```

The API runs at `http://localhost:8080`. It uses a file-backed H2 relational database at `./data/film-festival.mv.db`, relative to the working directory. Hibernate initializes the schema, and the data survives restarts. No database server is needed. Set `FESTIVAL_DB_URL`, `FESTIVAL_DB_USER`, and `FESTIVAL_DB_PASSWORD` to override the H2 connection. The integration tests use a separate in-memory database.

To run the packaged app, use `java -jar target/film-festival-submission-portal-0.0.1-SNAPSHOT.jar` after the build.

## Endpoints

| HTTP | Path | Controller and service method | Success |
| --- | --- | --- | --- |
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=documentary` | `searchByTag` | 200 |
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=short-film` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

Invalid input returns 400, an unknown record or owner returns 404, and a duplicate contact email returns 409. Searches with zero matches and lookups for existing owners with zero entries return a page with empty `content`.

## DTO and persistence decisions

- Profiles use `name`, `email`, `bio`, and `tags`. Entries use `title`, `synopsis`, `tags`, and `ownerId`. Responses add the generated `id` and expose the relationship through `ownerId`.
- Create and replace use separate DTOs. Both require the full editable state. PUT preserves the generated ID. A film can be reassigned to another existing filmmaker.
- PATCH changes only supplied fields. An omitted field preserves its current value; explicit JSON `null` is rejected with 400. An empty object is a no-op. An empty `tags` array clears the tags. Blank strings and null elements inside a tags array are invalid.
- Tags are trimmed, stored in lowercase, de-duplicated, and searched by complete case-insensitive match. Empty tag lists are allowed.
- Contact emails are stored in lowercase and protected by a database uniqueness constraint. The film-to-filmmaker relationship uses a required JPA many-to-one association and a database foreign key.

## Example requests

Create the filmmaker and copy the returned `id`. Set `OWNER_ID` to that value before creating the entry.

```bash
BASE_URL=http://localhost:8080

curl -i -X POST "$BASE_URL/api/profiles" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker","tags":["documentary"]}'

OWNER_ID=1
curl -i -X POST "$BASE_URL/api/listings" \
  -H 'Content-Type: application/json' \
  -d "{\"title\":\"Night Market\",\"synopsis\":\"Short documentary about an evening market\",\"tags\":[\"short-film\"],\"ownerId\":$OWNER_ID}"

curl -i "$BASE_URL/api/profiles/search?tag=DoCuMeNtArY"
curl -i "$BASE_URL/api/listings/search?tag=ShOrT-FiLm"
curl -i "$BASE_URL/api/listings/by-owner/$OWNER_ID"
```

## Verification checklist

Use the IDs returned from the create requests and start with a fresh database for the sample email.

| Request or action | Expected result |
| --- | --- |
| Run both sample POST requests | Both return 201 and generated IDs. The entry contains the filmmaker's `ownerId`. |
| GET each collection and each created record by ID | 200 with page metadata for collections and response DTO fields for individual records. |
| PUT each record with all editable fields | 200 with the original ID and updated fields. Omitting a required field returns 400. |
| PATCH the profile with `{"bio":"Updated bio"}` and the film with `{"title":"Updated title"}` | 200 and only the supplied field changes on each record. |
| PATCH with `{"tags":null}`, then `{"tags":[]}` | The first returns 400. The second clears tags. |
| Run the mixed-case search examples before changing the sample tags | Each returns the matching record once. A partial tag such as `short` yields empty `content`. |
| Create a filmmaker using `MIRA@example.test` after creating Mira | 409. |
| Create a film using a blank title, or search with a blank tag | 400. |
| Retrieve a missing profile or film, or use a missing owner ID | 404. An existing owner with zero entries returns empty `content`. |
| Stop and restart the app from the same directory, then retrieve the created record IDs | The filmmaker, film, tags, and ownership persist. |

## Lab 03: validation and errors

- Names/titles: 2–100 characters; bio/synopsis: 5–1000 characters after trimming.
- Email: nonblank, valid, at most 254 characters. Tags: required array for create/replace, 0–10 strings, each 1–40 characters after trimming. IDs must be positive.
- All five GET collection routes take `page` (default 0) and `size` (default 10, 1–100). Search requires a nonblank `tag` (1–40 characters after trimming).
- The database filters results and sorts them by ID before pagination. Searches use distinct counts. Out-of-range pages return 200 with empty content and the actual totals; when no records match, first and last are both true.

Example: `GET /api/profiles/search?tag=documentary&page=0&size=1`

```json
{
  "content": [{"id":1,"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker","tags":["documentary"]}],
  "page":0,"size":1,"totalElements":1,"totalPages":1,"first":true,"last":true
}
```

All handled errors have a consistent shape. Example for a missing tag:

```json
{"status":400,"message":"Malformed request","path":"/api/profiles/search","errors":{"tag":"Required parameter is missing"}}
```

## Verification

Run `./mvnw clean verify`. The MockMvc integration suite is the equivalent of a Postman collection: it covers both modules, all five paginated routes, distinct tag search, empty and out-of-range pages, invalid inputs, missing records/owners, duplicate emails, no-op and invalid PATCH, malformed requests and preserved framework errors. A direct handler test simulates an unexpected exception and checks the safe 500 body.

## Architecture / walkthrough

1. The controller receives HTTP parameters and deserializes request JSON into a DTO. Jakarta validation rejects invalid bodies and query/path parameters before service calls.
2. Separate create/replace records normalize text before validation. PATCH DTO setters are invoked only for JSON properties that exist, and Jackson rejects explicit nulls.
3. A transactional service checks the business rules (owner existence and email uniqueness), uses repositories to access the database, and maps entities to response records.
4. The repositories use Spring Data JPA and H2. The custom JPQL search queries count distinct matching records and receive a Pageable sorted by ID.
5. The unique email database constraint prevents concurrent requests from creating duplicates; a flush-time conflict is translated to a domain exception.
6. The centralized RestControllerAdvice converts domain, validation and malformed-request exceptions to the documented JSON format. Unexpected exceptions are logged, not exposed to clients.

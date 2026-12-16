# Film Festival Submission Portal

Spring Boot Lab 02 API for filmmaker profiles and draft film entries. A filmmaker can own multiple entries. Each entry must reference an existing filmmaker.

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

Invalid input returns 400, an unknown record or owner returns 404, and a duplicate contact email returns 409. Searches with zero matches and lookups for existing owners with zero entries return `[]`.

## DTO and persistence decisions

- Profiles use `name`, `email`, `bio`, and `tags`. Entries use `title`, `synopsis`, `tags`, and `ownerId`. Responses add the generated `id` and expose the relationship through `ownerId`.
- Create and replace use separate DTOs. Both require the full editable state. PUT preserves the generated ID. A film can be reassigned to another existing filmmaker.
- PATCH changes the supplied non-null fields. An omitted field or an explicit JSON `null` preserves its current value. An empty `tags` array clears the tags. Blank strings and null elements inside a tags array are invalid.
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
| GET each collection and each created record by ID | 200 with response DTO fields. |
| PUT each record with all editable fields | 200 with the original ID and updated fields. Omitting a required field returns 400. |
| PATCH the profile with `{"bio":"Updated bio"}` and the film with `{"title":"Updated title"}` | 200 and only the supplied field changes on each record. |
| PATCH with `{"tags":null}`, then `{"tags":[]}` | The first preserves tags. The second clears them. |
| Run the mixed-case search examples before changing the sample tags | Each returns the matching record once. A partial tag such as `short` yields `[]`. |
| Create a filmmaker using `MIRA@example.test` after creating Mira | 409. |
| Create a film using a blank title, or search with a blank tag | 400. |
| Retrieve a missing profile or film, or use a missing owner ID | 404. An existing owner with zero entries returns `[]`. |
| Stop and restart the app from the same directory, then retrieve the created record IDs | The filmmaker, film, tags, and ownership persist. |

## Verification results

- `./mvnw clean verify` exercises the HTTP endpoints, DTO validation, and JPA persistence in five integration tests.
- A packaged-app restart check creates a profile and film in a file-backed database and confirms that both records and the owner lookup still work after a full process restart.

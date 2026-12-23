package edu.sst.filmfestivalsubmissionportal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:festival-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class FestivalApiIntegrationTest {

    private static final String PROFILES = "/api/profiles";
    private static final String LISTINGS = "/api/listings";
    private static final String PROFILE = """
            {"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker",
             "tags":["documentary","Documentary"]}
            """;

    @Autowired
    private MockMvc api;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private FilmEntryRepository entries;

    @Autowired
    private FilmmakerProfileRepository profiles;

    @BeforeEach
    void clearDatabase() {
        entries.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void profilesCanBeCreatedListedRetrievedPatchedReplacedAndSearched() throws Exception {
        api.perform(get(PROFILES)).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        long id = createProfile(PROFILE);
        api.perform(get(PROFILES)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id));
        api.perform(get(PROFILES + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mira Sen"))
                .andExpect(jsonPath("$.tags", hasSize(1)));
        api.perform(get(PROFILES + "/search").param("tag", "DoCuMeNtArY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        api.perform(get(PROFILES + "/search").param("tag", "doc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));

        api.perform(patch(PROFILES + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bio":"Independent director"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bio").value("Independent director"))
                .andExpect(jsonPath("$.email").value("mira@example.test"))
                .andExpect(jsonPath("$.name").value("Mira Sen"))
                .andExpect(jsonPath("$.tags[0]").value("documentary"));
        api.perform(put(PROFILES + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mira Sen","email":"MIRA@example.test","bio":"Director","tags":["drama"]}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("mira@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("drama"));
        api.perform(get(PROFILES + "/search").param("tag", "documentary"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void filmsCanBeCreatedListedRetrievedPatchedReplacedAndSearched() throws Exception {
        long owner = createProfile(PROFILE);
        long newOwner = createProfile(PROFILE.replace("mira@example.test", "other@example.test"));
        api.perform(get(LISTINGS + "/by-owner/{id}", newOwner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        long id = createFilm(owner);
        api.perform(get(LISTINGS)).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        api.perform(get(LISTINGS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Night Market"))
                .andExpect(jsonPath("$.ownerId").value(owner))
                .andExpect(jsonPath("$.owner").doesNotExist());
        api.perform(get(LISTINGS + "/search").param("tag", "ShOrT-FiLm"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        api.perform(get(LISTINGS + "/search").param("tag", "short"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        api.perform(get(LISTINGS + "/by-owner/{id}", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id));

        api.perform(patch(LISTINGS + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"After Dark"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("After Dark"))
                .andExpect(jsonPath("$.synopsis").value("An evening market"))
                .andExpect(jsonPath("$.ownerId").value(owner))
                .andExpect(jsonPath("$.tags[0]").value("short-film"));
        api.perform(put(LISTINGS + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(filmRequest(newOwner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ownerId").value(newOwner));
        api.perform(patch(LISTINGS + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tags":[]}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags", hasSize(0)));
        api.perform(get(LISTINGS + "/by-owner/{id}", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        api.perform(get(LISTINGS + "/by-owner/{id}", newOwner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id));
    }

    @Test
    void rejectsDuplicateEmailsOnCreateReplaceAndPatch() throws Exception {
        createProfile(PROFILE);
        long other = createProfile(PROFILE.replace("mira@example.test", "other@example.test"));

        api.perform(post(PROFILES).contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE.replace("mira@example.test", "MIRA@example.test")))
                .andExpect(status().isConflict());
        api.perform(put(PROFILES + "/{id}", other).contentType(MediaType.APPLICATION_JSON).content(PROFILE))
                .andExpect(status().isConflict());
        api.perform(patch(PROFILES + "/{id}", other).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"MIRA@example.test"}
                                """))
                .andExpect(status().isConflict());
        api.perform(get(PROFILES + "/{id}", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("other@example.test"));
    }

    @Test
    void rejectsInvalidBodiesIdsAndSearchTags() throws Exception {
        long owner = createProfile(PROFILE);
        long film = createFilm(owner);

        api.perform(post(PROFILES).contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE.replace("mira@example.test", "invalid")))
                .andExpect(status().isBadRequest());
        api.perform(put(PROFILES + "/{id}", owner).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Incomplete replacement"}
                                """))
                .andExpect(status().isBadRequest());
        api.perform(post(LISTINGS).contentType(MediaType.APPLICATION_JSON).content(filmRequest(0)))
                .andExpect(status().isBadRequest());
        api.perform(patch(LISTINGS + "/{id}", film).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"   "}
                                """))
                .andExpect(status().isBadRequest());
        api.perform(patch(PROFILES + "/{id}", owner).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tags":[null]}
                                """))
                .andExpect(status().isBadRequest());
        api.perform(get(PROFILES + "/search").param("tag", " ")).andExpect(status().isBadRequest());
        api.perform(get(LISTINGS + "/0")).andExpect(status().isBadRequest());
    }

    @Test
    void returnsNotFoundForMissingRecordsAndOwners() throws Exception {
        long owner = createProfile(PROFILE);
        long film = createFilm(owner);
        long unknown = 999_999;

        api.perform(get(PROFILES + "/{id}", unknown)).andExpect(status().isNotFound());
        api.perform(get(LISTINGS + "/{id}", unknown)).andExpect(status().isNotFound());
        api.perform(get(LISTINGS + "/by-owner/{id}", unknown)).andExpect(status().isNotFound());
        api.perform(post(LISTINGS).contentType(MediaType.APPLICATION_JSON).content(filmRequest(unknown)))
                .andExpect(status().isNotFound());
        api.perform(put(LISTINGS + "/{id}", film).contentType(MediaType.APPLICATION_JSON)
                        .content(filmRequest(unknown)))
                .andExpect(status().isNotFound());
        api.perform(patch(LISTINGS + "/{id}", film).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":999999}
                                """))
                .andExpect(status().isNotFound());
        api.perform(get(LISTINGS + "/{id}", film)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(owner));
    }

    @Test
    void allCollectionRoutesPaginateAndPreserveTotals() throws Exception {
        long a = createProfile(PROFILE);
        long b = createProfile(PROFILE.replace("mira@example.test", "other@example.test"));
        long first = createFilm(a);
        long second = createFilm(a);
        createFilm(b);
        for (String url : new String[]{PROFILES, PROFILES + "/search?tag=documentary"}) {
            api.perform(get(url).param("page", "1").param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(b))
                    .andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.size").value(1))
                    .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(false)).andExpect(jsonPath("$.last").value(true));
        }
        for (String url : new String[]{LISTINGS, LISTINGS + "/search?tag=short-film",
                LISTINGS + "/by-owner/" + a}) {
            long total = url.contains("by-owner") ? 2 : 3;
            api.perform(get(url).param("page", "0").param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(first))
                    .andExpect(jsonPath("$.totalElements").value(total))
                    .andExpect(jsonPath("$.first").value(true)).andExpect(jsonPath("$.last").value(false));
            api.perform(get(url).param("page", "1").param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(second));
            api.perform(get(url).param("page", "9").param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)))
                    .andExpect(jsonPath("$.totalElements").value(total))
                    .andExpect(jsonPath("$.totalPages").value(total)).andExpect(jsonPath("$.last").value(true));
        }
        api.perform(get(PROFILES + "/search").param("tag", "missing").param("page", "7"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalPages").value(0)).andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.first").value(true)).andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.page").value(7)).andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void invalidRequestsReturnStructuredErrorsWithoutMutatingRecords() throws Exception {
        long owner = createProfile(PROFILE);
        long film = createFilm(owner);
        for (String field : new String[]{"name", "email", "bio", "tags"}) {
            api.perform(patch(PROFILES + "/" + owner).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"" + field + "\":null}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.path").value(PROFILES + "/" + owner))
                    .andExpect(jsonPath("$.errors." + field).exists());
        }
        for (String field : new String[]{"title", "synopsis", "tags", "ownerId"}) {
            api.perform(patch(LISTINGS + "/" + film).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"" + field + "\":null}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors." + field).exists());
        }
        api.perform(patch(PROFILES + "/" + owner).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Mira Sen"));
        api.perform(patch(LISTINGS + "/" + film).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Night Market"));
        api.perform(patch(PROFILES + "/" + owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" X \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        api.perform(put(LISTINGS + "/" + film).contentType(MediaType.APPLICATION_JSON)
                        .content(filmRequest(owner).replace("An evening market", "x")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.synopsis").exists());
        api.perform(get(PROFILES).param("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());
        api.perform(get(LISTINGS).param("size", "101")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());
        api.perform(get(PROFILES + "/search")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
        api.perform(get(PROFILES + "/search").param("tag", "   documentary   "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        api.perform(get(LISTINGS + "/not-an-id")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        api.perform(post(PROFILES).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isMap());
        api.perform(post(LISTINGS).contentType(MediaType.APPLICATION_JSON)
                        .content(filmRequest(owner).replace("\"Night Market\"", "123")))
                .andExpect(status().isBadRequest());
        api.perform(get(PROFILES + "/" + owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mira Sen"));
        api.perform(get(LISTINGS + "/" + film)).andExpect(status().isOk())
                .andExpect(jsonPath("$.synopsis").value("An evening market"));
        api.perform(post(PROFILES).contentType(MediaType.TEXT_PLAIN).content("bad"))
                .andExpect(status().isUnsupportedMediaType());
        api.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(PROFILES))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void catchAllDoesNotExposeCause() {
        var request = new org.springframework.mock.web.MockHttpServletRequest("GET", "/test");
        var handler = new edu.sst.filmfestivalsubmissionportal.exception.GlobalExceptionHandler();
        var response = handler.catchAll(new IllegalStateException("secret database error"), request);
        org.junit.jupiter.api.Assertions.assertEquals(500, response.getStatusCode().value());
        org.junit.jupiter.api.Assertions.assertEquals("Internal server error", response.getBody().message());
        org.junit.jupiter.api.Assertions.assertEquals("/test", response.getBody().path());
        org.junit.jupiter.api.Assertions.assertTrue(response.getBody().errors().isEmpty());
    }

    private long createProfile(String body) throws Exception {
        String response = api.perform(post(PROFILES).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return idFrom(response);
    }

    private long createFilm(long owner) throws Exception {
        String response = api.perform(post(LISTINGS).contentType(MediaType.APPLICATION_JSON)
                        .content(filmRequest(owner)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return idFrom(response);
    }

    private long idFrom(String response) throws Exception {
        JsonNode body = json.readTree(response);
        return body.required("id").asLong();
    }

    private String filmRequest(long owner) {
        return """
                {"title":"Night Market","synopsis":"An evening market","tags":["short-film"],"ownerId":%d}
                """.formatted(owner);
    }
}

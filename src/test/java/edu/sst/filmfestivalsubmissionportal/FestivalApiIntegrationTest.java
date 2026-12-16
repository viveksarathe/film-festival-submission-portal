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
        api.perform(get(PROFILES)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        long id = createProfile(PROFILE);
        api.perform(get(PROFILES)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        api.perform(get(PROFILES + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mira Sen"))
                .andExpect(jsonPath("$.tags", hasSize(1)));
        api.perform(get(PROFILES + "/search").param("tag", "DoCuMeNtArY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        api.perform(get(PROFILES + "/search").param("tag", "doc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

        api.perform(patch(PROFILES + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bio":"Independent director","email":null}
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
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void filmsCanBeCreatedListedRetrievedPatchedReplacedAndSearched() throws Exception {
        long owner = createProfile(PROFILE);
        long newOwner = createProfile(PROFILE.replace("mira@example.test", "other@example.test"));
        api.perform(get(LISTINGS + "/by-owner/{id}", newOwner))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        long id = createFilm(owner);
        api.perform(get(LISTINGS)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        api.perform(get(LISTINGS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Night Market"))
                .andExpect(jsonPath("$.ownerId").value(owner))
                .andExpect(jsonPath("$.owner").doesNotExist());
        api.perform(get(LISTINGS + "/search").param("tag", "ShOrT-FiLm"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        api.perform(get(LISTINGS + "/search").param("tag", "short"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        api.perform(get(LISTINGS + "/by-owner/{id}", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));

        api.perform(patch(LISTINGS + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"After Dark","ownerId":null}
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
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        api.perform(get(LISTINGS + "/by-owner/{id}", newOwner))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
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

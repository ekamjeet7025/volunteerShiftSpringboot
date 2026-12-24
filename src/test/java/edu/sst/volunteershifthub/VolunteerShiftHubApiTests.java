package edu.sst.volunteershifthub;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Exercises the API end to end. Each test's data is rolled back afterwards. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VolunteerShiftHubApiTests {

    private static final String RIVER = profileJson("River Cleanup Collective", "river-team@example.test",
            "\"environment\"");

    @Autowired
    private MockMvc mvc;

    @Test
    void labWalkthrough() throws Exception {
        int ownerId = create("/api/profiles", RIVER);
        int shiftId = create("/api/listings", shiftJson(ownerId));

        mvc.perform(get("/api/profiles/search").param("tag", "ENVironment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ownerId));
        mvc.perform(get("/api/listings/search").param("tag", "Cleanup"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(shiftId));
        mvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Riverside sorting shift"))
                .andExpect(jsonPath("$[0].ownerId").value(ownerId))
                .andExpect(jsonPath("$[0].owner").doesNotExist());
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void searchMatchesOnlyCompleteTagsAndReturnsEmptyArray() throws Exception {
        create("/api/profiles", RIVER);

        mvc.perform(get("/api/profiles/search").param("tag", "environ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/profiles/search").param("tag", " ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
    }

    @Test
    void tagsDifferingOnlyByCaseAreStoredOnce() throws Exception {
        int id = create("/api/profiles", profileJson("Org", "org@example.test", "\"Parks\", \" parks \", \"Art\""));

        mvc.perform(get("/api/profiles/" + id)).andExpect(jsonPath("$.causes", contains("Art", "Parks")));
        mvc.perform(get("/api/profiles/search").param("tag", "parks")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void replaceProfileKeepsIdAndOwnEmail() throws Exception {
        int id = create("/api/profiles", RIVER);

        send(put("/api/profiles/" + id), profileJson("Renamed", "RIVER-team@example.test", "\"water\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.organizationName").value("Renamed"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.causes", contains("water")));
        send(put("/api/profiles/" + id), "{\"organizationName\":\"Only a name\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchProfileChangesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        int id = create("/api/profiles", RIVER);

        send(patch("/api/profiles/" + id), "{\"organizationName\":\"New name\",\"mission\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.organizationName").value("New name"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.mission").value("Organizes riverside cleanups"))
                .andExpect(jsonPath("$.causes", contains("environment")));
        send(patch("/api/profiles/" + id), "{\"mission\":\"  \"}").andExpect(status().isBadRequest());
        send(patch("/api/profiles/" + id), "{\"causes\":[]}").andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEmailConflictsOnEveryWrite() throws Exception {
        create("/api/profiles", RIVER);
        int otherId = create("/api/profiles", profileJson("Other", "other@example.test", "\"food\""));
        String duplicate = profileJson("Copy", "River-Team@Example.test", "\"food\"");

        send(post("/api/profiles"), duplicate).andExpect(status().isConflict());
        send(put("/api/profiles/" + otherId), duplicate).andExpect(status().isConflict());
        send(patch("/api/profiles/" + otherId), "{\"email\":\"RIVER-TEAM@example.test\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void replaceAndPatchListing() throws Exception {
        int ownerId = create("/api/profiles", RIVER);
        int otherId = create("/api/profiles", profileJson("Other", "other@example.test", "\"food\""));
        int id = create("/api/listings", shiftJson(ownerId));

        send(patch("/api/listings/" + id), "{\"title\":\"Evening shift\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Evening shift"))
                .andExpect(jsonPath("$.description").value("Saturday 09:00 at the east entrance"))
                .andExpect(jsonPath("$.tags", contains("cleanup")))
                .andExpect(jsonPath("$.ownerId").value(ownerId));
        send(put("/api/listings/" + id), shiftJson(otherId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Riverside sorting shift"))
                .andExpect(jsonPath("$.ownerId").value(otherId));
        send(put("/api/listings/" + id), shiftJson(999999)).andExpect(status().isNotFound());
        send(patch("/api/listings/" + id), "{\"ownerId\":999999}").andExpect(status().isNotFound());
        send(put("/api/listings/" + id), "{\"title\":\"Only a title\"}").andExpect(status().isBadRequest());
    }

    @Test
    void ownerLookupDistinguishesEmptyFromUnknown() throws Exception {
        int ownerId = create("/api/profiles", RIVER);

        mvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
        send(post("/api/listings"), shiftJson(999999)).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputAndMissingRecords() throws Exception {
        send(post("/api/profiles"), "{}").andExpect(status().isBadRequest());
        send(post("/api/profiles"), "{not json").andExpect(status().isBadRequest());
        send(post("/api/profiles"), profileJson("Org", "not-an-email", "\"a\"")).andExpect(status().isBadRequest());
        send(post("/api/listings"), "{\"title\":\"No owner\"}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        send(patch("/api/profiles/999999"), "{}").andExpect(status().isNotFound());
        send(put("/api/listings/999999"), shiftJson(1)).andExpect(status().isNotFound());
    }

    private int create(String path, String json) throws Exception {
        String body = send(post(path), json)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.id");
        return id;
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String profileJson(String name, String email, String causes) {
        return """
                {"organizationName":"%s","email":"%s","mission":"Organizes riverside cleanups","causes":[%s]}
                """.formatted(name, email, causes);
    }

    private static String shiftJson(int ownerId) {
        return """
                {"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance",
                 "tags":["cleanup"],"ownerId":%d}
                """.formatted(ownerId);
    }
}

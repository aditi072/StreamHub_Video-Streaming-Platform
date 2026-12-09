package com.streamhub.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamhub.user.enums.Role;
import com.streamhub.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Admin APIs (list, role, status) and profile APIs (GET/PUT /users/me). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAndProfileFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper json = new ObjectMapper();

    private long register(String name) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"email\":\"%s@example.com\",\"password\":\"password123\"}".formatted(name, name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private JsonNode login(String name) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s@example.com\",\"password\":\"password123\"}".formatted(name)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private String bearer(JsonNode tokens) {
        return "Bearer " + tokens.get("accessToken").asText();
    }

    private String makeAdmin(String name) throws Exception {
        register(name);
        var user = userRepository.findByEmail(name + "@example.com").orElseThrow();
        user.setRole(Role.ADMIN);
        userRepository.save(user);
        return bearer(login(name));
    }

    @Test
    void normalUserCannotUseAdminApis() throws Exception {
        register("normie");
        String token = bearer(login("normie"));

        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminListsSearchesAndPagesUsers() throws Exception {
        String admin = makeAdmin("boss1");
        register("pager1");
        register("pager2");
        register("pager3");

        mockMvc.perform(get("/api/v1/admin/users").param("search", "pager").param("size", "2").param("sort", "username,asc")
                        .header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].username").value("pager1"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].password").doesNotExist());

        mockMvc.perform(get("/api/v1/admin/users").param("sort", "password,asc").header("Authorization", admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminChangesRoleAndItAppliesImmediately() throws Exception {
        String admin = makeAdmin("boss2");
        long id = register("promoted");
        String userToken = bearer(login("promoted"));

        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        // Same old token, but the role is read from the DB, so admin access works now
        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", userToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"KING\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void disabledUserIsLockedOutEverywhere() throws Exception {
        String admin = makeAdmin("boss3");
        long id = register("victim");
        JsonNode tokens = login("victim");

        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // existing access token stops working
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", bearer(tokens)))
                .andExpect(status().isUnauthorized());
        // refresh token was revoked
        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + tokens.get("refreshToken").asText() + "\"}"))
                .andExpect(status().isUnauthorized());
        // and a new login is refused with 403
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"victim@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isForbidden());

        // re-enable: login works again
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
                .andExpect(status().isOk());
        login("victim");
    }

    @Test
    void adminCannotDemoteOrDisableThemselves() throws Exception {
        String admin = makeAdmin("boss4");
        long selfId = userRepository.findByEmail("boss4@example.com").orElseThrow().getId();

        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", selfId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", selfId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void userUpdatesOwnProfile() throws Exception {
        register("profiler");
        register("taken");
        String token = bearer(login("profiler"));

        mockMvc.perform(put("/api/v1/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"profiler2\",\"fullName\":\"Pro Filer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("profiler2"))
                .andExpect(jsonPath("$.fullName").value("Pro Filer"));

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", token))
                .andExpect(jsonPath("$.username").value("profiler2"))
                .andExpect(jsonPath("$.email").value("profiler@example.com"));

        // username clash and validation
        mockMvc.perform(put("/api/v1/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"taken\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }
}

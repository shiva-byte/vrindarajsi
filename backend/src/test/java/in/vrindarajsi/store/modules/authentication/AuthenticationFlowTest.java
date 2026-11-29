package in.vrindarajsi.store.modules.authentication;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationFlowTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

        @Autowired
        private AppUserRepository users;

    @Test
    void registrationRefreshRotationLogoutAndProtectedProfileWork() throws Exception {
        MvcResult registration = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"shopper@example.test","displayName":"Sample Shopper","password":"sample-password-123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not(blankOrNullString())))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andReturn();

        JsonNode issued = objectMapper.readTree(registration.getResponse().getContentAsString());
        Cookie oldRefreshCookie = registration.getResponse().getCookie("vrindarajsi_refresh");
        assertNotNull(oldRefreshCookie);
        String accessToken = issued.path("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("shopper@example.test"));

        MvcResult refreshed = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(oldRefreshCookie))
                .andExpect(status().isOk())
                .andReturn();
        Cookie replacementCookie = refreshed.getResponse().getCookie("vrindarajsi_refresh");
        assertNotNull(replacementCookie);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(oldRefreshCookie))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(replacementCookie))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationRejectsWeakPasswords() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"weak@example.test","displayName":"Weak Password","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

        @Test
        void accessTokenWithRoleClaimStaleAgainstDatabaseIsRejected() throws Exception {
                MvcResult registration = mockMvc.perform(post("/api/v1/auth/register")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content("""
                                                                {"email":"role-change@example.test","displayName":"Role Change","password":"sample-password-123"}
                                                                """))
                                .andExpect(status().isOk()).andReturn();
                String accessToken = objectMapper.readTree(registration.getResponse().getContentAsString()).path("accessToken").asText();
                AppUser user = users.findByEmailIgnoreCase("role-change@example.test").orElseThrow();
                user.updateRole(UserRole.CATALOG_MANAGER);
                users.save(user);

                mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                                .andExpect(status().isUnauthorized());
        }
}
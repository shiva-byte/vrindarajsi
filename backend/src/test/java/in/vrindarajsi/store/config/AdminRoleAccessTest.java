package in.vrindarajsi.store.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminRoleAccessTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void catalogManagerCannotReadOrdersOrManageStaff() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders").with(user("catalog@example.test").roles("CATALOG_MANAGER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/users").with(user("catalog@example.test").roles("CATALOG_MANAGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void orderManagerCannotManageCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/admin/products").with(user("orders@example.test").roles("ORDER_MANAGER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/categories").with(user("orders@example.test").roles("ORDER_MANAGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void catalogManagerCanReadCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/admin/products").with(user("catalog@example.test").roles("CATALOG_MANAGER")))
                .andExpect(status().isOk());
    }
}

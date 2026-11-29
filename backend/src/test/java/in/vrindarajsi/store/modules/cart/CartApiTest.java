package in.vrindarajsi.store.modules.cart;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CartApiTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void guestCartUsesServerPricesAndEnforcesStock() throws Exception {
        MvcResult categoryResponse = mockMvc.perform(post("/api/v1/admin/categories")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Cart test category","slug":"cart-test-category","visible":true,"sortOrder":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String categoryId = objectMapper.readTree(categoryResponse.getResponse().getContentAsString()).path("id").asText();
        String productPayload = """
                {"categoryId":"%s","name":"Cart test item","slug":"cart-test-item","status":"PUBLISHED","featured":false,
                "variants":[{"sku":"CART-TEST-M","size":"M","color":"Indigo","mrpMinor":300000,"sellingPriceMinor":250000,"currency":"INR","stockQuantity":3,"lowStockThreshold":1}],
                "media":[{"mediaUrl":"https://assets.example.test/cart.jpg","mediaType":"IMAGE","altText":"Test garment","sortOrder":0,"rightsConfirmed":true}],"collectionIds":[]}
                """.formatted(categoryId);
        MvcResult productResponse = mockMvc.perform(post("/api/v1/admin/products")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productPayload))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode product = objectMapper.readTree(productResponse.getResponse().getContentAsString());
        UUID variantId = UUID.fromString(product.path("variants").get(0).path("id").asText());

        MvcResult cartResponse = mockMvc.perform(post("/api/v1/carts"))
                .andExpect(status().isCreated())
                .andReturn();
        String cartId = objectMapper.readTree(cartResponse.getResponse().getContentAsString()).path("id").asText();

        mockMvc.perform(post("/api/v1/carts/{id}/items", cartId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("variantId", variantId, "quantity", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(2))
                .andExpect(jsonPath("$.subtotalMinor").value(500000))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].unitPriceMinor").value(250000));

        MvcResult cart = mockMvc.perform(get("/api/v1/carts/{id}", cartId)).andExpect(status().isOk()).andReturn();
        String itemId = objectMapper.readTree(cart.getResponse().getContentAsString()).path("items").get(0).path("id").asText();
        mockMvc.perform(put("/api/v1/carts/{cartId}/items/{itemId}", cartId, itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":4}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/carts/{cartId}/items/{itemId}", cartId, itemId))
                .andExpect(status().isNoContent());
    }
}
package in.vrindarajsi.store.modules.catalog;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class CatalogApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void catalogWritesRequireCatalogRoleAndOnlyPublishedProductsArePublic() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories"))
                .andExpect(status().isUnauthorized());

        MvcResult categoryResponse = mockMvc.perform(post("/api/v1/admin/categories")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Kurta sets","slug":"kurta-sets","description":"Approved category text","visible":true,"sortOrder":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode category = objectMapper.readTree(categoryResponse.getResponse().getContentAsString());

        String product = """
                {
                  "categoryId":"%s",
                  "name":"Sample kurta set",
                  "slug":"sample-kurta-set",
                  "shortDescription":"Approved sample description",
                  "description":"Details supplied for this test product.",
                  "fabricComposition":"Test data supplied by request",
                  "setContents":"Kurta and trousers",
                  "fitGuide":"See measurements supplied by merchant",
                  "careInstructions":"Merchant-supplied care instructions",
                  "patternDetails":"Printed",
                  "status":"PUBLISHED",
                  "featured":true,
                  "variants":[{"sku":"TEST-KS-001-M","size":"M","color":"Indigo","fabric":"Cotton","mrpMinor":300000,"sellingPriceMinor":250000,"currency":"INR","stockQuantity":3,"lowStockThreshold":1}],
                  "media":[{"mediaUrl":"https://assets.example.test/product.jpg","mediaType":"IMAGE","altText":"Model wearing sample kurta set","sortOrder":0,"rightsConfirmed":true}],
                  "collectionIds":[]
                }
                """.formatted(category.path("id").asText());

        mockMvc.perform(post("/api/v1/admin/products")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(product))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/products").param("category", "kurta-sets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].variants[0].availableQuantity").value(3));

        mockMvc.perform(get("/api/v1/products/unknown-product")).andExpect(status().isNotFound());
    }

    @Test
    void publishingRejectsMediaWithoutRightsConfirmation() throws Exception {
        MvcResult categoryResponse = mockMvc.perform(post("/api/v1/admin/categories")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Kurtas","slug":"kurtas","visible":true,"sortOrder":1}
                                """))
                .andReturn();
        String categoryId = objectMapper.readTree(categoryResponse.getResponse().getContentAsString()).path("id").asText();
        String product = """
                {"categoryId":"%s","name":"Restricted sample","slug":"restricted-sample","status":"PUBLISHED","featured":false,
                "variants":[{"sku":"TEST-RESTRICTED-S","size":"S","mrpMinor":1000,"sellingPriceMinor":1000,"currency":"INR","stockQuantity":1,"lowStockThreshold":1}],
                "media":[{"mediaUrl":"https://assets.example.test/image.jpg","mediaType":"IMAGE","altText":"Sample garment","sortOrder":0,"rightsConfirmed":false}],"collectionIds":[]}
                """.formatted(categoryId);

        mockMvc.perform(post("/api/v1/admin/products")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(product))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Media rights must be confirmed before publishing."));
    }

    @Test
    void sizeAvailabilityEditDoesNotChangeStockOrPrices() throws Exception {
        MvcResult categoryResponse = mockMvc.perform(post("/api/v1/admin/categories")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Size test","slug":"size-test","visible":true,"sortOrder":1}
                                """))
                .andReturn();
        String categoryId = objectMapper.readTree(categoryResponse.getResponse().getContentAsString()).path("id").asText();
        String productBody = """
                {"categoryId":"%s","name":"Size test product","slug":"size-test-product","status":"PUBLISHED","featured":false,
                "variants":[
                  {"sku":"SIZE-TEST-S","size":"S","mrpMinor":3000,"sellingPriceMinor":2500,"currency":"INR","stockQuantity":4,"lowStockThreshold":1},
                  {"sku":"SIZE-TEST-M","size":"M","mrpMinor":3000,"sellingPriceMinor":2500,"currency":"INR","stockQuantity":6,"lowStockThreshold":1}],
                "media":[{"mediaUrl":"https://assets.example.test/size.jpg","mediaType":"IMAGE","altText":"Test garment","sortOrder":0,"rightsConfirmed":true}],"collectionIds":[]}
                """.formatted(categoryId);
        MvcResult createdResponse = mockMvc.perform(post("/api/v1/admin/products")
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON).content(productBody))
                .andExpect(status().isCreated()).andReturn();
        JsonNode created = objectMapper.readTree(createdResponse.getResponse().getContentAsString());

        MvcResult updatedResponse = mockMvc.perform(put("/api/v1/admin/products/{id}/variant-availability", created.path("id").asText())
                        .with(user("catalog@example.test").roles("CATALOG_MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"variants":[{"sku":"SIZE-TEST-S","size":"S","active":false},{"sku":"SIZE-TEST-M","size":"M","active":true}]}
                                """))
                .andExpect(status().isOk()).andReturn();
        JsonNode updatedVariants = objectMapper.readTree(updatedResponse.getResponse().getContentAsString()).path("variants");
        JsonNode small = java.util.stream.StreamSupport.stream(updatedVariants.spliterator(), false).filter(variant -> variant.path("sku").asText().equals("SIZE-TEST-S")).findFirst().orElseThrow();
        JsonNode medium = java.util.stream.StreamSupport.stream(updatedVariants.spliterator(), false).filter(variant -> variant.path("sku").asText().equals("SIZE-TEST-M")).findFirst().orElseThrow();
        assertFalse(small.path("active").asBoolean());
        assertEquals(4, small.path("availableQuantity").asInt());
        assertEquals(6, medium.path("availableQuantity").asInt());
        assertEquals(2500, medium.path("sellingPriceMinor").asInt());

        mockMvc.perform(get("/api/v1/products/size-test-product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants", hasSize(1)))
                .andExpect(jsonPath("$.variants[0].size").value("M"))
                .andExpect(jsonPath("$.variants[0].sellingPriceMinor").value(2500))
                .andExpect(jsonPath("$.variants[0].availableQuantity").value(6));
    }
}
package sic.saga.demo.store.controller;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;


import com.fasterxml.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest  // loads full context (controllers, services, repos)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
public class StoreControllerTest {

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void dbProps(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", postgres::getJdbcUrl);
    r.add("spring.datasource.username", postgres::getUsername);
    r.add("spring.datasource.password", postgres::getPassword);
  }

  @Autowired MockMvc mvc;
  @Autowired Flyway flyway;

  @Autowired ObjectMapper objectMapper;  // for JSON conversion Apagar
  
  @Value("${app.api-key}")
  String apiKey; 
  
  @Value("${app.api-key-header}")
  String apiKeyHeader; 

  @BeforeEach
  void resetDatabase() {
    // Clean and re-migrate to isolate tests
    flyway.clean();
    flyway.migrate();
  }

  @Test
  @Order(1)
  void health_check() throws Exception {
    // GET /store-service/healthy
    mvc.perform(get("/store-service/healthy"))
       .andExpect(status().isOk())
       .andExpect(jsonPath("$.status").value("Success"))
       .andExpect(jsonPath("$.datetime").exists());
  }
  @Test
  @Order(2) 
  void storeRequestEmpty() throws Exception {
    // GET /store-service/store
    mvc.perform(get("/store-service/store"))
        .andExpect(status().is4xxClientError());
  }
 @Test
 void storeRequestS1() throws Exception {
    // GET /store-service/store
    mvc.perform(get("/store-service/store")
       .param("code","ST-001")
       .header(apiKeyHeader,apiKey))
       .andExpect(status().isOk());
  }

 @Test 
 void productRequestP1() throws Exception {
    // GET /store-service/product
    mvc.perform(get("/store-service/product")
       .param("sku","P0010")
       .header(apiKeyHeader,apiKey))
       .andExpect(status().isOk())
       .andExpect(jsonPath("$.sku").value("P0010"));
  }  
}

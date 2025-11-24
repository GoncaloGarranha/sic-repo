/*
MIT License

Copyright (c) 2025, Nuno Datia, ISEL

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/
package sic.saga.demo.store.controller;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
  void storeRequestEmpty() throws Exception {
    // GET /store-service/store
    mvc.perform(get("/store-service/store"))
        .andExpect(status().is4xxClientError());
  }

  @Test 
  void storeRequestS1() throws Exception {
    // GET /store-service/store
    mvc.perform(get("/store-service/store?code={}").header(apiKeyHeader, apiKey)
       .param("code","ST-001"))
       .andExpect(status().isOk());
  }

  @Test
  void storeRequest_valid() throws Exception {
    mvc.perform(get("/store-service/store")
                    .header(apiKeyHeader, apiKey)
                    .param("code", "ST-001"))
            .andExpect(status().isOk());
  }

  @Test
  void storeRequest_missingParam() throws Exception {
    mvc.perform(get("/store-service/store"))
            .andExpect(status().is4xxClientError());
  }

  @Test
  void storeRequest_unauthorized() throws Exception {
    mvc.perform(get("/store-service/store")
                    .param("code", "ST-001"))
            .andExpect(status().isUnauthorized());
  }


  @Test
  void productRequest_valid() throws Exception {
    mvc.perform(get("/store-service/product")
                    .header(apiKeyHeader, apiKey)
                    .param("sku", "PRD-001"))
            .andExpect(status().isOk());
  }

  @Test
  void productRequest_missingParam() throws Exception {
    mvc.perform(get("/store-service/product"))
            .andExpect(status().is4xxClientError());
  }

  @Test
  void productRequest_unauthorized() throws Exception {
    mvc.perform(get("/store-service/product")
                    .param("sku", "PRD-001"))
            .andExpect(status().isUnauthorized());
  }

  @Test
  void inventoryRequest_valid() throws Exception {
    mvc.perform(get("/store-service/inventory/store")
                    .header(apiKeyHeader, apiKey)
                    .param("code", "ST-001"))
            .andExpect(status().isOk());
  }

  @Test
  void inventoryRequest_missingParam() throws Exception {
    mvc.perform(get("/store-service/inventory/store"))
            .andExpect(status().is4xxClientError());
  }

  @Test
  void inventoryRequest_unauthorized() throws Exception {
    mvc.perform(get("/store-service/inventory/store")
                    .param("code", "ST-001"))
            .andExpect(status().isUnauthorized());
  }

  @Test
  void priceRequest_valid() throws Exception {
    mvc.perform(get("/store-service/price")
                    .header(apiKeyHeader, apiKey)
                    .param("code", "ST-001")
                    .param("sku", "P0001"))
            .andExpect(status().isOk());
  }

  @Test
  void priceRequest_missingParams() throws Exception {
    mvc.perform(get("/store-service/price"))
            .andExpect(status().is4xxClientError());
  }

  @Test
  void priceRequest_unauthorized() throws Exception {
    mvc.perform(get("/store-service/price")
                    .param("code", "ST-001")
                    .param("sku", "PRD-001"))
            .andExpect(status().isUnauthorized());
  }

  @Test
  void priceListRequest_valid() throws Exception {
    mvc.perform(post("/store-service/price/list")
                    .header(apiKeyHeader, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .param("code", "ST-001")
                    .content("[\"P0001\", \"P0002\"]"))
            .andExpect(status().isOk());
  }

  @Test
  void priceListRequest_missingBodyOrParam() throws Exception {
    mvc.perform(post("/store-service/price/list")
                    .header(apiKeyHeader, apiKey)
                    .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().is4xxClientError());
  }

  @Test
  void priceListRequest_unauthorized() throws Exception {
    mvc.perform(post("/store-service/price/list")
                    .contentType(MediaType.APPLICATION_JSON)
                    .param("code", "ST-001")
                    .content("[\"PRD-001\"]"))
            .andExpect(status().isUnauthorized());
  }

}

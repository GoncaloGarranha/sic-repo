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
package sic.saga.demo.stock.service;

import org.hibernate.annotations.CascadeType;
import sic.saga.demo.stock.entity.Inventory;
import sic.saga.demo.stock.entity.InventoryId;
import sic.saga.demo.stock.entity.Product;
import sic.saga.demo.stock.entity.Store;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import javax.persistence.EntityManager;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;

@Slf4j
@DataJpaTest
@Testcontainers
@ContextConfiguration(classes = sic.saga.demo.stock.App.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class ServiceTest {

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void dbProps(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", postgres::getJdbcUrl);
    r.add("spring.datasource.username", postgres::getUsername);
    r.add("spring.datasource.password", postgres::getPassword);
  }

  @Autowired
  private StockService __service;


  @Autowired
  private EntityManager entityManager;

  // Helper
  Store generateBaseStore() {
    return new Store("code", "name", "address", "phone", "Europe/Lisbon");
  }
  Store generateBaseStore2() {
    return new Store("code2", "name2", "address2", "phone2", "Europe/Lisbon");
  }

  Product generateBaseProduct() {
    return new Product("SKU123", "Product Name", "Product Description", true);
  }

  Inventory generateBaseInventory(Store store, Product product, BigDecimal quantity) {
    Inventory inventory = new Inventory(store, product, null, null);
    inventory.setQtyOnHand(quantity);
    inventory.setSafetyStock(BigDecimal.valueOf(150.0));
    return inventory;
  }

  @Test
  @Order(1)
  void testService() {
    assertThat(__service).isNotNull();
  }

  @Test
  void testCheckIfInventoryExistsAndQuantity() {
    // given
    Store s1 = generateBaseStore();
    Store s2 = generateBaseStore2();

    entityManager.persist(s1);
    entityManager.persist(s2);
    entityManager.flush();
    entityManager.clear();

    Store found = entityManager.find(Store.class, s1.getId());
    assertThat(found).isNotNull();
    assertThat(found.getName()).isEqualTo("name");
    assertThat(found.getAddress()).isEqualTo("address");
    assertThat(found.getPhone()).isEqualTo("phone");
    assertThat(found.getTimezone()).isEqualTo("Europe/Lisbon");

    Store found2 = entityManager.find(Store.class, s2.getId());
    assertThat(found2).isNotNull();
    assertThat(found2.getName()).isEqualTo("name2");
    assertThat(found2.getAddress()).isEqualTo("address2");
    assertThat(found2.getPhone()).isEqualTo("phone2");
    assertThat(found2.getTimezone()).isEqualTo("Europe/Lisbon");

    Product p1 = generateBaseProduct();

    entityManager.persist(p1);
    entityManager.flush();
    entityManager.clear();

    Product foundP = entityManager.find(Product.class, p1.getId());
    assertThat(foundP).isNotNull();
    assertThat(foundP.getSku()).isEqualTo("SKU123");
    assertThat(foundP.getName()).isEqualTo("Product Name");
    assertThat(foundP.getDescription()).isEqualTo("Product Description");
    assertThat(foundP.isActive()).isEqualTo(true);

    found = entityManager.merge(found);
    found2 = entityManager.merge(found2);

    Inventory i1 = generateBaseInventory(found, foundP, BigDecimal.valueOf(100.0));
    Inventory i2 = generateBaseInventory(found2, foundP, BigDecimal.valueOf(50.0));

    entityManager.persist(i1);
    entityManager.persist(i2);
    entityManager.flush();
    entityManager.clear();

    Inventory foundI1 = entityManager.find(Inventory.class, new sic.saga.demo.stock.entity.InventoryId(s1.getId(), p1.getId()));
    assertThat(foundI1).isNotNull();
    assertThat(foundI1.getStore().getId()).isEqualTo(found.getId());
    assertThat(foundI1.getQtyOnHand()).isEqualTo(BigDecimal.valueOf(100.0).setScale(3));

    Inventory foundI2 = entityManager.find(Inventory.class, new sic.saga.demo.stock.entity.InventoryId(s2.getId(), p1.getId()));
    assertThat(foundI2).isNotNull();
    assertThat(foundI2.getStore().getId()).isEqualTo(found2.getId());
    assertThat(foundI2.getQtyOnHand()).isEqualTo(BigDecimal.valueOf(50.0).setScale(3));

    // when
    java.util.List<Inventory> inventories = __service.inventoryBySKU(foundP.getSku());

    // then
    assertThat(inventories).isNotNull();
    assertThat(inventories.size()).isEqualTo(2);
  }

}

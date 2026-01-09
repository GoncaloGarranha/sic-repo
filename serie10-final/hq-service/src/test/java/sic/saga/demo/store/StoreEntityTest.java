/*package sic.saga.demo.store;

import sic.saga.demo.store.entity.Store;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@DataJpaTest
@Testcontainers
@ContextConfiguration(classes = sic.saga.demo.store.App.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class StoreEntityTest {

  private static final Logger log = LoggerFactory.getLogger(StoreEntityTest.class);

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void dbProps(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", postgres::getJdbcUrl);
    r.add("spring.datasource.username", postgres::getUsername);
    r.add("spring.datasource.password", postgres::getPassword);
  }

  @Autowired
  private EntityManager entityManager;

  // Helper
  Store generateBaseStore() {
    return new Store("code", "name", "address", "phone", "Europe/Lisbon");
  }

  @Test
  void testPersistAndFindStore() {
    // given
    Store s = generateBaseStore();

    // when
    entityManager.persist(s);
    entityManager.flush();
    entityManager.clear();

    // then
    Store found = entityManager.find(Store.class, s.getId());

    assertThat(found).isNotNull();
    assertThat(found.getUpdatedAt()).isNotNull();
    assertThat(found.getCreatedAt()).isNotNull();
    assertThat(found.getId()).isGreaterThan(0);

    assertThat(found.getName()).isEqualTo("name");
    assertThat(found.getAddress()).isEqualTo("address");
    assertThat(found.getPhone()).isEqualTo("phone");
    assertThat(found.getTimezone()).isEqualTo("Europe/Lisbon");

    assertThat(found).isEqualTo(s);
  }

  @Test
  void testDuplication() {
    // given
    Store s = generateBaseStore();
    Store s2 = generateBaseStore();



    // when
    entityManager.persist(s);
    assertThrows(
        javax.persistence.PersistenceException.class,
        () -> {
          entityManager.persist(s2);
        }); // exception
  }

  @Test
  void testUpdate() {
    // given
    Store s = generateBaseStore();
    // when
    entityManager.persist(s);
    Instant i = s.getUpdatedAt();
    s.setName("new name");

    try {
      Thread.sleep(1 * 1000);
    } catch (InterruptedException ie) {
      Thread.currentThread().interrupt();
    }
    entityManager.flush();
    entityManager.refresh(s);
  
    Instant i2 = s.getUpdatedAt();

    // then
    assertThat(i).isNotEqualTo(i2);

  }

  @Test
  void testCreatedAtDoesNotChangeOnUpdate() {
    // given
    Store s = generateBaseStore();
    entityManager.persist(s);
    entityManager.flush();

    Instant createdAtBefore = s.getCreatedAt();

    // when — update normal
    s.setName("updated");
    try { Thread.sleep(1000); } catch (InterruptedException e) {}
    entityManager.flush();
    entityManager.refresh(s);

    Instant createdAtAfter = s.getCreatedAt();

    // then
    assertThat(createdAtAfter).isEqualTo(createdAtBefore);
  }

  @Test
  void testNameCannotBeNull() {
    // given
    Store s = generateBaseStore();
    entityManager.persist(s);
    entityManager.flush();

    // when
    s.setName(null);

    // then
    assertThrows(
            PersistenceException.class,
            () -> entityManager.flush()
    );
  }

  @Test
  void testDefaultTimezoneIsSetWhenUsingEmptyConstructor() {
    // given
    Store s = new Store();
    s.setCode("T100");
    s.setName("Test Store");


    // when
    entityManager.persist(s);
    entityManager.flush();
    entityManager.clear();

    Store found = entityManager.find(Store.class, s.getId());

    // then
    assertThat(found).isNotNull();
    assertThat(found.getTimezone()).isEqualTo("Europe/Lisbon");
  }


}*/

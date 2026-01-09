/*package sic.saga.demo.store;

import sic.saga.demo.store.entity.Product;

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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@Testcontainers
@ContextConfiguration(classes = sic.saga.demo.store.App.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class ProductEntityTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDbProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private EntityManager entityManager;

    // Helper builder
    Product generateBaseProduct() {
        return new Product("SKU-1", "Product 1", "Some desc", true);
    }

    @Test
    void testPersistAndFindProduct() {
        // given
        Product p = generateBaseProduct();

        // when
        entityManager.persist(p);
        entityManager.flush();
        entityManager.clear();

        Product found = entityManager.find(Product.class, p.getId());

        // then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isGreaterThan(0);

        assertThat(found.getSku()).isEqualTo("SKU-1");
        assertThat(found.getName()).isEqualTo("Product 1");
        assertThat(found.getDescription()).isEqualTo("Some desc");
        assertThat(found.isActive()).isTrue();

        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getUpdatedAt()).isNotNull();
    }

    @Test
    void testDuplicateSku() {
        // given
        Product p1 = generateBaseProduct();
        Product p2 = generateBaseProduct();

        // when
        entityManager.persist(p1);
        entityManager.flush();

        // then
        assertThrows(
                PersistenceException.class,
                () -> {
                    entityManager.persist(p2);
                    entityManager.flush();
                }
        );
    }

    @Test
    void testUpdatedAtChangesOnUpdate() throws InterruptedException {
        // given
        Product p = generateBaseProduct();
        entityManager.persist(p);
        entityManager.flush();

        Instant before = p.getUpdatedAt();

        Thread.sleep(1000);

        // when
        p.setName("New product name");
        entityManager.flush();
        entityManager.refresh(p);

        Instant after = p.getUpdatedAt();

        // then
        assertThat(after).isAfter(before);
    }


    @Test
    void testSkuCannotBeNull() {
        // given
        Product p = generateBaseProduct();
        entityManager.persist(p);
        entityManager.flush();

        // when
        p.setSku(null);

        // then
        assertThrows(
                PersistenceException.class,
                () -> entityManager.flush()
        );
    }

    @Test
    void testDefaultActiveIsTrue() {
        // given
        Product p = new Product();
        p.setSku("SKU-200");
        p.setName("Unnamed Product");

        // when
        entityManager.persist(p);
        entityManager.flush();
        entityManager.clear();

        Product found = entityManager.find(Product.class, p.getId());

        // then
        assertThat(found.isActive()).isTrue();
    }
}
*/
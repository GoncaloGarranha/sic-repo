package sic.saga.demo.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sic.saga.demo.order.entity.Sale;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    Optional<Sale> findBySagaId(Long sagaId);

    List<Sale> findByCustomerEmail(String email);

}


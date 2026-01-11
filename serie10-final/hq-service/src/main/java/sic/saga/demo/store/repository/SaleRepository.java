package sic.saga.demo.store.repository;

import sic.saga.demo.store.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public interface SaleRepository extends JpaRepository<Sale, Long> {
    // Sales replicated from store-service; use storeId, not code
    List<Sale> findByStoreId(Long storeId);
}


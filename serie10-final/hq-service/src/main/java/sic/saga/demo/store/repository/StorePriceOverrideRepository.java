package sic.saga.demo.store.repository;

import sic.saga.demo.store.entity.StorePriceOverride;
import sic.saga.demo.store.entity.StorePriceOverrideID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StorePriceOverrideRepository extends JpaRepository<StorePriceOverride, StorePriceOverrideID> {
    List<StorePriceOverride> findByStoreId(Long storeId);
    List<StorePriceOverride> findByProductId(Long productId);
}


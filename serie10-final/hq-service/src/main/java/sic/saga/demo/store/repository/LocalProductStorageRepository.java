package sic.saga.demo.store.repository;

import sic.saga.demo.store.entity.LocalProductStorage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LocalProductStorageRepository extends JpaRepository<LocalProductStorage, Long> {
    List<LocalProductStorage> findByProductId(Long productId);
    List<LocalProductStorage> findByLocationCode(String locationCode);
}


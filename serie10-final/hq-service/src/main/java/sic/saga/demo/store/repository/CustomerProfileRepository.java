package sic.saga.demo.store.repository;

import sic.saga.demo.store.entity.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
}

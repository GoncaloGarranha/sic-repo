package sic.saga.demo.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sic.saga.demo.order.entity.CustomerProfile;

@Repository
@Transactional(readOnly = true)
public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
}

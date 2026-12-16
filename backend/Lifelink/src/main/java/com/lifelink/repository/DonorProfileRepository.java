package com.lifelink.repository;

import com.lifelink.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long>, JpaSpecificationExecutor<DonorProfile> {
    Optional<DonorProfile> findByUser(User user);
}

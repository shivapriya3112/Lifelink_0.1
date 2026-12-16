package com.lifelink.repository;

import com.lifelink.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    List<BloodRequest> findByRequesterOrderByCreatedAtDesc(User requester);
    Page<BloodRequest> findByStatus(RequestStatus status, Pageable pageable);
    long countByStatus(RequestStatus status);
}

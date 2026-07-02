package com.upeu.auth.repository;

import com.upeu.auth.entity.EmailChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmailChangeRequestRepository extends JpaRepository<EmailChangeRequest, Long> {
    boolean existsByAuthUser_IdAndStatus(Long authUserId, String status);

    List<EmailChangeRequest> findByStatusOrderByRequestedAtAsc(String status);

    Optional<EmailChangeRequest> findByIdAndStatus(Long id, String status);
}

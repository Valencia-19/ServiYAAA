package com.upeu.auth.repository;
import com.upeu.auth.entity.WorkerEmployment; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface WorkerEmploymentRepository extends JpaRepository<WorkerEmployment,Long>{ Optional<WorkerEmployment> findByAuthUserId(Long authUserId); }

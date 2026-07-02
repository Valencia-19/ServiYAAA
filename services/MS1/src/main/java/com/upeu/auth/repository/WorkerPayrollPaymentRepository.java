package com.upeu.auth.repository;
import com.upeu.auth.entity.WorkerPayrollPayment; import org.springframework.data.jpa.repository.JpaRepository; import java.time.LocalDate; import java.util.*;
public interface WorkerPayrollPaymentRepository extends JpaRepository<WorkerPayrollPayment,Long>{ boolean existsByAuthUserIdAndPeriodStartAndPeriodEnd(Long id,LocalDate start,LocalDate end); List<WorkerPayrollPayment> findAllByOrderByPaidAtDesc(); }

package com.upeu.auth.repository;
import com.upeu.auth.entity.WorkerAttendance; import org.springframework.data.jpa.repository.JpaRepository; import java.time.LocalDate; import java.util.*;
public interface WorkerAttendanceRepository extends JpaRepository<WorkerAttendance,Long>{ Optional<WorkerAttendance> findByAuthUserIdAndAttendanceDate(Long id,LocalDate date); List<WorkerAttendance> findByAuthUserIdOrderByAttendanceDateDesc(Long id); List<WorkerAttendance> findAllByOrderByAttendanceDateDesc(); }

package com.upeu.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity @Table(name="worker_attendance",uniqueConstraints=@UniqueConstraint(name="uq_worker_attendance_day",columnNames={"auth_user_id","attendance_date"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class WorkerAttendance {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="auth_user_id",nullable=false) private Long authUserId;
    @Column(name="attendance_date",nullable=false) private LocalDate attendanceDate;
    @Column(name="check_in",nullable=false) private Instant checkIn;
    @Column(name="check_out") private Instant checkOut;
    @Column(name="late_minutes",nullable=false) private Integer lateMinutes;
    @Column(name="overtime_minutes",nullable=false) private Integer overtimeMinutes;
    @Column(nullable=false,length=30) private String status;
}

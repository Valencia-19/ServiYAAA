package com.upeu.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name="worker_employment") @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class WorkerEmployment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="auth_user_id",nullable=false,unique=true) private Long authUserId;
    @Column(name="monthly_salary",nullable=false,precision=12,scale=2) private BigDecimal monthlySalary;
    @Column(name="schedule_start",nullable=false) private LocalTime scheduleStart;
    @Column(name="schedule_end",nullable=false) private LocalTime scheduleEnd;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at") private Instant updatedAt;
}

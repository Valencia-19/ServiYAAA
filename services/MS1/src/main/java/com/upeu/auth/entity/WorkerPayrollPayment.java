package com.upeu.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name="worker_payroll_payments",uniqueConstraints=@UniqueConstraint(name="uq_worker_payroll_period",columnNames={"auth_user_id","period_start","period_end"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class WorkerPayrollPayment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="auth_user_id",nullable=false) private Long authUserId;
    @Column(name="period_start",nullable=false) private LocalDate periodStart;
    @Column(name="period_end",nullable=false) private LocalDate periodEnd;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
    @Column(name="reference_code",nullable=false,length=100) private String referenceCode;
    @Column(nullable=false,length=30) private String status;
    @Column(name="paid_at",nullable=false) private Instant paidAt;
    @Column(name="paid_by_auth_user_id",nullable=false) private Long paidByAuthUserId;
}

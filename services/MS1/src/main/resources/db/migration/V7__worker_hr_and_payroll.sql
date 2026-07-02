CREATE TABLE worker_employment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    auth_user_id BIGINT NOT NULL UNIQUE,
    monthly_salary DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    schedule_start TIME NOT NULL DEFAULT '08:00:00',
    schedule_end TIME NOT NULL DEFAULT '18:00:00',
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NULL,
    CONSTRAINT fk_worker_employment_user FOREIGN KEY (auth_user_id) REFERENCES auth_users(id)
);

CREATE TABLE worker_attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    auth_user_id BIGINT NOT NULL,
    attendance_date DATE NOT NULL,
    check_in TIMESTAMP NOT NULL,
    check_out TIMESTAMP NULL,
    late_minutes INT NOT NULL DEFAULT 0,
    overtime_minutes INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    UNIQUE KEY uq_worker_attendance_day (auth_user_id, attendance_date),
    CONSTRAINT fk_worker_attendance_user FOREIGN KEY (auth_user_id) REFERENCES auth_users(id)
);

CREATE TABLE worker_payroll_payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    auth_user_id BIGINT NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    reference_code VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL,
    paid_at TIMESTAMP NOT NULL,
    paid_by_auth_user_id BIGINT NOT NULL,
    UNIQUE KEY uq_worker_payroll_period (auth_user_id, period_start, period_end),
    CONSTRAINT fk_worker_payroll_user FOREIGN KEY (auth_user_id) REFERENCES auth_users(id)
);

ALTER TABLE auth_users
  ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE AFTER enabled;

CREATE TABLE email_change_requests (
  id BIGINT NOT NULL AUTO_INCREMENT,
  auth_user_id BIGINT NOT NULL,
  current_email VARCHAR(255) NOT NULL,
  requested_email VARCHAR(255) NOT NULL,
  status VARCHAR(20) NOT NULL,
  requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at TIMESTAMP NULL,
  resolved_by_auth_user_id BIGINT NULL,
  PRIMARY KEY (id),
  INDEX idx_email_change_user_status (auth_user_id, status),
  INDEX idx_email_change_status (status),
  CONSTRAINT fk_email_change_user FOREIGN KEY (auth_user_id) REFERENCES auth_users (id)
);

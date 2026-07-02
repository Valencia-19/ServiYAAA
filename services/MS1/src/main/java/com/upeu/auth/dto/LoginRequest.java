package com.upeu.auth.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {
    @Size(max = 255)
    private String email;

    @Size(max = 255)
    private String username;

    @Size(min = 6, max = 100)
    private String password;

    public String loginIdentifier() {
        if (email != null && !email.isBlank()) {
            return email.trim();
        }
        return username != null ? username.trim() : null;
    }
}

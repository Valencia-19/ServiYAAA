package com.upeu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailChangeRequestDto {
    @NotBlank
    @Size(min = 6, max = 100)
    private String currentPassword;

    @NotBlank
    @Email
    @Size(max = 255)
    private String newEmail;
}

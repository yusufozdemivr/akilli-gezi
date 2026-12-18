package com.akilligezi.auth;

import com.akilligezi.domain.Enums.Role;
import com.akilligezi.domain.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72, message = "en az 8 karakter olmalı") String password,
            @NotBlank @Size(max = 120) String fullName,
            @Pattern(regexp = "tr|en", message = "tr veya en olmalı") String preferredLang,
            @Pattern(regexp = "[A-Z]{2}", message = "ISO ülke kodu olmalı, örn. DE") String countryCode) {
    }

    public record RegisterAgencyRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 160) String agencyName,
            @NotBlank @Size(max = 40) String tursabLicenseNo) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record UpdateMeRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Pattern(regexp = "tr|en") String preferredLang,
            @Pattern(regexp = "[A-Z]{2}") String countryCode) {
    }

    public record UserDto(Long id, String email, String fullName, Role role, String preferredLang, String countryCode) {
        public static UserDto of(User u) {
            return new UserDto(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getPreferredLang(), u.getCountryCode());
        }
    }

    public record AuthResponse(String token, UserDto user) {
    }
}

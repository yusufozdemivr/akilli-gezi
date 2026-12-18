package com.akilligezi.auth;

import com.akilligezi.auth.AuthDtos.*;
import com.akilligezi.common.ApiException;
import com.akilligezi.domain.Agency;
import com.akilligezi.domain.Enums.Role;
import com.akilligezi.domain.User;
import com.akilligezi.repo.AgencyRepository;
import com.akilligezi.repo.UserRepository;
import com.akilligezi.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final AgencyRepository agencies;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, AgencyRepository agencies, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.agencies = agencies;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    /** Herkese açık kayıt yalnızca turist rolü oluşturur. */
    @Transactional
    public AuthResponse registerTourist(RegisterRequest r) {
        User u = createUser(r.email(), r.password(), r.fullName(), Role.TOURIST);
        if (r.preferredLang() != null) {
            u.setPreferredLang(r.preferredLang());
        }
        u.setCountryCode(r.countryCode());
        return new AuthResponse(jwt.issue(u), UserDto.of(u));
    }

    /** Acenta başvurusu: acenta doğrulanana kadar tur yayınlayamaz. */
    @Transactional
    public AuthResponse registerAgency(RegisterAgencyRequest r) {
        if (agencies.existsByTursabLicenseNoIgnoreCase(r.tursabLicenseNo().trim())) {
            throw ApiException.conflict("LICENSE_TAKEN", "Bu TÜRSAB belge numarası zaten kayıtlı");
        }
        User u = createUser(r.email(), r.password(), r.fullName(), Role.AGENCY_ADMIN);
        agencies.save(new Agency(r.agencyName().trim(), r.tursabLicenseNo().trim(), u));
        return new AuthResponse(jwt.issue(u), UserDto.of(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "E-posta veya şifre hatalı"));
        return new AuthResponse(jwt.issue(u), UserDto.of(u));
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        return UserDto.of(users.findById(userId).orElseThrow(() -> ApiException.notFound("Kullanıcı")));
    }

    @Transactional
    public UserDto updateMe(Long userId, UpdateMeRequest r) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("Kullanıcı"));
        u.setFullName(r.fullName().trim());
        if (r.preferredLang() != null) {
            u.setPreferredLang(r.preferredLang());
        }
        u.setCountryCode(r.countryCode());
        return UserDto.of(u);
    }

    /** Diğer servisler (acenta rehber ekler, yönetici uzman ekler) de bu metodu kullanır. */
    @Transactional
    public User createUser(String email, String rawPassword, String fullName, Role role) {
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw ApiException.conflict("EMAIL_TAKEN", "Bu e-posta adresi zaten kayıtlı");
        }
        return users.save(new User(normalized, encoder.encode(rawPassword), fullName.trim(), role));
    }
}

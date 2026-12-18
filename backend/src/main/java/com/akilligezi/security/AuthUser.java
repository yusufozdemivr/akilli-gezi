package com.akilligezi.security;

import com.akilligezi.domain.Enums.Role;

/** JWT'den çözülen oturum sahibi. Controller'larda @AuthenticationPrincipal ile alınır. */
public record AuthUser(Long id, String email, Role role) {
}

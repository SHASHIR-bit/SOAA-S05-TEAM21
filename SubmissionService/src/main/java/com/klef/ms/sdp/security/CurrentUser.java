package com.klef.ms.sdp.security;

import java.util.Objects;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** The caller as read from the JWT by JwtFilter. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static boolean isStudent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> "ROLE_Student".equals(a.getAuthority()));
    }

    public static Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getDetails() instanceof Long uid ? uid : null;
    }

    /** Students may only touch their own records; instructors and internal services may touch any. */
    public static void requireOwner(Long studentId) {
        if (isStudent() && !Objects.equals(id(), studentId)) {
            throw new AccessDeniedException("You can only access your own records");
        }
    }
}

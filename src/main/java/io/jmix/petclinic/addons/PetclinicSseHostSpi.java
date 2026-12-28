// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixsse.SseHostSpi;
import com.digitilius.jmixsse.SseSubscriber;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolves the authenticated Petclinic user for {@code jmix-sse} {@code /events} streams.
 */
@Component
public class PetclinicSseHostSpi implements SseHostSpi {

    @Override
    public @Nullable SseSubscriber resolveSubscriber(HttpServletRequest request) {
        String username = null;
        Principal principal = request.getUserPrincipal();
        if (principal != null && principal.getName() != null && !principal.getName().isBlank()) {
            username = principal.getName();
        } else {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
                username = auth.getName();
            }
        }
        if (username == null || username.isBlank() || "anonymous".equalsIgnoreCase(username)) {
            return null;
        }
        return new SseSubscriber(username, null, null, null);
    }
}

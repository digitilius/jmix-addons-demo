// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.spi.NotificationActor;
import com.digitilius.jmixnotify.spi.NotificationHostSpi;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.core.usersubstitution.CurrentUserSubstitution;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Connects jmix-notify to Petclinic's current authenticated Jmix user.
 */
@Primary
@Component
public class PetclinicNotificationHostSpi implements NotificationHostSpi {

    private final CurrentAuthentication currentAuthentication;
    private final CurrentUserSubstitution currentUserSubstitution;
    private final String baseActionUrl;

    public PetclinicNotificationHostSpi(
            CurrentAuthentication currentAuthentication,
            CurrentUserSubstitution currentUserSubstitution,
            @Value("${demo.notify.base-action-url:http://localhost:8080/petclinic}") String baseActionUrl) {
        this.currentAuthentication = currentAuthentication;
        this.currentUserSubstitution = currentUserSubstitution;
        this.baseActionUrl = baseActionUrl;
    }

    @Override
    public Optional<NotificationActor> currentActor() {
        if (!currentAuthentication.isSet()) {
            return Optional.empty();
        }
        UserDetails effective = currentUserSubstitution.getEffectiveUser();
        if (effective == null || effective.getUsername() == null || effective.getUsername().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new NotificationActor(effective.getUsername(), null));
    }

    @Override
    public Optional<String> baseActionUrl(String tenantId) {
        return (baseActionUrl == null || baseActionUrl.isBlank())
                ? Optional.empty()
                : Optional.of(baseActionUrl);
    }
}

// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.NotificationRequest;
import com.digitilius.jmixnotify.channel.EmailNotificationChannel;
import com.digitilius.jmixnotify.spi.NotificationRecipient;
import com.digitilius.jmixnotify.spi.NotificationRecipientResolver;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.petclinic.entity.User;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Resolves Petclinic {@link User} entities as jmix-notify recipients, supplying their email address
 * (with a local Mailpit fallback address if the user's email field is blank).
 */
@Primary
@Component
public class PetclinicNotificationRecipientResolver implements NotificationRecipientResolver {

    private final UnconstrainedDataManager dataManager;

    public PetclinicNotificationRecipientResolver(UnconstrainedDataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public List<NotificationRecipient> resolve(NotificationRequest request) {
        List<NotificationRecipient> recipients = new ArrayList<>();
        for (String target : request.targetRecipients()) {
            if (target == null || target.isBlank()) {
                continue;
            }
            Optional<User> userOpt = findUser(target);
            String recipientId = userOpt.map(User::getUsername).orElse(target);
            Map<String, String> addresses = new LinkedHashMap<>();
            String email = userOpt.map(User::getEmail).filter(e -> !e.isBlank())
                    .orElse(recipientId + "@petclinic.local");
            addresses.put(EmailNotificationChannel.CHANNEL_ID, email);
            recipients.add(new NotificationRecipient(recipientId, request.tenantId(), request.locale(), addresses));
        }
        return recipients;
    }

    private Optional<User> findUser(String identifier) {
        Optional<User> byUsername = dataManager.load(User.class)
                .query("select u from User u where u.username = :username")
                .parameter("username", identifier)
                .optional();
        if (byUsername.isPresent()) {
            return byUsername;
        }
        try {
            UUID id = UUID.fromString(identifier);
            return dataManager.load(User.class).id(id).optional();
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }
}

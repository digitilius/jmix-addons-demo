// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.NotificationPublisher;
import com.digitilius.jmixnotify.NotificationRequest;
import com.digitilius.jmixnotify.channel.InAppNotificationChannel;
import com.digitilius.jmixnotify.inbox.InboxService;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.security.Authenticated;
import io.jmix.petclinic.entity.User;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Seeds demo email addresses and welcome in-app notifications on first startup,
 * then activates the live {@link VisitNotificationListener}.
 */
@Component("petclinic_AddonsDemoDataInitializer")
public class AddonsDemoDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(AddonsDemoDataInitializer.class);

    private final UnconstrainedDataManager dataManager;
    private final InboxService inboxService;
    private final NotificationPublisher notificationPublisher;
    private final VisitNotificationListener visitNotificationListener;

    public AddonsDemoDataInitializer(
            UnconstrainedDataManager dataManager,
            InboxService inboxService,
            NotificationPublisher notificationPublisher,
            VisitNotificationListener visitNotificationListener) {
        this.dataManager = dataManager;
        this.inboxService = inboxService;
        this.notificationPublisher = notificationPublisher;
        this.visitNotificationListener = visitNotificationListener;
    }

    @Authenticated
    @EventListener
    public void onApplicationReady(ApplicationReadyEvent event) {
        try {
            ensureDemoUserEmails();
            seedWelcomeNotifications();
        } catch (Exception ex) {
            log.warn("Could not seed Digitilius add-ons demo data: {}", ex.getMessage());
        } finally {
            visitNotificationListener.setEnabled(true);
        }
    }

    private void ensureDemoUserEmails() {
        List<User> users = dataManager.load(User.class).all().list();
        for (User user : users) {
            if (user.getEmail() == null || user.getEmail().isBlank()) {
                user.setEmail(user.getUsername() + "@petclinic.local");
                dataManager.save(user);
            }
        }
    }

    private void seedWelcomeNotifications() {
        for (String username : List.of("joy", "admin")) {
            boolean exists = dataManager.load(User.class)
                    .query("select u from User u where u.username = :u")
                    .parameter("u", username)
                    .optional()
                    .isPresent();
            if (!exists) {
                continue;
            }
            if (inboxService.listItems(null, username, false, 1).isEmpty()) {
                notificationPublisher.publish(NotificationRequest.builder(DemoNotificationConfiguration.EVENT_DEMO_BROADCAST)
                        .targetRecipient(username)
                        .channelsOverride(List.of(InAppNotificationChannel.CHANNEL_ID))
                        .idempotencyKey("demo-welcome-" + username)
                        .payload(Map.of(
                                "subject", "Welcome to Digitilius Jmix Add-ons Demo",
                                "message", "Explore jmix-notify (In-app, Email/Mailpit, Telegram, Slack, Max), "
                                        + "jmix-sse live updates, and digitilius-llm-connection under Digitilius Add-ons."))
                        .build());
            }
        }
    }
}

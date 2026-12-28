// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.JmixNotifyProperties;
import com.digitilius.jmixnotify.NotificationEventType;
import com.digitilius.jmixnotify.channel.EmailNotificationChannel;
import com.digitilius.jmixnotify.channel.InAppNotificationChannel;
import com.digitilius.jmixnotify.channel.MaxNotificationChannel;
import com.digitilius.jmixnotify.channel.SlackNotificationChannel;
import com.digitilius.jmixnotify.channel.TelegramNotificationChannel;
import com.digitilius.jmixnotify.template.NotificationTemplate;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Declares Petclinic notification event types and FreeMarker templates for all 5 built-in channels.
 */
@Configuration
public class DemoNotificationConfiguration {

    public static final String EVENT_VISIT_CREATED = "visit-created";
    public static final String EVENT_VISIT_UPDATED = "visit-updated";
    public static final String EVENT_DEMO_BROADCAST = "demo-broadcast";

    public static final List<String> ALL_CHANNELS = List.of(
            InAppNotificationChannel.CHANNEL_ID,
            EmailNotificationChannel.CHANNEL_ID,
            TelegramNotificationChannel.CHANNEL_ID,
            SlackNotificationChannel.CHANNEL_ID,
            MaxNotificationChannel.CHANNEL_ID
    );

    @Bean
    @ConditionalOnProperty(prefix = "jmix.notify.email", name = "enabled", havingValue = "true")
    public EmailNotificationChannel demoEmailNotificationChannel(
            JavaMailSender mailSender, JmixNotifyProperties properties) {
        return new EmailNotificationChannel(mailSender, properties);
    }

    @Bean
    public NotificationEventType visitCreatedEventType() {
        return new NotificationEventType(
                EVENT_VISIT_CREATED,
                ALL_CHANNELS,
                true,
                "Triggered when a new pet clinic visit is scheduled");
    }

    @Bean
    public NotificationEventType visitUpdatedEventType() {
        return new NotificationEventType(
                EVENT_VISIT_UPDATED,
                ALL_CHANNELS,
                true,
                "Triggered when an existing pet clinic visit is updated");
    }

    @Bean
    public NotificationEventType demoBroadcastEventType() {
        return new NotificationEventType(
                EVENT_DEMO_BROADCAST,
                ALL_CHANNELS,
                true,
                "Manual multi-channel test notification from the Notification Playground");
    }

    @Bean
    public NotificationTemplate visitCreatedTemplate() {
        return NotificationTemplate.of(
                EVENT_VISIT_CREATED,
                NotificationTemplate.ANY_CHANNEL,
                "New Visit: ${petName!'Pet'} (${visitType!'Checkup'})",
                "A new visit was scheduled for ${petName!'Pet'} (owner: ${ownerName!'N/A'})."
                        + "\nTime: ${visitStart!'TBD'}"
                        + "\nStatus: ${treatmentStatus!'UPCOMING'}"
                        + "\nNotes: ${description!'No description'}");
    }

    @Bean
    public NotificationTemplate visitUpdatedTemplate() {
        return NotificationTemplate.of(
                EVENT_VISIT_UPDATED,
                NotificationTemplate.ANY_CHANNEL,
                "Visit Updated: ${petName!'Pet'} [${treatmentStatus!'UPDATED'}]",
                "Visit details changed for ${petName!'Pet'} (owner: ${ownerName!'N/A'})."
                        + "\nTime: ${visitStart!'TBD'}"
                        + "\nStatus: ${treatmentStatus!'UPDATED'}"
                        + "\nNotes: ${description!'No description'}");
    }

    @Bean
    public NotificationTemplate demoBroadcastTemplate() {
        return NotificationTemplate.of(
                EVENT_DEMO_BROADCAST,
                NotificationTemplate.ANY_CHANNEL,
                "${subject!'Petclinic Notification'}",
                "${message!'Hello from Digitilius jmix-notify demo!'}");
    }
}

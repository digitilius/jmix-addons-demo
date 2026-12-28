// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import static org.assertj.core.api.Assertions.assertThat;

import com.digitilius.jmixnotify.NotificationPublisher;
import com.digitilius.jmixnotify.NotificationRequest;
import com.digitilius.jmixnotify.channel.EmailNotificationChannel;
import com.digitilius.jmixnotify.channel.InAppNotificationChannel;
import com.digitilius.jmixnotify.channel.MaxNotificationChannel;
import com.digitilius.jmixnotify.channel.NotificationChannel;
import com.digitilius.jmixnotify.channel.SlackNotificationChannel;
import com.digitilius.jmixnotify.channel.TelegramNotificationChannel;
import com.digitilius.jmixnotify.delivery.NotificationDeliveryService;
import com.digitilius.jmixnotify.entity.NotifyDelivery;
import com.digitilius.jmixnotify.inbox.InboxService;
import com.digitilius.jmixnotify.max.MaxAccountLinkingService;
import com.digitilius.jmixnotify.preference.NotificationPreferenceService;
import com.digitilius.jmixsse.SseEventPublisher;
import com.digitilius.jmixsse.SseJournal;
import io.jmix.petclinic.entity.visit.Visit;
import io.jmix.petclinic.test_support.AuthenticatedAsAdmin;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
class AddonsIntegrationTest {

    @Autowired
    private List<NotificationChannel> notificationChannels;

    @Autowired
    private NotificationPublisher notificationPublisher;

    @Autowired
    private NotificationDeliveryService deliveryService;

    @Autowired
    private InboxService inboxService;

    @Autowired
    private NotificationPreferenceService preferenceService;

    @Autowired
    private MaxAccountLinkingService maxLinkingService;

    @Autowired
    private SseInAppNotificationBridge sseBridge;

    @Autowired
    private SseEventPublisher sseEventPublisher;

    @Autowired
    private SseJournal sseJournal;

    @Autowired
    private LlmConnectionService llmConnectionService;

    @Autowired
    private VisitSummaryLlmService visitSummaryLlmService;

    @Test
    void allThreeAddonsAndFiveChannelsLoadCleanly() {
        assertThat(sseEventPublisher).isNotNull();
        assertThat(sseJournal).isNotNull();
        assertThat(llmConnectionService).isNotNull();

        var channelIds = notificationChannels.stream()
                .map(NotificationChannel::getChannelId)
                .collect(Collectors.toSet());

        assertThat(channelIds).contains(
                InAppNotificationChannel.CHANNEL_ID,
                EmailNotificationChannel.CHANNEL_ID,
                TelegramNotificationChannel.CHANNEL_ID,
                SlackNotificationChannel.CHANNEL_ID,
                MaxNotificationChannel.CHANNEL_ID
        );
    }

    @Test
    void publishInAppDispatchesSseBridgeAndRespectsIdempotency() {
        String recipient = "joy";
        String idemKey = "test-idem-" + UUID.randomUUID();
        long forwardedBefore = sseBridge.getForwardedCount();

        NotificationRequest request = NotificationRequest.builder(DemoNotificationConfiguration.EVENT_DEMO_BROADCAST)
                .targetRecipient(recipient)
                .channelsOverride(List.of(InAppNotificationChannel.CHANNEL_ID))
                .idempotencyKey(idemKey)
                .payload(Map.of(
                        "subject", "Integration Test Alert",
                        "message", "Testing jmix-notify -> jmix-sse bridge"))
                .build();

        List<NotifyDelivery> first = notificationPublisher.publish(request);
        assertThat(first).hasSize(1);

        // Deliver synchronously so the test is deterministic without waiting on the async worker
        deliveryService.processPendingDeliveries();

        assertThat(inboxService.listItems(null, recipient, false, 50))
                .anySatisfy(item -> {
                    assertThat(item.title()).isEqualTo("Integration Test Alert");
                    assertThat(item.body()).contains("jmix-sse bridge");
                });

        assertThat(sseBridge.getForwardedCount()).isGreaterThan(forwardedBefore);

        // Re-publishing with the same idempotencyKey must be deduplicated
        List<NotifyDelivery> duplicate = notificationPublisher.publish(request);
        assertThat(duplicate).isEmpty();
    }

    @Test
    void maxLocalLinkingFlowWorksEndToEnd() {
        String username = "joy";
        String simulatedMaxUserId = "max-test-" + UUID.randomUUID();

        MaxAccountLinkingService.MaxLinkOffer offer = maxLinkingService.createLinkOffer(null, username);
        assertThat(offer.token()).isNotBlank();
        assertThat(offer.deepLinkUrl()).contains("https://max.ru/").contains("start=" + offer.token());

        boolean linked = maxLinkingService.handleBotStarted(offer.token(), simulatedMaxUserId);
        assertThat(linked).isTrue();
        assertThat(preferenceService.findActiveAddress(null, username, MaxNotificationChannel.CHANNEL_ID))
                .contains(simulatedMaxUserId);

        // Replaying the same one-time token must fail
        assertThat(maxLinkingService.handleBotStarted(offer.token(), simulatedMaxUserId)).isFalse();

        // Stopping the bot deactivates the binding
        int deactivated = maxLinkingService.handleBotStopped(simulatedMaxUserId);
        assertThat(deactivated).isEqualTo(1);
        assertThat(preferenceService.findActiveAddress(null, username, MaxNotificationChannel.CHANNEL_ID))
                .isEmpty();
    }

    @Test
    void visitSummaryLlmServiceHandlesMissingConnectionGracefully() {
        Visit visit = new Visit();
        visit.setDescription("Annual vaccination checkup");

        VisitSummaryLlmService.SummaryResult result = visitSummaryLlmService.generateSummary(visit);
        assertThat(result.ok()).isFalse();
        assertThat(result.errorMessage()).contains("LLM Connections");
    }
}

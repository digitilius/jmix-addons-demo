// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.inbox.InboxItemView;
import com.digitilius.jmixnotify.spi.InAppNotificationListener;
import com.digitilius.jmixsse.SseEventPublisher;
import com.digitilius.jmixsse.SseEventRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Bridges {@code jmix-notify} in-app notifications into {@code jmix-sse} live streams
 * and notifies active Vaadin Flow UI sessions for instant badge updates.
 */
@Component
public class SseInAppNotificationBridge implements InAppNotificationListener {

    public static final String SSE_EVENT_TYPE = "notify.inbox.created";
    public static final String SSE_TOPIC_INBOX = "inbox";

    private final SseEventPublisher sseEventPublisher;
    private final InAppNotificationUiBroadcaster uiBroadcaster;
    private final AtomicLong forwardedCount = new AtomicLong();

    public SseInAppNotificationBridge(
            SseEventPublisher sseEventPublisher,
            InAppNotificationUiBroadcaster uiBroadcaster) {
        this.sseEventPublisher = sseEventPublisher;
        this.uiBroadcaster = uiBroadcaster;
    }

    @Override
    public void onInboxItemCreated(InboxItemView item) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", item.id() != null ? item.id().toString() : null);
        payload.put("eventType", item.eventType());
        payload.put("title", item.title());
        payload.put("body", item.body());
        payload.put("actionUrl", item.actionUrl());
        payload.put("createdAt", item.createdAt() != null ? item.createdAt().toString() : null);

        sseEventPublisher.publish(SseEventRequest.builder(SSE_EVENT_TYPE)
                .tenant(item.tenantId())
                .user(item.recipientId())
                .topic(SSE_TOPIC_INBOX)
                .payload(payload)
                .build());

        forwardedCount.incrementAndGet();
        uiBroadcaster.broadcast(item);
    }

    public long getForwardedCount() {
        return forwardedCount.get();
    }
}

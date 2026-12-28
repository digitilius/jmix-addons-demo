// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.inbox.InboxItemView;
import com.vaadin.flow.shared.Registration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

/**
 * Lightweight per-user listener registry allowing active Vaadin Flow UI views (with {@code @Push})
 * to refresh the unread badge and inbox grid immediately when a new in-app notification arrives.
 */
@Component
public class InAppNotificationUiBroadcaster {

    private final Map<String, List<Consumer<InboxItemView>>> listenersByUser = new ConcurrentHashMap<>();

    public Registration register(String username, Consumer<InboxItemView> listener) {
        List<Consumer<InboxItemView>> list = listenersByUser.computeIfAbsent(username, k -> new CopyOnWriteArrayList<>());
        list.add(listener);
        return () -> list.remove(listener);
    }

    public void broadcast(InboxItemView item) {
        if (item == null || item.recipientId() == null) {
            return;
        }
        List<Consumer<InboxItemView>> list = listenersByUser.get(item.recipientId());
        if (list == null) {
            return;
        }
        for (Consumer<InboxItemView> listener : list) {
            try {
                listener.accept(item);
            } catch (Exception ignored) {
                // Detached UIs are cleaned up on detach
            }
        }
    }
}

// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.addons;

import com.digitilius.jmixnotify.NotificationPublisher;
import com.digitilius.jmixnotify.NotificationRequest;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.event.EntityChangedEvent;
import io.jmix.petclinic.entity.visit.Visit;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Live business trigger: dispatches {@code visit-created} or {@code visit-updated} notifications
 * via {@code jmix-notify} whenever a Petclinic {@link Visit} is created or updated.
 * <p>
 * Disabled during startup bulk test-data seeding and enabled once the application is ready.
 */
@Component("petclinic_VisitNotificationListener")
public class VisitNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(VisitNotificationListener.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final NotificationPublisher notificationPublisher;
    private final UnconstrainedDataManager dataManager;
    private final AtomicBoolean enabled = new AtomicBoolean(false);

    public VisitNotificationListener(
            NotificationPublisher notificationPublisher,
            UnconstrainedDataManager dataManager) {
        this.notificationPublisher = notificationPublisher;
        this.dataManager = dataManager;
    }

    public void setEnabled(boolean enabled) {
        this.enabled.set(enabled);
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVisitChangedAfterCommit(EntityChangedEvent<Visit> event) {
        if (!enabled.get()) {
            return;
        }
        if (event.getType() != EntityChangedEvent.Type.CREATED
                && event.getType() != EntityChangedEvent.Type.UPDATED) {
            return;
        }
        Optional<Visit> visitOpt = dataManager.load(Visit.class)
                .id(event.getEntityId().getValue())
                .fetchPlan(fp -> fp.addFetchPlan("_base")
                        .add("pet", p -> p.addFetchPlan("_base").add("owner", "_base"))
                        .add("assignedNurse", "_base"))
                .optional();
        if (visitOpt.isEmpty()) {
            return;
        }
        Visit visit = visitOpt.get();
        String recipient = (visit.getAssignedNurse() != null && visit.getAssignedNurse().getUsername() != null)
                ? visit.getAssignedNurse().getUsername()
                : "admin";

        String eventType = event.getType() == EntityChangedEvent.Type.CREATED
                ? DemoNotificationConfiguration.EVENT_VISIT_CREATED
                : DemoNotificationConfiguration.EVENT_VISIT_UPDATED;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("petName", visit.getPet() != null && visit.getPet().getName() != null
                ? visit.getPet().getName() : "Unknown pet");
        payload.put("ownerName", visit.getPet() != null && visit.getPet().getOwner() != null
                ? visit.getPet().getOwner().getFullName() : "N/A");
        payload.put("visitType", visit.getType() != null ? visit.getType().name() : "CHECKUP");
        payload.put("treatmentStatus", visit.getTreatmentStatus() != null ? visit.getTreatmentStatus().name() : "UPCOMING");
        payload.put("visitStart", visit.getVisitStart() != null ? FORMATTER.format(visit.getVisitStart()) : "TBD");
        payload.put("description", visit.getDescription() != null && !visit.getDescription().isBlank()
                ? visit.getDescription() : "No notes");

        try {
            notificationPublisher.publish(NotificationRequest.builder(eventType)
                    .targetRecipient(recipient)
                    .payload(payload)
                    .actionUrl("/visits/" + visit.getId())
                    .build());
        } catch (Exception ex) {
            log.warn("Failed to publish {} notification for visit {}: {}", eventType, visit.getId(), ex.getMessage());
        }
    }
}

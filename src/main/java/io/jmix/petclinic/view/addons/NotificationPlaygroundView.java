// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.view.addons;

import com.digitilius.jmixnotify.NotificationPublisher;
import com.digitilius.jmixnotify.NotificationRequest;
import com.digitilius.jmixnotify.channel.EmailNotificationChannel;
import com.digitilius.jmixnotify.channel.InAppNotificationChannel;
import com.digitilius.jmixnotify.channel.MaxNotificationChannel;
import com.digitilius.jmixnotify.channel.SlackNotificationChannel;
import com.digitilius.jmixnotify.channel.TelegramNotificationChannel;
import com.digitilius.jmixnotify.entity.NotifyDelivery;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.usersubstitution.CurrentUserSubstitution;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import io.jmix.petclinic.addons.DemoNotificationConfiguration;
import io.jmix.petclinic.addons.VisitSummaryLlmService;
import io.jmix.petclinic.entity.User;
import io.jmix.petclinic.entity.visit.Visit;
import io.jmix.petclinic.view.main.MainView;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "addons/playground", layout = MainView.class)
@ViewController("petclinic_NotificationPlaygroundView")
@ViewDescriptor("notification-playground-view.xml")
public class NotificationPlaygroundView extends StandardView {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Autowired
    private NotificationPublisher notificationPublisher;

    @Autowired
    private UnconstrainedDataManager dataManager;

    @Autowired
    private CurrentUserSubstitution currentUserSubstitution;

    @Autowired
    private VisitSummaryLlmService visitSummaryLlmService;

    @Autowired
    private Notifications notifications;

    @ViewComponent
    private ComboBox<User> recipientField;

    @ViewComponent
    private ComboBox<String> eventTypeField;

    @ViewComponent
    private ComboBox<Visit> visitField;

    @ViewComponent
    private TextField subjectField;

    @ViewComponent
    private TextArea messageField;

    @ViewComponent
    private TextField idempotencyKeyField;

    @ViewComponent
    private Checkbox chInApp;

    @ViewComponent
    private Checkbox chEmail;

    @ViewComponent
    private Checkbox chTelegram;

    @ViewComponent
    private Checkbox chSlack;

    @ViewComponent
    private Checkbox chMax;

    @ViewComponent
    private Span resultLabel;

    @Subscribe
    public void onInit(final InitEvent event) {
        List<User> users = dataManager.load(User.class)
                .query("select u from User u order by u.username")
                .list();
        recipientField.setItems(users);
        recipientField.setItemLabelGenerator(u -> u.getUsername() + " (" + u.getDisplayName() + ")");

        String currentUsername = currentUserSubstitution.getEffectiveUser().getUsername();
        users.stream()
                .filter(u -> currentUsername.equals(u.getUsername()))
                .findFirst()
                .or(() -> users.stream().findFirst())
                .ifPresent(recipientField::setValue);

        eventTypeField.setItems(
                DemoNotificationConfiguration.EVENT_DEMO_BROADCAST,
                DemoNotificationConfiguration.EVENT_VISIT_CREATED,
                DemoNotificationConfiguration.EVENT_VISIT_UPDATED
        );
        eventTypeField.setValue(DemoNotificationConfiguration.EVENT_DEMO_BROADCAST);

        List<Visit> recentVisits = dataManager.load(Visit.class)
                .query("select v from petclinic_Visit v order by v.visitStart desc")
                .fetchPlan(fp -> fp.addFetchPlan("_base")
                        .add("pet", p -> p.addFetchPlan("_base").add("owner", "_base").add("type", "_base"))
                        .add("assignedNurse", "_base"))
                .maxResults(30)
                .list();
        visitField.setItems(recentVisits);
        visitField.setItemLabelGenerator(v -> {
            String petName = v.getPet() != null ? v.getPet().getName() : "Pet";
            String start = v.getVisitStart() != null ? FMT.format(v.getVisitStart()) : "";
            return petName + " — " + start + (v.getType() != null ? " (" + v.getType() + ")" : "");
        });
        if (!recentVisits.isEmpty()) {
            visitField.setValue(recentVisits.get(0));
        }

        subjectField.setValue("Multi-channel Demo Alert");
        messageField.setValue("Hello from Jmix Petclinic powered by Digitilius jmix-notify, jmix-sse, and llm-connection!");
    }

    @Subscribe("selectAllChannelsBtn")
    public void onSelectAllChannelsBtnClick(final ClickEvent<JmixButton> event) {
        chInApp.setValue(true);
        chEmail.setValue(true);
        chTelegram.setValue(true);
        chSlack.setValue(true);
        chMax.setValue(true);
    }

    @Subscribe("generateAiSummaryBtn")
    public void onGenerateAiSummaryBtnClick(final ClickEvent<JmixButton> event) {
        Visit visit = visitField.getValue();
        if (visit == null) {
            notifications.show("Select a visit first.");
            return;
        }
        VisitSummaryLlmService.SummaryResult result = visitSummaryLlmService.generateSummary(visit);
        if (result.ok()) {
            String petName = visit.getPet() != null ? visit.getPet().getName() : "Pet";
            subjectField.setValue("AI Visit Summary: " + petName);
            messageField.setValue(result.text());
            notifications.create("AI summary generated using model " + result.model())
                    .withType(Notifications.Type.SUCCESS)
                    .show();
        } else {
            notifications.create(result.errorMessage())
                    .withType(Notifications.Type.WARNING)
                    .show();
        }
    }

    @Subscribe("sendBtn")
    public void onSendBtnClick(final ClickEvent<JmixButton> event) {
        User recipient = recipientField.getValue();
        String eventType = eventTypeField.getValue();
        if (recipient == null || eventType == null) {
            notifications.show("Recipient and event type are required.");
            return;
        }

        List<String> channels = new ArrayList<>();
        if (Boolean.TRUE.equals(chInApp.getValue())) channels.add(InAppNotificationChannel.CHANNEL_ID);
        if (Boolean.TRUE.equals(chEmail.getValue())) channels.add(EmailNotificationChannel.CHANNEL_ID);
        if (Boolean.TRUE.equals(chTelegram.getValue())) channels.add(TelegramNotificationChannel.CHANNEL_ID);
        if (Boolean.TRUE.equals(chSlack.getValue())) channels.add(SlackNotificationChannel.CHANNEL_ID);
        if (Boolean.TRUE.equals(chMax.getValue())) channels.add(MaxNotificationChannel.CHANNEL_ID);

        if (channels.isEmpty()) {
            notifications.show("Select at least one channel.");
            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("subject", subjectField.getValue());
        payload.put("message", messageField.getValue());
        Visit visit = visitField.getValue();
        payload.put("petName", visit != null && visit.getPet() != null ? visit.getPet().getName() : "Leo");
        payload.put("ownerName", visit != null && visit.getPet() != null && visit.getPet().getOwner() != null
                ? visit.getPet().getOwner().getFullName() : "George Franklin");
        payload.put("visitType", visit != null && visit.getType() != null ? visit.getType().name() : "REGULAR_CHECKUP");
        payload.put("treatmentStatus", visit != null && visit.getTreatmentStatus() != null
                ? visit.getTreatmentStatus().name() : "UPCOMING");
        payload.put("visitStart", visit != null && visit.getVisitStart() != null
                ? FMT.format(visit.getVisitStart()) : "Today");
        payload.put("description", messageField.getValue());

        String idemKey = idempotencyKeyField.getValue();
        NotificationRequest request = NotificationRequest.builder(eventType)
                .targetRecipient(recipient.getUsername())
                .channelsOverride(channels)
                .idempotencyKey(idemKey != null && !idemKey.isBlank() ? idemKey.trim() : null)
                .payload(payload)
                .actionUrl("/addons/inbox")
                .build();

        List<NotifyDelivery> created = notificationPublisher.publish(request);
        if (created.isEmpty()) {
            resultLabel.setText("0 deliveries created (deduplicated by idempotencyKey or opted out).");
            notifications.create("Deduplicated or opted out — 0 deliveries created.")
                    .withType(Notifications.Type.WARNING)
                    .show();
        } else {
            String summary = "Queued " + created.size() + " delivery record(s) for " + recipient.getUsername()
                    + " across " + channels;
            resultLabel.setText(summary);
            notifications.create(summary)
                    .withType(Notifications.Type.SUCCESS)
                    .show();
        }
    }
}

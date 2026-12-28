// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.view.addons;

import com.digitilius.jmixnotify.channel.EmailNotificationChannel;
import com.digitilius.jmixnotify.channel.InAppNotificationChannel;
import com.digitilius.jmixnotify.channel.MaxNotificationChannel;
import com.digitilius.jmixnotify.channel.SlackNotificationChannel;
import com.digitilius.jmixnotify.channel.TelegramNotificationChannel;
import com.digitilius.jmixnotify.max.MaxAccountLinkingService;
import com.digitilius.jmixnotify.preference.NotificationPreferenceService;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.router.Route;
import io.jmix.core.usersubstitution.CurrentUserSubstitution;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import io.jmix.petclinic.addons.DemoNotificationConfiguration;
import io.jmix.petclinic.view.main.MainView;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "addons/preferences", layout = MainView.class)
@ViewController("petclinic_NotificationPreferencesView")
@ViewDescriptor("notification-preferences-view.xml")
public class NotificationPreferencesView extends StandardView {

    @Autowired
    private NotificationPreferenceService preferenceService;

    @Autowired
    private MaxAccountLinkingService maxLinkingService;

    @Autowired
    private CurrentUserSubstitution currentUserSubstitution;

    @Autowired
    private Notifications notifications;

    @ViewComponent
    private H3 userHeader;

    @ViewComponent
    private ComboBox<String> prefEventTypeField;
    @ViewComponent
    private Checkbox prefInApp;
    @ViewComponent
    private Checkbox prefEmail;
    @ViewComponent
    private Checkbox prefTelegram;
    @ViewComponent
    private Checkbox prefSlack;
    @ViewComponent
    private Checkbox prefMax;

    @ViewComponent
    private Checkbox quietEnabledCheckbox;
    @ViewComponent
    private ComboBox<String> quietZoneField;
    @ViewComponent
    private TimePicker quietStartField;
    @ViewComponent
    private TimePicker quietEndField;

    @ViewComponent
    private TextField telegramChatIdField;
    @ViewComponent
    private TextField slackAddressField;
    @ViewComponent
    private TextField maxAddressField;
    @ViewComponent
    private TextField maxDeepLinkField;
    @ViewComponent
    private TextField maxSimUserIdField;

    private String lastGeneratedMaxToken;

    @Subscribe
    public void onInit(final InitEvent event) {
        prefEventTypeField.setItems(
                DemoNotificationConfiguration.EVENT_DEMO_BROADCAST,
                DemoNotificationConfiguration.EVENT_VISIT_CREATED,
                DemoNotificationConfiguration.EVENT_VISIT_UPDATED
        );
        prefEventTypeField.setValue(DemoNotificationConfiguration.EVENT_DEMO_BROADCAST);
        prefEventTypeField.addValueChangeListener(e -> loadPreferencesForSelectedEvent());

        quietZoneField.setItems(List.of(
                "UTC", "America/Chicago", "America/New_York", "Europe/London",
                "Europe/Berlin", "Europe/Moscow", "Asia/Tokyo"
        ));
        quietZoneField.setValue("UTC");
        quietStartField.setValue(LocalTime.of(22, 0));
        quietEndField.setValue(LocalTime.of(8, 0));
    }

    @Subscribe
    public void onBeforeShow(final BeforeShowEvent event) {
        userHeader.setText("Notification Settings for user: " + currentUsername());
        loadPreferencesForSelectedEvent();
        loadBindings();
    }

    @Subscribe("savePrefsBtn")
    public void onSavePrefsBtnClick(final ClickEvent<JmixButton> event) {
        String user = currentUsername();
        String eventType = prefEventTypeField.getValue();
        if (eventType == null) {
            return;
        }
        preferenceService.setChannelEnabled(null, user, eventType, InAppNotificationChannel.CHANNEL_ID, Boolean.TRUE.equals(prefInApp.getValue()));
        preferenceService.setChannelEnabled(null, user, eventType, EmailNotificationChannel.CHANNEL_ID, Boolean.TRUE.equals(prefEmail.getValue()));
        preferenceService.setChannelEnabled(null, user, eventType, TelegramNotificationChannel.CHANNEL_ID, Boolean.TRUE.equals(prefTelegram.getValue()));
        preferenceService.setChannelEnabled(null, user, eventType, SlackNotificationChannel.CHANNEL_ID, Boolean.TRUE.equals(prefSlack.getValue()));
        preferenceService.setChannelEnabled(null, user, eventType, MaxNotificationChannel.CHANNEL_ID, Boolean.TRUE.equals(prefMax.getValue()));
        notifications.create("Channel preferences saved for " + eventType)
                .withType(Notifications.Type.SUCCESS)
                .show();
    }

    @Subscribe("saveQuietHoursBtn")
    public void onSaveQuietHoursBtnClick(final ClickEvent<JmixButton> event) {
        boolean enabled = Boolean.TRUE.equals(quietEnabledCheckbox.getValue());
        ZoneId zone = ZoneId.of(quietZoneField.getValue() != null ? quietZoneField.getValue() : "UTC");
        LocalTime start = quietStartField.getValue() != null ? quietStartField.getValue() : LocalTime.of(22, 0);
        LocalTime end = quietEndField.getValue() != null ? quietEndField.getValue() : LocalTime.of(8, 0);
        preferenceService.setQuietHours(null, currentUsername(), enabled, start, end, zone);
        notifications.create("Quiet hours updated (" + (enabled ? start + " - " + end + " " + zone : "disabled") + ")")
                .withType(Notifications.Type.SUCCESS)
                .show();
    }

    @Subscribe("saveTelegramBtn")
    public void onSaveTelegramBtnClick(final ClickEvent<JmixButton> event) {
        String addr = telegramChatIdField.getValue();
        if (addr == null || addr.isBlank()) {
            notifications.show("Enter a Telegram chat_id first.");
            return;
        }
        preferenceService.bindChannel(null, currentUsername(), TelegramNotificationChannel.CHANNEL_ID, addr.trim());
        notifications.create("Telegram chat_id bound.").withType(Notifications.Type.SUCCESS).show();
    }

    @Subscribe("unbindTelegramBtn")
    public void onUnbindTelegramBtnClick(final ClickEvent<JmixButton> event) {
        preferenceService.unbindChannel(null, currentUsername(), TelegramNotificationChannel.CHANNEL_ID);
        telegramChatIdField.clear();
        notifications.show("Telegram channel unbound.");
    }

    @Subscribe("saveSlackBtn")
    public void onSaveSlackBtnClick(final ClickEvent<JmixButton> event) {
        String addr = slackAddressField.getValue();
        if (addr == null || addr.isBlank()) {
            notifications.show("Enter a Slack channel/user ID or Incoming Webhook URL first.");
            return;
        }
        preferenceService.bindChannel(null, currentUsername(), SlackNotificationChannel.CHANNEL_ID, addr.trim());
        notifications.create("Slack address bound.").withType(Notifications.Type.SUCCESS).show();
    }

    @Subscribe("unbindSlackBtn")
    public void onUnbindSlackBtnClick(final ClickEvent<JmixButton> event) {
        preferenceService.unbindChannel(null, currentUsername(), SlackNotificationChannel.CHANNEL_ID);
        slackAddressField.clear();
        notifications.show("Slack channel unbound.");
    }

    @Subscribe("generateMaxLinkBtn")
    public void onGenerateMaxLinkBtnClick(final ClickEvent<JmixButton> event) {
        MaxAccountLinkingService.MaxLinkOffer offer = maxLinkingService.createLinkOffer(null, currentUsername());
        this.lastGeneratedMaxToken = offer.token();
        maxDeepLinkField.setValue(offer.deepLinkUrl());
        notifications.create("One-time Max link generated (expires " + offer.expiresAt() + ").")
                .withType(Notifications.Type.SUCCESS)
                .show();
    }

    @Subscribe("simulateMaxWebhookBtn")
    public void onSimulateMaxWebhookBtnClick(final ClickEvent<JmixButton> event) {
        if (lastGeneratedMaxToken == null || lastGeneratedMaxToken.isBlank()) {
            notifications.show("Generate a one-time Max link first.");
            return;
        }
        String simUserId = maxSimUserIdField.getValue();
        if (simUserId == null || simUserId.isBlank()) {
            simUserId = "max-demo-user-1001";
        }
        boolean linked = maxLinkingService.handleBotStarted(lastGeneratedMaxToken, simUserId.trim());
        if (linked) {
            lastGeneratedMaxToken = null;
            loadBindings();
            notifications.create("Simulated Max /start webhook succeeded — Max account linked!")
                    .withType(Notifications.Type.SUCCESS)
                    .show();
        } else {
            notifications.create("Token was already used or expired. Generate a new link.")
                    .withType(Notifications.Type.WARNING)
                    .show();
        }
    }

    @Subscribe("unbindMaxBtn")
    public void onUnbindMaxBtnClick(final ClickEvent<JmixButton> event) {
        preferenceService.unbindChannel(null, currentUsername(), MaxNotificationChannel.CHANNEL_ID);
        maxAddressField.clear();
        notifications.show("Max channel unbound.");
    }

    private void loadPreferencesForSelectedEvent() {
        String user = currentUsername();
        String eventType = prefEventTypeField.getValue();
        if (eventType == null) {
            return;
        }
        prefInApp.setValue(preferenceService.isChannelEnabled(null, user, eventType, InAppNotificationChannel.CHANNEL_ID, true));
        prefEmail.setValue(preferenceService.isChannelEnabled(null, user, eventType, EmailNotificationChannel.CHANNEL_ID, true));
        prefTelegram.setValue(preferenceService.isChannelEnabled(null, user, eventType, TelegramNotificationChannel.CHANNEL_ID, true));
        prefSlack.setValue(preferenceService.isChannelEnabled(null, user, eventType, SlackNotificationChannel.CHANNEL_ID, true));
        prefMax.setValue(preferenceService.isChannelEnabled(null, user, eventType, MaxNotificationChannel.CHANNEL_ID, true));
    }

    private void loadBindings() {
        String user = currentUsername();
        telegramChatIdField.setValue(preferenceService.findActiveAddress(null, user, TelegramNotificationChannel.CHANNEL_ID).orElse(""));
        slackAddressField.setValue(preferenceService.findActiveAddress(null, user, SlackNotificationChannel.CHANNEL_ID).orElse(""));
        maxAddressField.setValue(preferenceService.findActiveAddress(null, user, MaxNotificationChannel.CHANNEL_ID).orElse(""));
    }

    private String currentUsername() {
        return currentUserSubstitution.getEffectiveUser().getUsername();
    }
}

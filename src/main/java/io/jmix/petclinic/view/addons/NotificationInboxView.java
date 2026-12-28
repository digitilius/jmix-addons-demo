// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.view.addons;

import com.digitilius.jmixnotify.inbox.InboxItemView;
import com.digitilius.jmixnotify.inbox.InboxService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import io.jmix.core.usersubstitution.CurrentUserSubstitution;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import io.jmix.petclinic.addons.InAppNotificationUiBroadcaster;
import io.jmix.petclinic.view.main.MainView;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "addons/inbox", layout = MainView.class)
@ViewController("petclinic_NotificationInboxView")
@ViewDescriptor("notification-inbox-view.xml")
public class NotificationInboxView extends StandardView {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    @Autowired
    private InboxService inboxService;

    @Autowired
    private CurrentUserSubstitution currentUserSubstitution;

    @Autowired
    private InAppNotificationUiBroadcaster uiBroadcaster;

    @Autowired
    private Notifications notifications;

    @ViewComponent
    private Checkbox unreadOnlyCheckbox;

    @ViewComponent
    private Span statusBadge;

    @ViewComponent
    private VerticalLayout gridContainer;

    private Grid<InboxItemView> inboxGrid;
    private Registration pushRegistration;

    @Subscribe
    public void onInit(final InitEvent event) {
        inboxGrid = new Grid<>(InboxItemView.class, false);
        inboxGrid.setSizeFull();
        inboxGrid.addColumn(item -> item.isUnread() ? "UNREAD" : "READ")
                .setHeader("State").setAutoWidth(true).setFlexGrow(0);
        inboxGrid.addColumn(InboxItemView::eventType)
                .setHeader("Event").setAutoWidth(true).setFlexGrow(0);
        inboxGrid.addColumn(InboxItemView::title)
                .setHeader("Title").setAutoWidth(true).setFlexGrow(1);
        inboxGrid.addColumn(InboxItemView::body)
                .setHeader("Message").setFlexGrow(2);
        inboxGrid.addColumn(item -> item.createdAt() != null ? TIME_FMT.format(item.createdAt()) : "")
                .setHeader("Created").setAutoWidth(true).setFlexGrow(0);
        gridContainer.add(inboxGrid);

        unreadOnlyCheckbox.addValueChangeListener(e -> reloadInbox());
    }

    @Subscribe
    public void onBeforeShow(final BeforeShowEvent event) {
        reloadInbox();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        String username = currentUsername();
        pushRegistration = uiBroadcaster.register(username, item ->
                attachEvent.getUI().access(() -> {
                    reloadInbox();
                    notifications.create("New notification: " + item.title())
                            .withType(Notifications.Type.SUCCESS)
                            .show();
                }));
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (pushRegistration != null) {
            pushRegistration.remove();
            pushRegistration = null;
        }
        super.onDetach(detachEvent);
    }

    @Subscribe("refreshBtn")
    public void onRefreshBtnClick(final ClickEvent<JmixButton> event) {
        reloadInbox();
    }

    @Subscribe("markReadBtn")
    public void onMarkReadBtnClick(final ClickEvent<JmixButton> event) {
        InboxItemView selected = inboxGrid.asSingleSelect().getValue();
        if (selected == null) {
            notifications.show("Select a notification first.");
            return;
        }
        inboxService.markAsRead(null, currentUsername(), selected.id());
        reloadInbox();
    }

    @Subscribe("markAllReadBtn")
    public void onMarkAllReadBtnClick(final ClickEvent<JmixButton> event) {
        int updated = inboxService.markAllAsRead(null, currentUsername());
        reloadInbox();
        notifications.show("Marked " + updated + " notification(s) as read.");
    }

    private void reloadInbox() {
        String username = currentUsername();
        boolean unreadOnly = Boolean.TRUE.equals(unreadOnlyCheckbox.getValue());
        List<InboxItemView> items = inboxService.listItems(null, username, unreadOnly, 100);
        long unread = inboxService.countUnread(null, username);
        inboxGrid.setItems(items);
        statusBadge.setText("User: " + username + " | Unread: " + unread);
    }

    private String currentUsername() {
        return currentUserSubstitution.getEffectiveUser().getUsername();
    }
}

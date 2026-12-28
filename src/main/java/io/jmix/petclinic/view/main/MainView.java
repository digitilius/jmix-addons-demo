package io.jmix.petclinic.view.main;

import com.digitilius.jmixnotify.inbox.InboxService;
import com.google.common.base.Strings;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.avatar.AvatarVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import io.jmix.core.DataManager;
import io.jmix.core.Messages;
import io.jmix.core.usersubstitution.CurrentUserSubstitution;
import io.jmix.flowui.UiComponents;
import io.jmix.flowui.ViewNavigators;
import io.jmix.flowui.app.main.StandardMainView;
import io.jmix.flowui.component.main.JmixListMenu;
import io.jmix.flowui.facet.Timer;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.kit.component.main.ListMenu;
import io.jmix.flowui.view.*;
import io.jmix.petclinic.addons.InAppNotificationUiBroadcaster;
import io.jmix.petclinic.entity.User;
import io.jmix.petclinic.online.OnlineDemoDataCreator;
import io.jmix.petclinic.view.addons.NotificationInboxView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;

@Route("")
@ViewController("MainView")
@ViewDescriptor("main-view.xml")
public class MainView extends StandardMainView {

    @Autowired
    private UiComponents uiComponents;

    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private DataManager dataManager;

    @Autowired
    private Messages messages;

    @Autowired
    private CurrentUserSubstitution currentUserSubstitution;

    @Autowired(required = false)
    private OnlineDemoDataCreator onlineDemoDataCreator;

    @Autowired
    private InboxService inboxService;

    @Autowired
    private InAppNotificationUiBroadcaster uiBroadcaster;

    @Autowired
    private ViewNavigators viewNavigators;

    @ViewComponent
    private JmixListMenu menu;

    @ViewComponent
    private Span unreadBadge;

    private Registration pushRegistration;

    @Subscribe
    public void onInit(final InitEvent event) {
        initMyVisitBadge();
        refreshUnreadBadge();
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        if (onlineDemoDataCreator != null) {
            onlineDemoDataCreator.createDemoData();
        }
        refreshUnreadBadge();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        String username = currentUserSubstitution.getEffectiveUser().getUsername();
        pushRegistration = uiBroadcaster.register(username, item ->
                attachEvent.getUI().access(this::refreshUnreadBadge));
        // Connect browser SSE stream from jmix-sse (/petclinic/events) for live event delivery
        attachEvent.getUI().getPage().executeJs(
                "if (!window.__jmixAddonsSse) {"
                        + "  try {"
                        + "    var es = new EventSource('/petclinic/events');"
                        + "    window.__jmixAddonsSse = es;"
                        + "  } catch (e) {}"
                        + "}");
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (pushRegistration != null) {
            pushRegistration.remove();
            pushRegistration = null;
        }
        super.onDetach(detachEvent);
    }

    @Subscribe("inboxBellBtn")
    public void onInboxBellBtnClick(final ClickEvent<JmixButton> event) {
        viewNavigators.view(this, NotificationInboxView.class).navigate();
    }

    @Subscribe("refreshMyVisitsBadge")
    public void onRefreshMyVisitsBadgeTimerAction(final Timer.TimerActionEvent event) {
        ListMenu.MenuItem menuItem = menu.getMenuItem("petclinic_MyVisits");

        if (menuItem != null && menuItem.getSuffixComponent() instanceof Span badge) {
            badge.setText(messageBundle.formatMessage("myVisitMenuItemBadge.text", calculateAmountOfVisits()));
        }
        refreshUnreadBadge();
    }

    private void refreshUnreadBadge() {
        if (unreadBadge == null) {
            return;
        }
        UserDetails user = currentUserSubstitution.getEffectiveUser();
        if (user == null || user.getUsername() == null) {
            return;
        }
        long unread = inboxService.countUnread(null, user.getUsername());
        unreadBadge.setText(String.valueOf(unread));
        unreadBadge.setVisible(unread > 0);
    }

    @Install(to = "userMenu", subject = "buttonRenderer")
    private Component userMenuButtonRenderer(final UserDetails userDetails) {
        if (!(userDetails instanceof User user)) {
            return null;
        }

        String userName = generateUserName(user);

        Div content = uiComponents.create(Div.class);
        content.setClassName("user-menu-button-content");

        Avatar avatar = createAvatar(userName);

        Span name = uiComponents.create(Span.class);
        name.setText(userName);
        name.setClassName("user-menu-text");

        content.add(avatar, name);

        if (isSubstituted(user)) {
            Span subtext = uiComponents.create(Span.class);
            subtext.setText(messages.getMessage("userMenu.substituted"));
            subtext.setClassName("user-menu-subtext");

            content.add(subtext);
        }

        return content;
    }

    @Install(to = "userMenu", subject = "headerRenderer")
    private Component userMenuHeaderRenderer(final UserDetails userDetails) {
        if (!(userDetails instanceof User user)) {
            return null;
        }

        Div content = uiComponents.create(Div.class);
        content.setClassName("user-menu-header-content");

        String name = generateUserName(user);

        Avatar avatar = createAvatar(name);
        avatar.addThemeVariants(AvatarVariant.LUMO_LARGE);

        Span text = uiComponents.create(Span.class);
        text.setText(name);
        text.setClassName("user-menu-text");

        content.add(avatar, text);

        if (name.equals(user.getUsername())) {
            text.addClassNames("user-menu-text-subtext");
        } else {
            Span subtext = uiComponents.create(Span.class);
            subtext.setText(user.getUsername());
            subtext.setClassName("user-menu-subtext");

            content.add(subtext);
        }

        return content;
    }

    private Avatar createAvatar(String fullName) {
        Avatar avatar = uiComponents.create(Avatar.class);
        avatar.setName(fullName);
        avatar.getElement().setAttribute("tabindex", "-1");
        avatar.setClassName("user-menu-avatar");

        return avatar;
    }

    private String generateUserName(User user) {
        String userName = String.format("%s %s",
                        Strings.nullToEmpty(user.getFirstName()),
                        Strings.nullToEmpty(user.getLastName()))
                .trim();

        return userName.isEmpty() ? user.getUsername() : userName;
    }

    private boolean isSubstituted(User user) {
        UserDetails authenticatedUser = currentUserSubstitution.getAuthenticatedUser();
        return user != null && !authenticatedUser.getUsername().equals(user.getUsername());
    }

    private void initMyVisitBadge() {
        Span badge = uiComponents.create(Span.class);
        badge.setText(messageBundle.formatMessage("myVisitMenuItemBadge.text", calculateAmountOfVisits()));
        badge.getElement().getThemeList().add("badge warning");

        ListMenu.MenuItem menuItem = menu.getMenuItem("petclinic_MyVisits");
        if (menuItem != null) {
            menuItem.setSuffixComponent(badge);
        }
    }

    private long calculateAmountOfVisits() {
        return dataManager.loadValue("select count(e) from petclinic_Visit e " +
                                "where e.assignedNurse = :currentUser " +
                                "and e.treatmentStatus <> @enum(io.jmix.petclinic.entity.visit.VisitTreatmentStatus.DONE)",
                        Long.class)
                .parameter("currentUser", currentUserSubstitution.getEffectiveUser())
                .one();
    }
}

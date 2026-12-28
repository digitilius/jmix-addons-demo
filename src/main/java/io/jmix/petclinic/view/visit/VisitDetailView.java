package io.jmix.petclinic.view.visit;

import com.digitilius.jmixnotify.NotificationPublisher;
import com.digitilius.jmixnotify.NotificationRequest;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.*;
import io.jmix.petclinic.EmployeeRepository;
import io.jmix.petclinic.addons.DemoNotificationConfiguration;
import io.jmix.petclinic.addons.VisitSummaryLlmService;
import io.jmix.petclinic.entity.User;
import io.jmix.petclinic.entity.visit.Visit;
import io.jmix.petclinic.view.main.MainView;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "visits/:id", layout = MainView.class)
@ViewController("petclinic_Visit.detail")
@ViewDescriptor("visit-detail-view.xml")
@EditedEntityContainer("visitDc")
public class VisitDetailView extends StandardDetailView<Visit> {
    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private VisitSummaryLlmService visitSummaryLlmService;

    @Autowired
    private NotificationPublisher notificationPublisher;

    @Autowired
    private Notifications notifications;

    @ViewComponent
    private EntityComboBox<User> assignedNurseField;

    @Subscribe
    public void onInit(final InitEvent event) {
        assignedNurseField.setItems(employeeRepository.findAllNurses());
    }

    @Subscribe("aiSummaryNotifyBtn")
    public void onAiSummaryNotifyBtnClick(final ClickEvent<JmixButton> event) {
        Visit visit = getEditedEntity();
        VisitSummaryLlmService.SummaryResult result = visitSummaryLlmService.generateSummary(visit);
        if (!result.ok()) {
            notifications.create(result.errorMessage())
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }
        String recipient = visit.getAssignedNurse() != null && visit.getAssignedNurse().getUsername() != null
                ? visit.getAssignedNurse().getUsername()
                : "admin";
        String petName = visit.getPet() != null && visit.getPet().getName() != null
                ? visit.getPet().getName() : "Pet";

        var deliveries = notificationPublisher.publish(
                NotificationRequest.builder(DemoNotificationConfiguration.EVENT_DEMO_BROADCAST)
                        .targetRecipient(recipient)
                        .payload(Map.of(
                                "subject", "AI Visit Summary: " + petName,
                                "message", result.text()))
                        .actionUrl("/visits/" + visit.getId())
                        .build());

        notifications.create("AI summary generated (" + result.model() + ") and queued "
                        + deliveries.size() + " notification(s) for " + recipient)
                .withType(Notifications.Type.SUCCESS)
                .show();
    }
}

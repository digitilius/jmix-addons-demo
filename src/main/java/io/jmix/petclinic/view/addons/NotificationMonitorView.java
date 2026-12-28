// Copyright 2026 Digitilius and contributors
// SPDX-License-Identifier: Apache-2.0

package io.jmix.petclinic.view.addons;

import com.digitilius.jmixnotify.entity.NotifyDelivery;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import io.jmix.petclinic.view.main.MainView;

@Route(value = "addons/monitor", layout = MainView.class)
@ViewController("petclinic_NotificationMonitorView")
@ViewDescriptor("notification-monitor-view.xml")
public class NotificationMonitorView extends StandardView {

    @ViewComponent
    private CollectionLoader<NotifyDelivery> deliveriesDl;

    @ViewComponent
    private CollectionContainer<NotifyDelivery> deliveriesDc;

    @ViewComponent
    private Span summarySpan;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        updateSummary();
    }

    @Subscribe("refreshBtn")
    public void onRefreshBtnClick(final ClickEvent<JmixButton> event) {
        deliveriesDl.load();
        updateSummary();
    }

    private void updateSummary() {
        summarySpan.setText("Total deliveries: " + deliveriesDc.getItems().size());
    }
}

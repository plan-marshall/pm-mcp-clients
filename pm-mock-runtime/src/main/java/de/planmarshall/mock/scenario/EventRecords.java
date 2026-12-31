/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.scenario;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.PlanRevisionQueuedEvent;
import de.planmarshall.api.control.HoldChangedEvent;
import de.planmarshall.api.decision.DecisionAnsweredEvent;
import de.planmarshall.api.decision.DecisionChangedEvent;
import de.planmarshall.api.decision.DecisionClosedEvent;
import de.planmarshall.api.decision.DecisionOpenedEvent;
import de.planmarshall.api.entry.DevicePairedEvent;
import de.planmarshall.api.entry.DeviceRenamedEvent;
import de.planmarshall.api.entry.DeviceRevokedEvent;
import de.planmarshall.api.entry.ListenerChangedEvent;
import de.planmarshall.api.event.EventName;
import de.planmarshall.api.overview.ActivityChangedEvent;
import de.planmarshall.api.overview.NeedsOperatorChangedEvent;
import de.planmarshall.api.overview.PhaseChangedEvent;
import de.planmarshall.api.overview.PlanWaitChangedEvent;
import de.planmarshall.api.overview.ProjectWorkChangedEvent;
import de.planmarshall.api.process.InstanceChangedEvent;
import de.planmarshall.api.process.StateEnteredEvent;
import de.planmarshall.api.process.StateLeftEvent;
import de.planmarshall.api.process.StepClosedEvent;
import de.planmarshall.api.process.StepOpenedEvent;
import de.planmarshall.api.process.SubworkflowCalledEvent;
import de.planmarshall.api.process.SubworkflowReturnedEvent;
import de.planmarshall.api.process.TaskOffTrackEvent;
import de.planmarshall.api.process.TokensChangedEvent;
import de.planmarshall.api.project.ProjectChangedEvent;
import de.planmarshall.api.report.ReportReadEvent;
import de.planmarshall.api.report.ReportSentEvent;
import de.planmarshall.api.report.ReportUnreadEvent;
import de.planmarshall.api.system.CleanupDecidedEvent;
import de.planmarshall.api.system.CleanupJobOpenedEvent;
import de.planmarshall.api.system.RuntimeDrainingEvent;

/**
 * The {@code pm-api} records that read an event's payload. What an event must carry is what its
 * record requires, not the list of members the catalogue allows it: a scheduled event a client could
 * not read is refused at the load. The chat events and {@code plan.change_captured} are read by the
 * loader's own checks, and an event without a record here is held to the catalogue's members only.
 */
@UtilityClass
class EventRecords {

    /** Reads the payload of one event through its record. */
    @FunctionalInterface
    private interface Reader {

        /**
         * @param payload the event's payload, without the envelope's members
         * @return the record
         * @throws IOException if the payload lacks a member the record requires or carries one it refuses
         */
        Object read(Map<String, Object> payload) throws IOException;
    }

    private static final Map<String, Reader> READERS = everyReader();

    private static Map<String, Reader> everyReader() {
        var readers = new HashMap<String, Reader>();
        readers.put(ActivityChangedEvent.EVENT_NAME, ActivityChangedEvent::fromMap);
        readers.put(CleanupDecidedEvent.EVENT_NAME, CleanupDecidedEvent::fromMap);
        readers.put(CleanupJobOpenedEvent.EVENT_NAME, CleanupJobOpenedEvent::fromMap);
        readers.put(DecisionAnsweredEvent.EVENT_NAME, DecisionAnsweredEvent::fromMap);
        readers.put(DecisionChangedEvent.EVENT_NAME, DecisionChangedEvent::fromMap);
        readers.put(DecisionClosedEvent.EVENT_NAME, DecisionClosedEvent::fromMap);
        readers.put(DecisionOpenedEvent.EVENT_NAME, DecisionOpenedEvent::fromMap);
        readers.put(DevicePairedEvent.EVENT_NAME, DevicePairedEvent::fromMap);
        readers.put(DeviceRenamedEvent.EVENT_NAME, DeviceRenamedEvent::fromMap);
        readers.put(DeviceRevokedEvent.EVENT_NAME, DeviceRevokedEvent::fromMap);
        readers.put(InstanceChangedEvent.EVENT_NAME, InstanceChangedEvent::fromMap);
        readers.put(ListenerChangedEvent.EVENT_NAME, ListenerChangedEvent::fromMap);
        readers.put(NeedsOperatorChangedEvent.EVENT_NAME, NeedsOperatorChangedEvent::fromMap);
        readers.put(PhaseChangedEvent.EVENT_NAME, PhaseChangedEvent::fromMap);
        readers.put(PlanRevisionQueuedEvent.EVENT_NAME, PlanRevisionQueuedEvent::fromMap);
        readers.put(PlanWaitChangedEvent.EVENT_NAME, PlanWaitChangedEvent::fromMap);
        readers.put(ProjectChangedEvent.EVENT_NAME, ProjectChangedEvent::fromMap);
        readers.put(ReportReadEvent.EVENT_NAME, ReportReadEvent::fromMap);
        readers.put(ReportSentEvent.EVENT_NAME, ReportSentEvent::fromMap);
        readers.put(ReportUnreadEvent.EVENT_NAME, ReportUnreadEvent::fromMap);
        readers.put(RuntimeDrainingEvent.EVENT_NAME, RuntimeDrainingEvent::fromMap);
        readers.put(StateEnteredEvent.EVENT_NAME, StateEnteredEvent::fromMap);
        readers.put(StateLeftEvent.EVENT_NAME, StateLeftEvent::fromMap);
        readers.put(StepClosedEvent.EVENT_NAME, StepClosedEvent::fromMap);
        readers.put(StepOpenedEvent.EVENT_NAME, StepOpenedEvent::fromMap);
        readers.put(SubworkflowCalledEvent.EVENT_NAME, SubworkflowCalledEvent::fromMap);
        readers.put(SubworkflowReturnedEvent.EVENT_NAME, SubworkflowReturnedEvent::fromMap);
        readers.put(TaskOffTrackEvent.EVENT_NAME, TaskOffTrackEvent::fromMap);
        readers.put(TokensChangedEvent.EVENT_NAME, TokensChangedEvent::fromMap);
        for (var hold : List.of(EventName.HOLD_OPENED, EventName.HOLD_CHANGED, EventName.HOLD_CLEARED)) {
            readers.put(hold.wire(), payload -> HoldChangedEvent.fromMap(hold, payload));
        }
        for (var work : List.of(EventName.PROJECT_WORK_STARTED, EventName.PROJECT_WORK_ENDED)) {
            readers.put(work.wire(), payload -> ProjectWorkChangedEvent.fromMap(work, payload));
        }
        return Map.copyOf(readers);
    }

    /**
     * @param event   the event's name
     * @param payload the event's payload, without the envelope's members and the mock's own
     * @return why the event's record does not read the payload, or {@code null} where it reads it or
     *         the event has no record here
     */
    static @Nullable String refusalOf(String event, Map<String, Object> payload) {
        var reader = READERS.get(event);
        if (reader == null) {
            return null;
        }
        try {
            reader.read(payload);
            return null;
        } catch (IOException | IllegalArgumentException e) {
            return String.valueOf(e.getMessage());
        }
    }
}

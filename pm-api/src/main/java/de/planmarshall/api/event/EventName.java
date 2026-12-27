/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.event;

import static de.planmarshall.api.event.EventStream.ENTRY;
import static de.planmarshall.api.event.EventStream.EPIC;
import static de.planmarshall.api.event.EventStream.MACHINE;
import static de.planmarshall.api.event.EventStream.PLAN;
import static de.planmarshall.api.event.EventStream.REPORTS;
import static de.planmarshall.api.event.EventStream.RUNTIME;
import static de.planmarshall.api.event.EventStream.WORKSPACE;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.id.DottedIdentifier;

/**
 * The closed catalogue of the events the runtime streams to the operator's clients, one name of the
 * Event Name grammar ({@code ^[a-z][a-z_]*(\.[a-z][a-z_]*)*$}, at most 64 characters). It is the
 * closed list of the Runtime Model specification (Event Catalogue, {@code 06-event-catalogue.adoc})
 * and the identifier registry (Event Name): a new event, a new payload field, or a new stream is a
 * change of {@code pm-api}.
 * <p>
 * Every member declares the members of its payload ({@link #members()}) and the streams it is sent on
 * ({@link #streams()}), both taken from the catalogue: the mock runtime refuses a member the list of
 * an event lacks, at the place that sends an event and at the load of a scenario. A
 * constructor takes either at least one stream or a set of streams, and refuses an empty set, so no
 * member can lack a declaration and a missing stream is never read as none. The stream-control
 * events {@link #RESET} and {@link #STREAM_CLOSED} are sent on every stream and take the set of all of them, so a stream added
 * later is never left out.
 * <p>
 * The catalogue's {@code plan.change_captured} is the event of the package for a plan's changes.
 * <p>
 * The list is closed and fails closed: an event name read from the wire that is not a member is
 * refused by {@link #fromWire(String)}, never silently accepted. The name written into the SSE
 * {@code event} field and the {@code event} member of the envelope's {@code data} is {@link #wire()}.
 */
public enum EventName {

    // Stream control.

    /**
     * The events after the client's {@code Last-Event-ID} are no longer held, or the runtime started since.
     * Sent on every stream.
     */
    RESET("reset", List.of(), EnumSet.allOf(EventStream.class)),

    /** The stream ends after it, with its reason. Sent on every stream. */
    STREAM_CLOSED("stream.closed", List.of("reason", "channel", "device", "revoked_at", "successor"),
            EnumSet.allOf(EventStream.class)),

    // Runtime, system & cleanup.

    /** The runtime was asked to drain. */
    RUNTIME_DRAINING("runtime.draining", List.of("asked_by", "withdrawable", "then", "deadline_at"), RUNTIME),

    /** A drain was withdrawn before it started. */
    RUNTIME_DRAIN_WITHDRAWN("runtime.drain_withdrawn", List.of(), RUNTIME),

    /** The runtime is stopping. */
    RUNTIME_STOPPING("runtime.stopping", List.of("then"), RUNTIME),

    /** The runtime is upgrading. */
    RUNTIME_UPGRADING("runtime.upgrading", List.of("version", "step", "withdrawable"), RUNTIME),

    /** The successor runtime reports the upgrade done. */
    RUNTIME_UPGRADED("runtime.upgraded", List.of("from_version", "to_version"), RUNTIME),

    /** An upgrade failed. */
    RUNTIME_UPGRADE_FAILED("runtime.upgrade_failed", List.of("version", "reason", "rolled_back"), RUNTIME),

    /** The metrics that changed. */
    SYSTEM_METRICS("system.metrics", List.of("metrics"), RUNTIME),

    /** A cleanup job was opened. */
    CLEANUP_JOB_OPENED("cleanup.job_opened", List.of("job_id", "counts", "freed_bytes"), RUNTIME),

    /** The operator decided for a cleanup job. */
    CLEANUP_DECIDED("cleanup.decided", List.of("job_id", "decision", "remind_at"), RUNTIME),

    /** A cleanup job made progress. */
    CLEANUP_PROGRESS("cleanup.progress", List.of("job_id", "done", "failed", "total"), RUNTIME),

    /** A cleanup job is done. */
    CLEANUP_DONE("cleanup.done", List.of("job_id", "deleted", "failed", "kept"), RUNTIME),

    /** A device was paired. */
    DEVICE_PAIRED("device.paired", List.of("device_id", "label", "paired_from"), RUNTIME),

    /** A device was renamed. */
    DEVICE_RENAMED("device.renamed", List.of("device_id", "label", "paired_from"), RUNTIME),

    /** A device was revoked. */
    DEVICE_REVOKED("device.revoked", List.of("device_id", "label", "paired_from"), RUNTIME),

    /** A web listener changed. */
    LISTENER_CHANGED("listener.changed", List.of("listener", "state", "port"), RUNTIME),

    /** Settings changed at a level. */
    SETTINGS_CHANGED("settings.changed", List.of("level", "keys", "revision", "channel"),
            RUNTIME, MACHINE, WORKSPACE, PLAN),

    /** The favourite projects or their order changed. */
    FAVOURITES_CHANGED("favourites.changed", List.of("project_ids", "channel"), RUNTIME),

    /** A designed unit was put at a level. */
    WORKFLOW_UNIT_PUT("workflow.unit_put", List.of("unit", "level", "project_id", "channel"), RUNTIME),

    /** A designed unit was deleted at a level. */
    WORKFLOW_UNIT_DELETED("workflow.unit_deleted", List.of("unit", "level", "project_id", "channel"), RUNTIME),

    // Overview.

    /** A project gained running work. */
    PROJECT_WORK_STARTED("project.work_started", List.of("project_id"), RUNTIME),

    /** A project lost running work. */
    PROJECT_WORK_ENDED("project.work_ended", List.of("project_id"), RUNTIME),

    /** A project's fields changed. */
    PROJECT_CHANGED("project.changed", List.of("project_id", "display_name", "readiness", "released"), RUNTIME),

    /** A project's identity mark was set or changed. */
    PROJECT_MARK_CHANGED("project.mark_changed", List.of("project_id"), RUNTIME),

    /** A scope started. */
    SCOPE_STARTED("scope.started", List.of("kind", "id", "project_id", "epic_id", "title"), RUNTIME, EPIC),

    /** A scope ended. */
    SCOPE_ENDED("scope.ended", List.of("kind", "id", "outcome", "terminal_reason", "reason"), RUNTIME, EPIC),

    /** A plan's phase changed. */
    PHASE_CHANGED("phase.changed", List.of("plan_id", "phase", "phase_entered_at"), RUNTIME, PLAN, EPIC),

    /** A wait of a plan opened or closed. */
    PLAN_WAIT_CHANGED("plan.wait_changed", List.of("plan_id", "state_entered_at", "wait"), RUNTIME, PLAN, EPIC),

    /** A plan's activity changed. */
    ACTIVITY_CHANGED("activity.changed", List.of("plan_id", "activity", "point"), RUNTIME, PLAN, EPIC),

    /** A plan's {@code queued_revision} changed: queued, its chat ended, or it left the queue. */
    PLAN_REVISION_QUEUED("plan.revision_queued", List.of("plan_id", "queued_revision"), RUNTIME, PLAN, EPIC),

    /** A {@code needs_operator} summary changed. */
    NEEDS_OPERATOR_CHANGED("needs_operator.changed", List.of("kind", "id", "needs_operator"),
            RUNTIME, PLAN, EPIC, WORKSPACE),

    /** A condition was raised. */
    CONDITION_RAISED("condition.raised", List.of("condition"), RUNTIME, PLAN, EPIC, WORKSPACE),

    /** A condition was cleared. */
    CONDITION_CLEARED("condition.cleared", List.of("condition", "cleared_by"), RUNTIME, PLAN, EPIC, WORKSPACE),

    /** A hold opened. */
    HOLD_OPENED("hold.opened", List.of("hold_id", "kind"), RUNTIME, PLAN, EPIC, WORKSPACE, ENTRY),

    /** A hold changed. */
    HOLD_CHANGED("hold.changed", List.of("hold_id", "kind"), RUNTIME, PLAN, EPIC, WORKSPACE, ENTRY),

    /** A hold was cleared. */
    HOLD_CLEARED("hold.cleared", List.of("hold_id", "kind", "cleared_by"), RUNTIME, PLAN, EPIC, WORKSPACE, ENTRY),

    /** An epic's queue row changed. */
    EPIC_ROW_CHANGED("epic.row_changed",
            List.of("epic_id", "plan_id", "status", "waits_for", "waits_for_plan", "cause"),
            RUNTIME, EPIC),

    /** A plan's change was captured, with the new head and the size of the change. */
    PLAN_CHANGE_CAPTURED("plan.change_captured",
            List.of("plan_id", "head", "files_total", "insertions_total", "deletions_total", "unplanned_total"),
            RUNTIME, PLAN, EPIC),

    /** A worker went off track. */
    TASK_OFF_TRACK("task.off_track", List.of("plan_id", "epic_id", "queue_task_id", "signal", "action"),
            RUNTIME, PLAN, EPIC),

    // States, process & decisions.

    /** A state was entered. */
    STATE_ENTERED("state.entered", List.of("node_id", "state_id", "kind"), PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A state was left, with its outcome. */
    STATE_LEFT("state.left", List.of("node_id", "state_id", "kind", "outcome"),
            PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A sub-workflow was called. */
    SUBWORKFLOW_CALLED("subworkflow.called", List.of("node_id", "subworkflow"),
            PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A sub-workflow returned, with its outcome. */
    SUBWORKFLOW_RETURNED("subworkflow.returned", List.of("node_id", "subworkflow", "outcome"),
            PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A step firing opened. */
    STEP_OPENED("step.opened", List.of("node_id", "step_id", "firing"), PLAN),

    /** A step firing closed. */
    STEP_CLOSED("step.closed", List.of("node_id", "step_id", "firing", "outcome"), PLAN),

    /** A new instance version. */
    INSTANCE_CHANGED("instance.changed", List.of("instance_version", "composition_event"), PLAN),

    /** The tokens used so far changed. */
    TOKENS_CHANGED("tokens.changed", List.of("total_tokens", "tokens_in", "tokens_out", "coverage"), PLAN, EPIC),

    /** Progress changed. */
    PROGRESS_CHANGED("progress.changed", List.of("done", "of"), PLAN, MACHINE, WORKSPACE, ENTRY),

    /** A check's result changed. */
    CHECK_RESULT("check.result", List.of("check_id", "result", "cause", "fix"), MACHINE, WORKSPACE, ENTRY),

    /** A decision opened. */
    DECISION_OPENED("decision.opened", List.of("address", "revision"), PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A decision changed. */
    DECISION_CHANGED("decision.changed", List.of("address", "revision"), PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A decision was answered. */
    DECISION_ANSWERED("decision.answered", List.of("address", "revision", "channel"),
            PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A decision closed. */
    DECISION_CLOSED("decision.closed", List.of("address", "revision", "closure"),
            PLAN, EPIC, WORKSPACE, MACHINE, ENTRY),

    /** A source was added. */
    SOURCE_ADDED("source.added", List.of("source_id", "kind"), ENTRY, EPIC),

    /** A source was removed. */
    SOURCE_REMOVED("source.removed", List.of("source_id", "kind"), ENTRY, EPIC),

    /** A source was flagged. */
    SOURCE_FLAGGED("source.flagged", List.of("source_id", "kind"), ENTRY, EPIC),

    /** An entry started its scope. */
    ENTRY_STARTED("entry.started", List.of("kind", "id"), ENTRY),

    /** An entry was abandoned. */
    ENTRY_ABANDONED("entry.abandoned", List.of(), ENTRY),

    /** An onboarding's entry moved into the project's workspace scope. */
    ENTRY_MOVED("entry.moved", List.of("project_id"), ENTRY),

    /** A task was offered. */
    TASK_OFFERED("task.offered", List.of("queue_task_id", "role", "attempt", "of"), PLAN, EPIC, WORKSPACE, MACHINE),

    /** A task ended, with its outcome. */
    TASK_ENDED("task.ended", List.of("queue_task_id", "role", "attempt", "of", "outcome"),
            PLAN, EPIC, WORKSPACE, MACHINE),

    /** A job started. */
    JOB_STARTED("job.started", List.of("job_id", "kind"), PLAN, EPIC, WORKSPACE),

    /** A job ended, with its fate. */
    JOB_ENDED("job.ended", List.of("job_id", "kind", "fate"), PLAN, EPIC, WORKSPACE),

    /** A worker started. */
    WORKER_STARTED("worker.started", List.of("job_id", "role", "harness"), RUNTIME),

    /** A worker was recycled. */
    WORKER_RECYCLED("worker.recycled", List.of("job_id", "role", "harness"), RUNTIME),

    /** A worker was replaced. */
    WORKER_REPLACED("worker.replaced", List.of("job_id", "role", "harness"), RUNTIME),

    /** An epic's automatic mode changed. */
    EPIC_AUTO_CHANGED("epic.auto_changed", List.of("auto_start"), EPIC),

    /** An epic's register changed. */
    EPIC_REGISTER_CHANGED("epic.register_changed", List.of("register", "id"), EPIC),

    /** An epic's decomposition changed. */
    EPIC_DECOMPOSITION_CHANGED("epic.decomposition_changed", List.of("state"), EPIC),

    /** An epic's identity mark was set or changed. */
    EPIC_MARK_CHANGED("epic.mark_changed", List.of("epic_id", "project_id"), RUNTIME, EPIC),

    // Chat.

    /** A turn of a chat started: the operator's message, or a role's reply. */
    CHAT_TURN_STARTED("chat.turn.started",
            List.of("chat_id", "turn_id", "kind", "author", "format", "untrusted", "model", "context", "text"),
            PLAN, EPIC, WORKSPACE, ENTRY),

    /** The next piece of a reply being written. */
    CHAT_TURN_DELTA("chat.turn.delta", List.of("chat_id", "turn_id", "text"), PLAN, EPIC, WORKSPACE, ENTRY),

    /** A step of the role's work on a reply, as a message key. */
    CHAT_TURN_PROGRESS("chat.turn.progress", List.of("chat_id", "turn_id", "step"), PLAN, EPIC, WORKSPACE, ENTRY),

    /** A turn completed, stopped or failed, or a notice was written. */
    CHAT_TURN_COMPLETED("chat.turn.completed",
            List.of("chat_id", "turn_id", "kind", "status", "untrusted", "text", "refs", "reason", "lines"),
            PLAN, EPIC, WORKSPACE, ENTRY),

    /** A proposal of a chat changed its state. */
    CHAT_PROPOSAL("chat.proposal",
            List.of("chat_id", "turn_id", "reply_turn_id", "kind", "state", "finding", "entry_id"),
            PLAN, EPIC, WORKSPACE, ENTRY),

    /** A chat ended. */
    CHAT_ENDED("chat.ended", List.of("chat_id", "ended_by", "channel", "device"), PLAN, EPIC, WORKSPACE, ENTRY),

    // Reports & activity.

    /** A report was sent. */
    REPORT_SENT("report.sent", List.of("report_id", "kind", "from"), REPORTS),

    /** Reports were read. */
    REPORT_READ("report.read", List.of("report_ids"), REPORTS),

    /** One entry of a task's activity journal. */
    ACTIVITY("activity", EventStream.ACTIVITY);

    private final String wire;
    private final Set<String> members;
    private final boolean closedPayload;
    private final Set<EventStream> streams;

    EventName(String wire, List<String> members, EventStream first, EventStream... rest) {
        this(wire, members, EnumSet.of(first, rest));
    }

    /**
     * For the one event whose payload is no closed list of members: an entry of a task's activity journal
     * in the journal's own form, whose members are those of the entry's kind.
     */
    EventName(String wire, EventStream only) {
        this.wire = wire;
        this.members = Set.of();
        this.closedPayload = false;
        this.streams = requireStreams(EnumSet.of(only));
    }

    /**
     * For an event sent on a set of streams derived from {@link EventStream} rather than listed, such as
     * all of them, so a stream added later is included without a change here.
     */
    EventName(String wire, List<String> members, EnumSet<EventStream> streams) {
        this.wire = wire;
        this.members = Collections.unmodifiableSet(new LinkedHashSet<>(members));
        this.closedPayload = true;
        this.streams = requireStreams(streams);
    }

    /**
     * @param streams the streams an event is sent on
     * @return the streams, unmodifiable
     * @throws IllegalArgumentException if the set is empty, so no member can lack a stream
     */
    static Set<EventStream> requireStreams(EnumSet<EventStream> streams) {
        if (streams.isEmpty()) {
            throw new IllegalArgumentException("an event is sent on at least one stream");
        }
        return Collections.unmodifiableSet(EnumSet.copyOf(streams));
    }

    /**
     * @return the wire representation of this event name
     */
    public String wire() {
        return wire;
    }

    /**
     * The members the catalogue gives this event's payload, in the catalogue's order. The envelope's
     * {@code event}, {@code at} and {@code scope} are no members of a payload. A member the catalogue
     * names for a case only (the {@code point} of a pause, the {@code remind_at} of a reminder) is in the
     * list and may be absent from a payload.
     *
     * @return the wire names of the payload's members; empty for an event without a payload and for
     *         the one whose payload is not closed ({@link #closedPayload()})
     */
    public Set<String> members() {
        return members;
    }

    /**
     * @return {@code false} for {@link #ACTIVITY} alone, whose payload is an entry of the activity
     *         journal with the members of its kind; {@code true} for every other event
     */
    public boolean closedPayload() {
        return closedPayload;
    }

    /**
     * @param member the wire name of a member of a payload
     * @return {@code true} if a payload of this event may carry the member
     */
    public boolean allowsMember(String member) {
        return !closedPayload || members.contains(member);
    }

    /**
     * @return the streams the catalogue sends this event on, never empty, in the order of
     *         {@link EventStream}
     */
    public Set<EventStream> streams() {
        return streams;
    }

    /**
     * @param wire the wire representation
     * @return {@code true} if the value satisfies the event name grammar
     */
    public static boolean matchesGrammar(String wire) {
        return DottedIdentifier.eventName(wire);
    }

    /**
     * Resolves a wire value to its catalogue member.
     *
     * @param wire the wire representation
     * @return the matching event name, or {@code null} if none matches
     */
    public static @Nullable EventName fromWireOrNull(@Nullable String wire) {
        if (wire == null) {
            return null;
        }
        for (var name : values()) {
            if (name.wire.equals(wire)) {
                return name;
            }
        }
        return null;
    }

    /**
     * Resolves a wire value to its catalogue member.
     *
     * @param wire the wire representation
     * @return the matching event name
     * @throws IllegalArgumentException if no catalogue member matches (fail-closed)
     */
    public static EventName fromWire(String wire) {
        var name = fromWireOrNull(wire);
        if (name == null) {
            throw new IllegalArgumentException("Unknown event name: " + wire);
        }
        return name;
    }

    /**
     * @param wire the wire representation
     * @return {@code true} if the value is a member of the closed catalogue
     */
    public static boolean isCatalogueMember(String wire) {
        return fromWireOrNull(wire) != null;
    }

    /**
     * @return the wire representations of every event name, in catalogue order
     */
    public static List<String> wireValues() {
        return Arrays.stream(values()).map(EventName::wire).toList();
    }
}

/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One open wait of a plan (PM-WF-14): an entry of {@code time.now.waits[]}, and, with its first three
 * members alone, the {@code wait} of a row of running work and of the event {@code plan.wait_changed}.
 *
 * @param group      the group whose time the wait counts in, as the runtime wrote it
 * @param reason     the reason of the wait, as the runtime wrote it
 * @param since      when the wait opened
 * @param expected   how long the wait is expected to take, or {@code null} where the runtime does not know
 * @param lastChange when the awaited thing last changed, or {@code null} where the runtime does not know
 * @param subject    what the wait waits for, or {@code null}
 * @param usageLimit the usage limit that holds the role of the awaited model task, or {@code null}
 */
public record OpenWait(String group, String reason, Instant since, @Nullable Duration expected,
                       @Nullable Instant lastChange, @Nullable WaitSubject subject, @Nullable UsageLimit usageLimit) {

    private static final String TYPE = "OpenWait";
    private static final String FIELD_GROUP = "group";
    private static final String FIELD_REASON = "reason";
    private static final String FIELD_SINCE = "since";
    private static final String FIELD_EXPECTED_SECONDS = "expected_seconds";
    private static final String FIELD_LAST_CHANGE = "last_change";
    private static final String FIELD_SUBJECT = "subject";

    /**
     * @throws NullPointerException if the group, the reason or the start is {@code null}
     */
    public OpenWait {
        Objects.requireNonNull(group, FIELD_GROUP);
        Objects.requireNonNull(reason, FIELD_REASON);
        Objects.requireNonNull(since, FIELD_SINCE);
    }

    /**
     * The short form of a row: the group, the reason and the start.
     *
     * @param group  the group
     * @param reason the reason
     * @param since  when the wait opened
     */
    public OpenWait(String group, String reason, Instant since) {
        this(group, reason, since, null, null, null, null);
    }

    /**
     * @return the group, or {@code null} for a group {@link TimeGroup} does not know
     */
    public @Nullable TimeGroup knownGroup() {
        return TimeGroup.of(group);
    }

    /**
     * @return the reason, or {@code null} for a reason {@link WaitReason} does not know
     */
    public @Nullable WaitReason knownReason() {
        return WaitReason.of(reason);
    }

    /**
     * @return the short form of this wait, as a row and the event {@code plan.wait_changed} carry it
     */
    public OpenWait shortForm() {
        return new OpenWait(group, reason, since);
    }

    /**
     * @return the wait as a JSON object; an absent member is left out
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_GROUP, group);
        map.put(FIELD_REASON, reason);
        map.put(FIELD_SINCE, since.toString());
        if (expected != null) {
            map.put(FIELD_EXPECTED_SECONDS, TimeJson.write(expected));
        }
        if (lastChange != null) {
            map.put(FIELD_LAST_CHANGE, lastChange.toString());
        }
        if (subject != null) {
            map.put(FIELD_SUBJECT, subject.toMap());
        }
        if (usageLimit != null) {
            map.put(UsageLimit.MEMBER, usageLimit.toMap());
        }
        return map;
    }

    /**
     * Reads a wait. A group, a reason or a kind of subject this client does not know is kept as text.
     *
     * @param map the JSON object
     * @return the wait
     * @throws IOException if the group, the reason or the start is missing, or a member has another type
     */
    public static OpenWait fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var subject = TimeJson.optionalObject(map, FIELD_SUBJECT, TYPE);
        var limit = TimeJson.optionalObject(map, UsageLimit.MEMBER, TYPE);
        return new OpenWait(TimeJson.text(map, FIELD_GROUP, TYPE), TimeJson.text(map, FIELD_REASON, TYPE),
                TimeJson.instant(map, FIELD_SINCE, TYPE), TimeJson.optionalSeconds(map, FIELD_EXPECTED_SECONDS, TYPE),
                TimeJson.optionalInstant(map, FIELD_LAST_CHANGE, TYPE),
                subject != null ? WaitSubject.fromMap(subject) : null,
                limit != null ? UsageLimit.fromMap(limit) : null);
    }
}

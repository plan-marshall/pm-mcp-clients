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

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.PlanWaitChangedEvent;

/**
 * What the plans of a scenario's state wait for, as the rows of its project details say: a row that
 * carries {@code state_entered_at} names the plan's first open {@code wait}, or none, and says
 * {@code unmeasured} where the plan waits for something no writer recorded. No act moves these rows, so
 * what a plan waits for changes where the mock enters another state, and a difference in either member
 * is what {@code plan.wait_changed} announces. The loader reads the same rows, so a row the event could not
 * carry fails the load and never a change of the state.
 */
@UtilityClass
public class PlanWaits {

    /**
     * @param projects the project details a state serves
     * @return per plan what the event says of its wait, in the order of the rows; a plan whose row
     *         names no {@code state_entered_at} is left out
     * @throws java.time.format.DateTimeParseException if a row's {@code state_entered_at} is no instant
     */
    public static Map<String, PlanWaitChangedEvent> of(Collection<RouteDefinition> projects) {
        var waits = new LinkedHashMap<String, PlanWaitChangedEvent>();
        for (var project : projects) {
            var detail = JsonTree.asObject(project.representation());
            collect(detail, waits);
            rowsOf(detail, "epics").forEach(epic -> collect(epic, waits));
        }
        return waits;
    }

    /**
     * @param before the waits of the state that is left
     * @param after  the waits of the state that is entered
     * @return the event of every plan both states list and whose wait or {@code unmeasured} differs; a
     *         plan only one of them lists started or ended, which other events announce
     */
    public static List<PlanWaitChangedEvent> changed(Map<String, PlanWaitChangedEvent> before,
            Map<String, PlanWaitChangedEvent> after) {
        return after.values().stream().filter(now -> {
            var earlier = before.get(now.planId());
            return earlier != null && (!Objects.equals(earlier.openWait(), now.openWait())
                    || earlier.unmeasured() != now.unmeasured());
        }).toList();
    }

    private static void collect(@Nullable Map<String, Object> holder, Map<String, PlanWaitChangedEvent> waits) {
        for (var row : rowsOf(holder, "plans")) {
            var planId = JsonTree.string(row, "plan_id");
            var enteredAt = JsonTree.string(row, "state_entered_at");
            if (planId != null && enteredAt != null) {
                waits.put(planId, new PlanWaitChangedEvent(planId, Instant.parse(enteredAt),
                        JsonTree.object(row, "wait"), Boolean.TRUE.equals(row.get("unmeasured"))));
            }
        }
    }

    private static List<Map<String, Object>> rowsOf(@Nullable Map<String, Object> holder, String member) {
        var rows = holder == null ? null : JsonTree.asArray(holder.get(member));
        return rows == null ? List.of() : rows.stream().map(JsonTree::asObject).filter(Objects::nonNull).toList();
    }
}

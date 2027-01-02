/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.util.LinkedHashMap;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ProcessTree;

/**
 * The one path of a plan and of everything opened below it: project, epic, plan by its title, and the part
 * shown ({@code 16-plan-view.adoc#full-screen-tree}).
 */
@UtilityClass
public class PlanPath {

    /**
     * @param tree   the plan's process, which names its project and its epic
     * @param locale the interface locale
     * @param part   what of the plan is shown, or {@code null} for the plan itself
     * @return the path
     */
    public static String of(ProcessTree tree, String locale, @Nullable String part) {
        var plan = PlanViewFormatting.planLabel(tree.title(), tree.planId(), false);
        var params = new LinkedHashMap<String, Object>();
        params.put("project", PlanViewFormatting.clean(tree.project().displayName()));
        params.put("plan", plan);
        params.put("node", part == null ? "" : part);
        if (tree.epic() != null) {
            params.put("epic", PlanViewFormatting.clean(tree.epic().title()));
        }
        var key = tree.epic() == null ? "operator.plan.header.node" : "operator.plan.header.node_epic";
        var path = MessageCatalogue.format(locale, key, params);
        return part == null ? path.substring(0, path.length() - PlanViewFormatting.PATH_SEPARATOR.length()) : path;
    }
}

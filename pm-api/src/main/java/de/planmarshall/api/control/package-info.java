/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
/**
 * Data contracts, enumerations, and events for Controlling Work (UC-CTL-1..5, UC-STA-6, UC-PLN-5):
 * the actions of a plan and an epic per state, a plan's settings and their revision guard, the
 * holds that stop a plan, an epic, or a landing with the acts that resolve them, the epic as a
 * resource with its tokens, the decomposition draft and its checks, the chat with the planning
 * role, the findings review, and the archive check.
 */
@NullMarked
package de.planmarshall.api.control;

import org.jspecify.annotations.NullMarked;

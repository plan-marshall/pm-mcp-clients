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
 * Where the time of a plan went: the object {@code time} of a plan's resource, of its completion report
 * and of an epic, and the short form a row of running work carries ({@code state_entered_at} and
 * {@code wait}). The runtime computes every figure on read; a client reads them here and never adds up
 * one of its own (PM-WF-14, PM-ARCH-11).
 */
@NullMarked
package de.planmarshall.api.time;

import org.jspecify.annotations.NullMarked;

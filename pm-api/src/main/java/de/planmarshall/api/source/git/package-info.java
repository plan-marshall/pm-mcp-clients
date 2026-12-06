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
 * Data contracts of the git plan sources: the observation and screening of a pull request, its
 * adoption in the {@code adopt} lane, the preview of the checkout's local changes, and their
 * capture in the {@code land} lane (UC-STA-7, UC-STA-9).
 */
@NullMarked
package de.planmarshall.api.source.git;

import org.jspecify.annotations.NullMarked;

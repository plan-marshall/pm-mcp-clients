/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

/**
 * The mock was asked to send an event the catalogue does not have: a name that is no member of it, or a
 * payload member the catalogue does not give that event
 * ({@code doc/specification/runtime-model/06-event-catalogue.adoc}). The mock refuses it where it would
 * send it, so no client is ever written against an event the runtime does not send.
 */
public final class EventOutsideCatalogueException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message what was refused: the event's name and the name or the members outside the catalogue
     */
    public EventOutsideCatalogueException(String message) {
        super(message);
    }
}

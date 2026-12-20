/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.io.Serial;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Thrown when an operator command fails the operator gate checks: no attached interactive
 * terminal, or a coding-agent environment signal was detected.
 */
public final class OperatorSecurityException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int exitCode;
    private final @Nullable String refusalKey;
    private final transient Map<String, Object> refusalParams;

    /**
     * @param message diagnostic message
     */
    public OperatorSecurityException(String message) {
        this(message, OperatorGate.EXIT_OPERATOR_CHECKS, null, Map.of());
    }

    /**
     * @param message  diagnostic message
     * @param exitCode process exit code to return
     */
    public OperatorSecurityException(String message, int exitCode) {
        this(message, exitCode, null, Map.of());
    }

    /**
     * @param message       diagnostic message
     * @param exitCode      process exit code to return
     * @param refusalKey    the catalogue key prefix of the refusal's three texts, or {@code null}
     * @param refusalParams the arguments of the three texts
     */
    public OperatorSecurityException(String message, int exitCode, @Nullable String refusalKey,
                        Map<String, ?> refusalParams) {
        super(message);
        this.exitCode = exitCode;
        this.refusalKey = refusalKey;
        var params = new LinkedHashMap<String, Object>();
        refusalParams.forEach(params::put);
        this.refusalParams = Map.copyOf(params);
    }

    /**
     * @return the catalogue key prefix of the refusal's three texts, or {@code null}
     */
    public @Nullable String refusalKey() {
        return refusalKey;
    }

    /**
     * @return the arguments of the refusal's three texts
     */
    public Map<String, Object> refusalParams() {
        return refusalParams;
    }

    /**
     * @return the exit code
     */
    public int exitCode() {
        return exitCode;
    }
}

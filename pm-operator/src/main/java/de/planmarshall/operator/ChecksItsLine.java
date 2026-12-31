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

/**
 * A verb that refuses what its own line shows beyond what the parser refuses: options that exclude each
 * other, a wrong count of arguments, a value of the wrong form. The verb calls the check itself before it
 * checks the operator, and the program calls it before the project or the plan the line leaves open is
 * asked for or read ({@link PmOperator#refuseBeforeSelection}), so a wrong line is a usage error in both.
 */
interface ChecksItsLine {

    /**
     * Refuses a wrong line; a line the verb takes passes. It reads the options alone, never the runtime,
     * and takes a project or a plan as named also where its value is still the question.
     *
     * @throws picocli.CommandLine.ParameterException the usage error of the line
     */
    void refuseTheLine();
}

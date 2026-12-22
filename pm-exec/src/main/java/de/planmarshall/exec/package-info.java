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
 * The job launcher {@code pm-exec}: a tiny native binary the runtime starts every job through
 * (pm-mcp-core/doc/specification/job-runtime/01-pipeline-and-subprocesses.adoc, Process-Group Creation via the
 * {@code pm-exec} Launcher; PM-SEC-5, PM-TECH-4).
 * <p>
 * The launcher places itself into its own process group ({@code setpgid(0, 0)}), confines itself on
 * Linux ({@code PR_SET_NO_NEW_PRIVS} and a Landlock ruleset, pm-mcp-core/doc/specification/job-runtime/
 * 02-confinement-and-environment.adoc) and replaces itself with the verified job executable through
 * {@code execve}. All native calls go through the Foreign Function &amp; Memory API.
 *
 * <h2>Argument vector</h2>
 *
 * <pre>
 * pm-exec --probe
 * pm-exec --self-check [--listed-read] [--write &lt;path&gt;]... [--read &lt;path&gt;]... [--read-only &lt;path&gt;]... [--socket &lt;path&gt;]... [--deny-read &lt;path&gt;]...
 * pm-exec [--listed-read] [--write &lt;path&gt;]... [--read &lt;path&gt;]... [--read-only &lt;path&gt;]... [--socket &lt;path&gt;]... [--deny-read &lt;path&gt;]... -- &lt;program&gt; [&lt;arg&gt;...]
 * </pre>
 * <ul>
 * <li>{@code --probe} prints one JSON object to {@code stdout},
 * {@code {"os":"linux|macos","landlock_abi":<n>,"no_new_privs":<b>,"confinement":"<c>"}}, and exits
 * {@code 0}; {@code landlock_abi} is {@code 0} where Landlock is unavailable. The confinement
 * states follow the ABI floor: ABI 0 and ABI 1 {@code unavailable}, ABI 2 {@code partial(abi=2)},
 * ABI 3 and above {@code confined}.</li>
 * <li>{@code --self-check} runs the confinement checks under the confinement options supplied
 * before {@code --} and prints exactly one JSON line to {@code stdout}:
 * {@code {"pm_exec":"self_check","checks":{"filesystem":"<outcome>","egress":"<outcome>",
 * "resolver":"<outcome>","seccomp":"<outcome>","signal":"<outcome>"}}}, where an outcome is
 * {@code enforced}, {@code not_refusing}, {@code control_failed} or {@code not_applicable}, the four
 * values the runtime reads. It writes a probe inside the write set and one outside it, establishes
 * before the confinement that the outside probe is writable and the outside directory readable
 * ({@code control_failed} when it cannot, never {@code enforced}), and checks both the write and
 * the read pair after the confinement: {@code enforced} when the outside write and read are refused
 * and the inside write and read succeed, {@code not_refusing} when an outside act succeeds,
 * {@code control_failed} when an inside act fails and {@code not_applicable} without a Landlock
 * ruleset. The checks for the
 * mechanisms the launcher does not yet install report {@code not_applicable}. The run exits
 * {@code 0} after writing the line; only a usage or setup failure exits non-zero. A launch
 * argument after {@code --} is refused beside {@code --self-check}, while the confinement
 * options before {@code --} are accepted.</li>
 * <li>{@code --read-only} names a path in the read set that must not overlap a write grant (a
 * conflicting write set is refused); {@code --listed-read} makes the read set the listed
 * {@code --read} paths only; {@code --socket} is currently accepted as an alias of {@code --read}
 * until the separate socket list exists.</li>
 * <li>{@code --write} adds a path to the Landlock write set (all rights the applied ABI handles).</li>
 * <li>{@code --read} adds a path to the read set beyond the enumerated one: the job-private directory
 * of a worker below {@code <PM_MCP_BASE>/run/jobs/}, or the runtime socket {@code <PM_MCP_BASE>/run/runtime.sock}
 * of a job relay. From Landlock ABI 9 the read set also governs {@code connect(2)} to pathname Unix sockets
 * ({@code LANDLOCK_ACCESS_FS_RESOLVE_UNIX}): a socket outside the read and write sets is unreachable, so the
 * runtime socket needs its own {@code --read} rule. Below ABI 9 every pathname socket stays reachable.
 * A {@code --read} or {@code --write} rule that would reopen a denied path other than {@code <PM_MCP_BASE>}
 * is withheld, since Landlock combines grants: the job-private directory and the daemon store below the base
 * stay the only explicit exceptions.</li>
 * <li>{@code --deny-read} names a path kept out of the read set; it is repeatable. The runtime passes
 * {@code <PM_MCP_BASE>} first and then, without the container-engine opt-in, the session-bus socket
 * ({@code /run/user/<uid>/bus}) and the container engine's sockets ({@code /var/run/docker.sock},
 * {@code /run/docker.sock}, {@code $XDG_RUNTIME_DIR/docker.sock}, and the path of a {@code unix:}
 * {@code DOCKER_HOST}). The read set is everything except them, built by enumerating the siblings of
 * every denied path ({@link de.planmarshall.exec.ReadSet}). At least one is mandatory on Linux unless
 * {@code --listed-read} is given; {@code --listed-read} makes the read set the listed
 * {@code --read} paths only and forbids {@code --deny-read}. A launcher older than the repeatable
 * flag refuses a second {@code --deny-read}, so the runtime and this binary ship as one release.</li>
 * <li>{@code --} ends the options; the next argument is the absolute path of the program, never
 * searched in {@code PATH}, and the rest is its argument vector.</li>
 * </ul>
 * Every path is absolute. The environment of {@code pm-exec} is passed to the program unchanged: the
 * runtime builds it, the launcher adds nothing.
 *
 * <h2>Launch report</h2>
 * Before {@code execve} the launcher writes exactly one JSON line to {@code stderr}:
 * {@code {"pm_exec":"launched","pid":<n>,"process_started_at":"<iso>","confinement":"<c>",
 * "landlock_abi":<n|null>,"no_new_privs":<b>,"seccomp":"<s>","egress":"<e>","git_metadata":"<g>"}},
 * after {@code setpgid}, so {@code pid} is also the process-group id. {@code stderr} rather than an
 * extra descriptor, because {@code ProcessBuilder} hands a child only {@code stdin}, {@code stdout}
 * and {@code stderr}. Every member states what the launcher established: {@code seccomp} is
 * {@code unavailable}, the launcher installing no filter on either platform; {@code egress} and
 * {@code git_metadata} are {@code unenforced}, since the launcher creates no network namespace or
 * other isolation for them.
 * A failure writes one line {@code {"pm_exec":"error","stage":"<s>","errno":<n>,"message":"<m>"}}
 * and exits {@code 64} (usage), {@code 126} (confinement or process group could not be applied; the
 * program is never started unconfined where Landlock is available) or {@code 127} ({@code execve}
 * failed).
 *
 * @since 0.1
 */
package de.planmarshall.exec;

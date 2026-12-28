envelope_version=1
sender_type=orchestrator
sender_id=ui-audit-2026-12-27-web-code
epic=ui-improvements-3
kind=finding
created=2026-12-27T23:43:14Z

# UI audit: web code full, 2026-12-27

Commit: fbf90c2ef (the head of `feature/ui3-1-ui-audit-and-ui-design-skills`, as the trial brief set with `UI_AUDIT_REF`; its client code is `origin/main` at `d0bb044fd`, one web-app commit behind `origin/main`, see the last section)
Counts: 0 blocker, 49 major, 205 minor, 37 polish
Duration: 1 h 02 min (2026-12-27 23:40 to 2026-12-28 00:43)
Looked at: 461 files read in full of 501 production files that exist under `pm-web-app/src` (744 files with the tests): 241 `.svelte`, 99 `.ts`, 113 `.svg` icons, 5 `.css`, 2 `.js`, 1 `.html`; the 461 include the 45 files of `src/test/**` and the 6 of `lib/dev`, which the production rule of the skill counts; the per-file table is `coverage.md`

Verdict: The web client's code holds its hard rules: no `innerHTML` sink, no CommonJS, `svelte/store` as the state model, tokens and layers for nearly every colour, shadow, motion and z-index. Its defects are in behaviour around reads and writes, not in structure: 49 reachable defects stand after the second look, and none is a blocker. The largest group is a failed or stale read that the page tells as a fact ("No activity entries yet", "No aspect is recorded yet", "newer version not checked", "closed", a plan's act bar and list column that never follow the stream). The second group is lost or wrong input and state: the adopt panel can send a pull request that was not the one observed, the designer deletes indented frontmatter lines and displaces the caret on the first keystroke, saving one setup value discards the other drafts, own answers can be sent twice. The third is history and focus: opening a plan from its epic (and the reverse) and opening a start replace the history entry, and focus falls to the page when a column or preview leaves. Three designed parts are simply unbuilt (the harness add form and its *Advanced* entry, the Ready state's acts, the cleanup item as a column) and belong in plans; the first is already known as WR2-014 and WR2-016. The 205 minor findings are mostly patterns counted across files (unkeyed lists, state written in effects, results not announced as status messages, raw inputs and hand-made tags beside the components, weights and sizes beside the tokens, viewport queries inside column parts); most cost nothing today and are best taken with the plan that touches the file. Repair order: C5, C7, C2 and C3 carry 35 of the 49 majors; C10 is cross-cutting and runs last.

## Clusters

### C1 · Shell, navigation, addresses, page templates, the API client and the stores
- Findings: WC-001, WC-002, WC-003, WC-004, WC-005, WC-006, WC-050, WC-051, WC-052, WC-053, WC-054, WC-055, WC-056, WC-057, WC-058, WC-059, WC-060, WC-061, WC-062, WC-063, WC-064, WC-065, WC-066, WC-067, WC-068, WC-069, WC-070, WC-071, WC-072, WC-073, WC-074, WC-075, WC-076, WC-077, WC-078, WC-079, WC-080, WC-081, WC-255, WC-256, WC-257, WC-258, WC-259, WC-260, WC-261, WC-262, WC-263, WC-264
- Files: ~69
- Severities: 6 major, 32 minor, 10 polish; 43 production files named in the evidence

### C2 · The plan view and the work control
- Findings: WC-007, WC-008, WC-009, WC-010, WC-011, WC-012, WC-013, WC-082, WC-083, WC-084, WC-085, WC-086, WC-087, WC-088, WC-089, WC-090, WC-091, WC-092, WC-093, WC-094, WC-095, WC-096, WC-097, WC-098, WC-099, WC-100, WC-101, WC-265, WC-266, WC-267
- Files: ~32
- Severities: 7 major, 20 minor, 3 polish; 20 production files named in the evidence

### C3 · Overview, epic, decomposition, starting work and sources
- Findings: WC-014, WC-015, WC-016, WC-017, WC-018, WC-019, WC-020, WC-102, WC-103, WC-104, WC-105, WC-106, WC-107, WC-108, WC-109, WC-110, WC-111, WC-112, WC-113, WC-114, WC-115, WC-116, WC-117, WC-118, WC-119, WC-120, WC-121, WC-122, WC-123, WC-124, WC-125, WC-126, WC-127, WC-128, WC-129, WC-130, WC-131, WC-268, WC-269, WC-270, WC-271, WC-272
- Files: ~61
- Severities: 7 major, 30 minor, 5 polish; 38 production files named in the evidence

### C4 · Decisions, reports and the completion report
- Findings: WC-021, WC-132, WC-133, WC-134, WC-135, WC-136, WC-137, WC-138, WC-139, WC-140, WC-141, WC-142, WC-143, WC-273
- Files: ~19
- Severities: 1 major, 12 minor, 1 polish; 12 production files named in the evidence

### C5 · System, cleanup, machine settings, devices and the entry pages
- Findings: WC-022, WC-023, WC-024, WC-025, WC-026, WC-027, WC-028, WC-029, WC-030, WC-031, WC-032, WC-144, WC-145, WC-146, WC-147, WC-148, WC-149, WC-150, WC-151, WC-152, WC-153, WC-154, WC-155, WC-156, WC-157, WC-158, WC-159, WC-160, WC-161, WC-162, WC-163, WC-164, WC-165, WC-166, WC-167, WC-168, WC-169, WC-170, WC-171, WC-274, WC-275, WC-276
- Files: ~43
- Severities: 11 major, 28 minor, 3 polish; 27 production files named in the evidence

### C6 · Onboarding of the machine and of a project
- Findings: WC-033, WC-034, WC-035, WC-036, WC-037, WC-172, WC-173, WC-174, WC-175, WC-176, WC-177, WC-178, WC-179, WC-180, WC-181, WC-182, WC-183, WC-184, WC-185, WC-186, WC-187, WC-188, WC-189, WC-190, WC-191, WC-192, WC-277, WC-278, WC-279
- Files: ~51
- Severities: 5 major, 21 minor, 3 polish; 32 production files named in the evidence

### C7 · The process designer and the project explorer
- Findings: WC-038, WC-039, WC-040, WC-041, WC-042, WC-043, WC-044, WC-045, WC-046, WC-047, WC-193, WC-194, WC-195, WC-196, WC-197, WC-198, WC-199, WC-200, WC-201, WC-202, WC-203, WC-204, WC-205, WC-206, WC-207, WC-208, WC-209, WC-280, WC-281
- Files: ~19
- Severities: 10 major, 17 minor, 2 polish; 12 production files named in the evidence

### C8 · Chat
- Findings: WC-048, WC-049, WC-210, WC-211, WC-212, WC-213, WC-214, WC-215, WC-216, WC-217, WC-218, WC-219, WC-220, WC-282, WC-283, WC-284
- Files: ~38
- Severities: 2 major, 11 minor, 3 polish; 24 production files named in the evidence

### C9 · The shared components
- Findings: WC-221, WC-222, WC-223, WC-224, WC-225, WC-226, WC-227, WC-228, WC-229, WC-230, WC-231, WC-232, WC-233, WC-234, WC-235, WC-236, WC-237, WC-238, WC-285, WC-286, WC-287
- Files: ~56
- Severities: 0 major, 18 minor, 3 polish; 35 production files named in the evidence

### C10 · Global sheets, tokens and the patterns that cross all style blocks
- Findings: WC-239, WC-240, WC-241, WC-242, WC-243, WC-244, WC-245, WC-246, WC-247, WC-248, WC-249, WC-250, WC-251, WC-252, WC-253, WC-254, WC-288, WC-289, WC-290
- Files: ~83
- Severities: 0 major, 16 minor, 3 polish; 52 production files named in the evidence

Not worth a plan: WC-291.

Already carried elsewhere (each says so in its `Note` line): the decomposition page's event names (staged PLAN-40), the second chat pipeline (parked PLAN-3 of ui-improvements-2), theme and language on the entry pages and in the rail (plan A of ui-improvements-3).

Ten questions for the operator are in the report; the baseline is none (older `UA-`/`WR2-` ids not reconciled).

Report: `.plan/temp/ui-audit/2026-12-27-web-code-full/report.md`, the findings' bodies in `findings.md` beside it (not in git; local to the machine that ran the audit).

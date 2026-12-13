envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:30:41Z

# Candidate lesson: a review subagent running npm at the worktree root left .svelte-kit/generated/ behind

- Component: plan-marshall:phase-6-finalize (review dispatch) / pm-dev-frontend:plan-marshall-plugin (npm invocation scope)
- Suggested classification: ACTIONABLE (bug)

## Observation

A review subagent ran npm from the worktree root instead of through the resolved module build command. That left untracked `.svelte-kit/generated/` files at the root. They polluted the footprint (unresolved paths), and later `worktree-rebase-to` refused with `dirty_worktree`. The session's permission rules stopped the agent from removing them, so the operator had to delete them by hand.

## Corrective action

Review and other read-only subagents must not run npm or build tools directly. They should go through the architecture-resolved, module-scoped command, which runs in the module directory (`pm-web-app`). In addition, `.svelte-kit/` at any level should be gitignored. The footprint/rebase pre-checks could also name generated-artifact directories as a clean-up candidate instead of only reporting dirty.

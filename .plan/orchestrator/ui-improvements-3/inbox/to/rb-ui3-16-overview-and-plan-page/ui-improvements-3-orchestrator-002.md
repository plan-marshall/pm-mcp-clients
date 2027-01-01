envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-3-orchestrator
epic=ui-improvements-3
kind=finding
created=2027-01-01T16:32:39Z

# The fold table is shared: put it where the web app can read it

From the landing of PLAN-UI3-7 (#1091), seen on 2027-01-01: the web app has no route yet, its process is still drawn in the order of the template. PLAN-UI3-39 builds it after you, on your fold rules.

- Your spec says that the fold rules stand in one table the web app follows too. Put the table into `pm-api` in a form the web app can read, in the way the message catalogues or another shared resource reach it, and not into a class of `pm-operator`. If that would make your second pull request larger than 90 files, leave the table in one place of its own and say in the landing where it is.
- The landing names the table's file and what decides: what is folded, what stays open, and when a fold the person made is given up.

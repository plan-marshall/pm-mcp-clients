# REQ-8: Contract points PLAN-24, PLAN-31 and PLAN-36 met and could not settle

epic: ui-improvements-2
status: DRAFTED 2026-12-25, NOT filed; it is filed on the operator's word.
origin: `landings/PLAN-24.md` (L1-4), `landings/PLAN-36.md`, `landings/PLAN-31.md`; `owner-register.md`.

Read before drafting: clients `fce67e32`, core `37d5984c`, documentation `d4b5bc9`. Owner of all three: the hub (`doc/input_from_clients.adoc` in `plan-marshall-documentation`), the third together with the daemon's owner.

1. **The routes of the findings review's acts.** The state catalogue names the acts of `review.item` (`keep`, `drop`, `promote`, `edit`, `accept_remaining`, `finish`), and the route table says only "`GET /api/v1/epics/{epic_id}`, its sub-resources, actions, and holds". The terminal sends `POST /epics/{e}/review/{item}/disposition` with `disposition` and `reason`, and an empty body at the end; the web app sends `POST /epics/{e}/review/items/{item}/keep` with `register` and `as`, `…/drop` with `register` and `reason`, and `register` at the end. At most one of them can be right. Asked: the routes and bodies of the six acts, and whether `accept_remaining` is one request or one per item. The clients propose the form of the register's chat: `/epics/{epic_id}/registers/{register}/items/{item_id}/…`.
2. **How a client learns a project's narrowing of the speech methods.** `POST /api/v1/transcriptions` refuses a method the project does not allow, and `GET /api/v1/machine` names the methods of the machine only. A field of a project therefore offers the microphone and learns after the recording that it was not allowed. Asked: which answer names the narrowing, and what a request without `project` is held to.
3. **`detail_link` or `detail`.** Which name the member of a report's detail has on the wire.

## What waits on it

- One route for the review in both clients (point 1); PLAN-39 leaves the routes as they are.
- Hiding the microphone in a field whose project does not allow the method (point 2); PLAN-37 shows the refusal until then.

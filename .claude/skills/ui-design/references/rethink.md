# rethink: the design itself is in question

The agreed design is one candidate, not a limit. **Nothing of `doc/design/` changes before the operator has
chosen**, and "keep what we have" is always one of the candidates, shown with the same care as the others.

**Input: begin with what stays.** After the recorded decisions are read (step 2), write the list to `$OUT/stays.md` and
have the operator confirm it before any direction is drawn (load
`mattpocock-skills:grilling` for the questions): WCAG 2.2 AA; both languages; the truth of every figure; the acts
and the use cases; and the operator's recorded decisions, each named, which they confirm or open one by one. What is
confirmed is a limit for every direction.

**Understand.** The whole client, or the whole of the subject: the newest visual report in `full` if there is one
(else as step 2 of the course says), the steps of its main tasks,
and what the reports and the operator say is wrong at the level of structure, not of single screens.

**Directions.** At least three beside today's, different in idea (what the client is organised around, what the
first screen answers, how one moves), not in colour. **Each is made by a sub-agent of its own that does not see the
others**: give each the same brief (`$OUT/understanding.md`, the list of what stays, the captures, the kit) and a
different starting idea, and nothing of the other directions' output. Each works in a copy of the round of its own
(`$OUT/directions/<letter>/round-1`), checks and looks there, and returns one group of boards and its changes;
the main run joins them into the round's `boards.js` and checks the whole. Each loads
`frontend-design:frontend-design` and runs its two passes in full; the main run loads it for the critique of step 5.

**Round 1: one screen each.** The same key screen in every direction, in its fullest and its empty state, at the client's two sizes
and in both themes or palettes (`SKILL.md`, step 4), with gains, costs and what
breaks. The operator chooses which directions go on (question: which, with a recommendation; today's is a choice).

**Round 2: the chosen ones through five key screens**, at both widths and both themes: the first screen, the place
where something waits for the operator, a list, a detail, and a flow with a decision. Each direction with: what it
gains (in steps and in what is readable at once), what it costs, what it breaks (habits, documents, tests, the
other client), and **a way there in plans**: which steps, in which order, what can ship alone.

**Questions.** After round 1 which directions; after round 2 which direction, or which parts of which.

**Results.** After "decided": the design documents rewritten for the choice, what they replace taken out, and the
plans of the way there. If the choice is "keep what we have", the result says so, with what was learned, and
`doc/design/` stays untouched.

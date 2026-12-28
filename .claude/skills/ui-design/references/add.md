# add: a new feature gets its place

**Input: begin with questions, before any screen.** Load `mattpocock-skills:grilling` and settle, from the documents first
and from the operator for what they do not answer:

1. The use case: which one of the documentation it serves, or that it is new (then it is written there first).
2. Who uses it, when, how often, and coming from where.
3. Its place among the destinations that exist: which of them it could be part of.
4. Its data: what the runtime serves today (read the mock's scenarios and the client API, name the route), and
   what must be asked of the data's owner. A feature whose data nobody serves is designed up to that question and
   no further; the plan for it starts with the question.

**Understand.** The neighbouring views as they are (captures), and how both clients show the same thing (for a call
that names one client, read the other's design document of the subject; capture it only for `both`): a feature
of one client is asked for in the other too, or the difference is stated.

**Alternatives.** At least three beside today, and **one of them adds no new page**: the feature as part of an existing
destination. The others may add a destination, a panel, a step of an existing flow.

**Boards.** In round 2, the chosen place in all its states (empty, loading, one, many, error, refused, what waits for the
operator) and at both widths, in both languages; the way in from where the user comes; and today's neighbouring
view beside it (one neighbouring view already in round 1). Per alternative: steps of the use case, what it adds to the navigation, what it costs to build
(components that exist against new ones; a new component is the operator's decision).

**Questions.** Place first, alone, because the rest depends on it. Then the open choices of the chosen place.

**Rounds.** Round 1 decides the place on one screen per alternative; round 2 carries the chosen place through all
states.

**Results.** After "decided": the feature's section in `doc/design/` of each client it touches, the use case where
it was new, and plans that say which needs an answer about data first.

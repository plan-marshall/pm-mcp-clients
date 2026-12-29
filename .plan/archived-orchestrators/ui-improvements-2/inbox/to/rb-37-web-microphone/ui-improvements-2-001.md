envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2
epic=ui-improvements-2
kind=finding
created=2026-12-25T10:50:43Z

# One sentence of your spec is wrong: a project's narrowing can be read

The spec of PLAN-37 says that no answer of the runtime names a project's narrowing of the speech methods. The specification says otherwise (`plan-marshall-documentation` at `d4b5bc9`, `01-processes-and-transport.adoc`, section `transcriptions`, _Shown to the clients_): `GET /api/v1/machine` names the machine's methods, and the effective configuration, `GET /api/v1/config?project=`, names a project's narrowing (`transcribe.methods`, a subset of the machine's). A request names `project` only where the field belongs to one; without it only the machine's methods count.

What this means for your run:

- Do not write into a document, a comment or the landing report that the narrowing cannot be read. If such a sentence is on your branch, correct it: the runtime names it, and the clients do not read it yet.
- What you build stays right: a refusal `transcription_not_allowed` is shown and the recording is kept.
- Do not add the reading of the narrowing. Hiding the microphone in such a project is Deliverable 7 of PLAN-39, which follows your merge. If you built it already, say so in the landing message.

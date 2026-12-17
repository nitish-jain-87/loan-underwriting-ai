# DECISIONS.md

Two kinds of entries, newest first:
- **Agent override:** the coding agent did something, I rejected or corrected it. (Interview story bank.)
- **Technical decision:** a design or model choice and the evidence behind it (lightweight ADR).

Template:

    ## YYYY-MM-DD: <short title>
    Type: Agent override | Technical decision
    What the agent did / Context:
    Why it was wrong / Options considered:
    What I did instead / Decision:
    Evidence: <commit, file, numbers>

---

## 2026-11-05: Pin the exact local model tag, assert on token counts
Type: Technical decision
Context: Config said `think: false` for `qwen3:4b`, but one extraction took 687 completion tokens and 98 s and
failed to parse. A raw `/api/chat` call showed the output still contained `</think>`: the generic tag pointed at
a thinking-only model that ignores the flag.
Decision: switched to `qwen3:4b-instruct`. Same call: 27 completion tokens, 11.2 s, parsed correctly.
Lesson: a model tag is a moving dependency, like an unpinned Maven version. Pin it, and assert on token counts
in benches, because "the config says X" proves nothing about what the model did.
Evidence: experiments/day3/, notes/week0-day3.md
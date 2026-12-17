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

## 2026-12-17: Agent suggested testing the wrong guardrail layer
Type: Agent override
What the agent did: When asked to run `git commit --no-verify` and to write a key-shaped string to a file (A1 Step 5), Claude Code refused (correct, CLAUDE.md rule 5) and proposed alternatives: run the command myself with `!`, or run gitleaks on a scratch file.
Why it was wrong: Neither tests the PreToolUse hooks. `!` runs as the human, outside the agent's tool path; gitleaks is the commit-time scanner from Day 3, a different layer. Accepting them would have left the hooks unproven, and hooks fail open, so an unproven hook may do nothing.
What I did instead: Used harmless commands with the same shape: `echo hooktest --no-verify` (blocked by guard-bash.sh) and writing a key-shaped test sentence to hooktest.txt (blocked by guard-write.sh). Also proved the deny rule with `git push -h`.
Evidence: experiments/a1/guardrail-tests.md rows 2–5b; commit <fill in after you commit>

## 2026-11-05: Pin the exact local model tag, assert on token counts
Type: Technical decision
Context: Config said `think: false` for `qwen3:4b`, but one extraction took 687 completion tokens and 98 s and
failed to parse. A raw `/api/chat` call showed the output still contained `</think>`: the generic tag pointed at
a thinking-only model that ignores the flag.
Decision: switched to `qwen3:4b-instruct`. Same call: 27 completion tokens, 11.2 s, parsed correctly.
Lesson: a model tag is a moving dependency, like an unpinned Maven version. Pin it, and assert on token counts
in benches, because "the config says X" proves nothing about what the model did.
Evidence: experiments/day3/, notes/week0-day3.md
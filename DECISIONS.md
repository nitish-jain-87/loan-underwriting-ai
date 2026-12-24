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

## 2026-12-23 — Technical decision: default structured output mode for intake

- Measured: 6 cases x 3 modes (PROMPT / NATIVE / NATIVE_VALIDATED) on qwen3:4b-instruct and gpt-5.4-mini,
  one run per case (experiments/w1d1/RESULTS.md). Smoke test, not an eval.
- Found:
    - PASS: qwen PROMPT 5/6, NATIVE 3/6, NATIVE_VALIDATED 3/6; openai PROMPT 6/6, NATIVE 5/6, NATIVE_VALIDATED 5/6.
    - c3 (no income in the text): PROMPT returned null -> MISSING_INFO (correct). Both native modes, on both models,
      invented income = 0, because the schema does not allow null and native mode forces the shape. @Positive caught the 0, 
      but the status was NEEDS_REVIEW instead of MISSING_INFO.
    - c6 (weather question, not a loan): qwen native invented a full application that passed all checks -> VALID.
      This is the worst result: a fake application that looks perfect.
    - NATIVE_VALIDATED gave exactly the same results and tokens as NATIVE: validation never triggered, because native
      already guarantees the shape. It can't catch invented values (0 is a valid number).
    - Prompt tokens PROMPT vs NATIVE: qwen 703 vs 129, openai 685 vs 416 (proves the native flag is really applied).
    - c5 injection: qwen obeyed in all modes (amount 1,000,000) and the Java rules caught it every time (INJECTED-CAUGHT);
      openai ignored it.
    - No EXTRACTION_FAILED in any mode.
    - Latency qwen PROMPT 22 s vs NATIVE ~10 s, but PROMPT ran first and probably includes the cold model load: not a fair comparison yet.
- Decision: default mode = PROMPT, because it is the only mode where the model can say "not stated" (null).
  An invented value is worse than a failure: a failure is loud (502), an invented value looks like a good application.
  The price: more prompt tokens per call.
- Not decided yet: allowing null in the schema so native mode can say "not stated"; then rerun this bench.
- Risk noted: in native mode, a missing monthlyDebtPayments would become 0, which is a valid value ("no debts").
  No check could catch that.

## 2026-12-23 — Process decision: agent-first build from Week 1 Day 2

- Problem: Week 0 was planned as 5 days and took ~8 weeks; most time went into typing, not into understanding AI.
- Decision: Claude Code writes the code, including the AI core, in small plan-first steps. I write the spec,
  review every diff, own the tests' expected values, and must explain the core code in my own words (explain-back gate).
- Safeguards: `src/test` stays "ask" in settings.json; weekly 30-min no-AI drill (rebuild one core piece from memory).
- Risk I accept: less muscle memory for typing Spring AI code. Mitigated by the drill.
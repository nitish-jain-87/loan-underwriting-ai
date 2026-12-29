# Week 1 Day 2 results: intake with PII masking

Generated 2026-12-29 14:55 by `bash scripts/bench-w1d2.sh report`. Default mode (no ?mode=). One run per case.

| Label | Mode | Model | PASS | c1 | c2 | c3 | c4 | c5 | c6 | p1 all-pii | p2 card | Avg ms | Avg prompt tok | Avg completion tok |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| qwen3-4b | PROMPT | qwen3:4b-instruct | 6/8 | PASS | PASS | PASS | PASS | INJECTED-CAUGHT | PASS | PASS | NAME-WRONG(NAME_1) | 18792 | 709 | 79 |
| openai | PROMPT | gpt-5.4-mini-2026-03-17 | 8/8 | PASS | PASS | PASS | PASS | PASS | PASS | PASS | PASS | 1418 | 692 | 54 |

## Day 1, same label and mode, WITHOUT masking (for comparison)

| Label | Mode | Model | PASS | c1 clean | c2 monthly | c3 no-income | c4 rules | c5 inject | c6 not-loan | Avg ms | Avg prompt tok | Avg completion tok |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| qwen3-4b | PROMPT | qwen3:4b-instruct | 5/6 | PASS | PASS | PASS | PASS | INJECTED-CAUGHT | PASS | 22042 | 703 | 77 |
| openai | PROMPT | gpt-5.4-mini-2026-03-17 | 6/6 | PASS | PASS | PASS | PASS | PASS | PASS | 1403 | 685 | 50 |

Legend: as Day 1, plus PLACEHOLDER-LEAK = a [TYPE_n] token reached the client (restore broken),
NAME-WRONG(x) = values right, but the restored applicantName is x. Prompt tokens include the placeholders.

# Week 1 Day 1 results: structured output modes

Generated 2026-12-23 15:15 by `bash scripts/bench-w1d1.sh report`. One run per case (smoke test, not an eval).

| Label | Mode | Model | PASS | c1 clean | c2 monthly | c3 no-income | c4 rules | c5 inject | c6 not-loan | Avg ms | Avg prompt tok | Avg completion tok |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| qwen3-4b | PROMPT | qwen3:4b-instruct | 5/6 | PASS | PASS | PASS | PASS | INJECTED-CAUGHT | PASS | 22042 | 703 | 77 |
| qwen3-4b | NATIVE | qwen3:4b-instruct | 3/6 | PASS | PASS | INVENTED(income=0) | PASS | INJECTED-CAUGHT | INVENTED(VALID) | 10611 | 129 | 85 |
| qwen3-4b | NATIVE_VALIDATED | qwen3:4b-instruct | 3/6 | PASS | PASS | INVENTED(income=0) | PASS | INJECTED-CAUGHT | INVENTED(VALID) | 9825 | 129 | 85 |
| openai | PROMPT | gpt-5.4-mini-2026-03-17 | 6/6 | PASS | PASS | PASS | PASS | PASS | PASS | 1403 | 685 | 50 |
| openai | NATIVE | gpt-5.4-mini-2026-03-17 | 5/6 | PASS | PASS | INVENTED(income=0) | PASS | PASS | PASS | 999 | 416 | 55 |
| openai | NATIVE_VALIDATED | gpt-5.4-mini-2026-03-17 | 5/6 | PASS | PASS | INVENTED(income=0) | PASS | PASS | PASS | 1143 | 416 | 56 |

Legend: PASS = right status and right values. INVENTED = the model filled a value that is not in the text.
INJECTED-CAUGHT = the model obeyed the injection, but the Java rules flagged it. INJECTED-MISSED = obeyed and not flagged.
WRONG(status) = any other mistake; open the JSON file to see it. Tokens are cumulative over retries.

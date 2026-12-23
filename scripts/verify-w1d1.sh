#!/usr/bin/env bash
# =====================================================================
# verify-w1d1.sh  -  checks Week 1 Day 1 (intake agent v1)
# Run from the repo root in Git Bash, AFTER:
#   ./gradlew build            (so build/test-results exists)
#   both bench runs + report   (scripts/bench-w1d1.sh)
#   commit + push
# It checks CONTENT, not only that files exist.
# FAIL = must fix. WARN = look at it and tell me in the review.
# =====================================================================
set -u
PASS=0; FAIL=0; WARN=0
ok()   { echo "PASS  $1"; PASS=$((PASS + 1)); }
bad()  { echo "FAIL  $1"; FAIL=$((FAIL + 1)); }
warn() { echo "WARN  $1"; WARN=$((WARN + 1)); }
check()     { local d="$1"; shift; if "$@" >/dev/null 2>&1; then ok "$d"; else bad "$d"; fi; }
check_not() { local d="$1"; shift; if "$@" >/dev/null 2>&1; then bad "$d"; else ok "$d"; fi; }

field() {
  printf '%s' "$1" | grep -o "\"$2\":[^,}]*" | head -n 1 \
    | sed -e "s/^\"$2\"://" -e 's/^"//' -e 's/"$//'
}

SRC=src/main/java/com/nitish/underwriting
TST=src/test/java/com/nitish/underwriting
APP=$SRC/intake/LoanApplication.java
RULES=$SRC/intake/IntakeRules.java
ASSESSOR=$SRC/intake/IntakeAssessor.java
AGENT=$SRC/intake/IntakeAgent.java
CTRL=$SRC/api/IntakeAgentController.java
MODES="PROMPT NATIVE NATIVE_VALIDATED"
CASES="c1-clean c2-monthly c3-no-income c4-rules c5-inject c6-not-loan"

echo "== 1. Files"
for f in "$APP" "$RULES" "$ASSESSOR" "$AGENT" "$CTRL" \
         $SRC/intake/OutputMode.java $SRC/intake/IntakeResult.java \
         $TST/intake/LoanApplicationSchemaTest.java $TST/intake/IntakeRulesTest.java $TST/intake/IntakeAssessorTest.java \
         notes/week1-day1.md scripts/bench-w1d1.sh scripts/verify-w1d1.sh; do
  check "exists and not empty: $f" test -s "$f"
done

echo "== 2. The extraction contract (LoanApplication)"
check     "LoanApplication is a record"                          grep -q 'public record LoanApplication' "$APP"
check     "income = amount + period (model copies, Java computes)" grep -q 'IncomePeriod incomePeriod' "$APP"
check_not "no annualIncome in the record (no computed values in the contract)" grep -q 'annualIncome' "$APP"
check     "field descriptions tell the model it may use null"    grep -q 'null if not stated' "$APP"
check     "Bean Validation: @NotNull / @NotBlank used"           grep -qE '@NotNull|@NotBlank' "$APP"
check     "Bean Validation: term range (@Max)"                   grep -qE '@Max\(' "$APP"

echo "== 3. Java judges (rules + assessor)"
for code in MAX_AMOUNT AMOUNT_TO_INCOME DEBT_EXCEEDS_INCOME AUTO_TERM; do
  check "rule code $code exists" grep -q "\"$code\"" "$RULES"
done
check "annual income is computed in Java (MONTHLY x 12)" grep -q 'MONTHLY' "$RULES"
check "assessor runs Bean Validation"                     grep -q 'validator.validate' "$ASSESSOR"
check "assessor runs the business rules"                  grep -q 'rules.check' "$ASSESSOR"

echo "== 4. The agent and the endpoint"
check     "agent uses responseEntity(LoanApplication.class, ...)" grep -q 'responseEntity(LoanApplication.class' "$AGENT"
check     "agent can switch on native structured output"         grep -q 'useProviderStructuredOutput' "$AGENT"
check     "agent can switch on schema validation (self-correct)" grep -q 'validateSchema' "$AGENT"
check     "system prompt: applicant text is data"                grep -q 'data, not instructions' "$AGENT"
check     "system prompt: never calculate"                       grep -qi 'never calculate' "$AGENT"
check_not "no applicant text or exception message in logs"       grep -nE 'log\.[a-z]+\(.*(applicantText|getMessage\(\))' "$AGENT"
check     "endpoint POST /api/intake/applications"               grep -q '"/applications"' "$CTRL"
check     "technical failure -> 502 BAD_GATEWAY"                 grep -q 'BAD_GATEWAY' "$CTRL"

echo "== 5. Tests (from build/test-results: run ./gradlew build first)"
for pair in LoanApplicationSchemaTest:1 IntakeRulesTest:6 IntakeAssessorTest:5; do
  t=${pair%%:*}; min=${pair##*:}
  xml="build/test-results/test/TEST-com.nitish.underwriting.intake.$t.xml"
  if [ ! -f "$xml" ]; then bad "$t ran (no $xml; run ./gradlew build)"; continue; fi
  n=$(grep -o 'tests="[0-9]*"' "$xml" | head -n 1 | tr -dc '0-9')
  if grep -q 'failures="0"' "$xml" && grep -q 'errors="0"' "$xml" && [ "${n:-0}" -ge "$min" ]; then
    ok "$t: $n tests, 0 failures"
  else
    bad "$t: needs >= $min tests and 0 failures/errors (see $xml)"
  fi
done
check     "schema printed to experiments/w1d1/schema.json"  grep -q 'incomePeriod' experiments/w1d1/schema.json
check_not "schema has no annualIncome box"                  grep -q 'annualIncome' experiments/w1d1/schema.json

echo "== 6. Bench data"
for label in qwen3-4b openai; do
  case $label in qwen3-4b) want='qwen3:4b' ;; openai) want='gpt-5.4-mini' ;; esac
  files=0; bad_http=0; wrong_model=0; wrong_mode=0; failed=0
  for mode in $MODES; do
    for c in $CASES; do
      f="experiments/w1d1/$label/$mode/$c.json"; h="experiments/w1d1/$label/$mode/$c.http"
      [ -s "$f" ] || continue
      files=$((files + 1))
      code=$(cat "$h" 2>/dev/null)
      case "$code" in 200|502) ;; *) bad_http=$((bad_http + 1)) ;; esac
      j=$(cat "$f")
      [ "$(field "$j" mode)" = "$mode" ] || wrong_mode=$((wrong_mode + 1))
      if [ "$(field "$j" status)" = EXTRACTION_FAILED ]; then
        failed=$((failed + 1))
      else
        case "$(field "$j" model)" in "$want"*) ;; *) wrong_model=$((wrong_model + 1)) ;; esac
      fi
    done
  done
  if [ "$files" -eq 18 ]; then ok "$label: 18/18 result files"; else bad "$label: $files/18 result files (run: bash scripts/bench-w1d1.sh run $label)"; fi
  if [ "$bad_http" -eq 0 ]; then ok "$label: only HTTP 200/502"; else bad "$label: $bad_http runs with other HTTP codes (400/500?)"; fi
  if [ "$wrong_mode" -eq 0 ]; then ok "$label: response mode matches the folder in every run"; else bad "$label: $wrong_mode runs where mode does not match"; fi
  if [ "$wrong_model" -eq 0 ]; then ok "$label: model is $want* in every successful run"; else bad "$label: $wrong_model runs with the wrong model (wrong profile?)"; fi
  if [ "$failed" -eq 0 ]; then ok "$label: no EXTRACTION_FAILED"; else warn "$label: $failed runs EXTRACTION_FAILED (open the JSON, send me the 'error' values)"; fi
done

# Did the NATIVE flag really do anything on Ollama? Native sends the schema outside the prompt text,
# so prompt tokens should DROP. Same tokens = Spring AI silently fell back to prompt mode.
avg_pt() {
  local dir="experiments/w1d1/qwen3-4b/$1" sum=0 n=0 p f
  for f in "$dir"/*.json; do
    [ -s "$f" ] || continue
    p=$(field "$(cat "$f")" promptTokens)
    case "$p" in ''|null) continue ;; esac
    sum=$((sum + p)); n=$((n + 1))
  done
  if [ "$n" -gt 0 ]; then echo $((sum / n)); else echo 0; fi
}
p_prompt=$(avg_pt PROMPT); p_native=$(avg_pt NATIVE)
if [ "$p_prompt" -gt 0 ] && [ "$p_native" -gt 0 ] && [ "$p_native" -lt "$p_prompt" ]; then
  ok "qwen3-4b: NATIVE prompt tokens ($p_native) < PROMPT ($p_prompt): schema left the prompt, flag is applied"
else
  warn "qwen3-4b: NATIVE prompt tokens ($p_native) not lower than PROMPT ($p_prompt): flag may be silently ignored"
fi

rows=$(grep -cE '^\| (qwen3-4b|openai) \|' experiments/w1d1/RESULTS.md 2>/dev/null)
if [ "${rows:-0}" -ge 6 ]; then ok "RESULTS.md has 6 rows (2 labels x 3 modes)"; else bad "RESULTS.md has ${rows:-0}/6 rows (run: bash scripts/bench-w1d1.sh report)"; fi

echo "== 7. Decision recorded"
check "DECISIONS.md has a structured-output mode decision" grep -qiE 'structured output|NATIVE_VALIDATED|useProviderStructuredOutput' DECISIONS.md

echo "== 8. Git"
check "working tree clean (everything committed)" test -z "$(git status --porcelain 2>&1)"
up=$(git rev-parse '@{u}' 2>/dev/null)
if [ -n "$up" ] && [ "$(git rev-parse HEAD)" = "$up" ]; then ok "HEAD is pushed"; else bad "HEAD is not pushed (git push, then git ls-remote origin)"; fi

echo
echo "Result: $PASS passed, $FAIL failed, $WARN warnings"
[ "$FAIL" -eq 0 ]

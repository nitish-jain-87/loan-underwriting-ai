#!/usr/bin/env bash
# =====================================================================
# verify-w1d2.sh  -  checks Week 1 Day 2 (PII masking advisor, agent-first)
# Run from the repo root in Git Bash, AFTER:
#   ./gradlew build, both bench runs + report, the log file, explain-back file,
#   commit + push.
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
MASKER=$SRC/privacy/PiiMasker.java
ADVISOR=$SRC/ai/PiiMaskingAdvisor.java
CONFIG=$SRC/ai/AiConfig.java
CASES="c1-clean c2-monthly c3-no-income c4-rules c5-inject c6-not-loan p1-all-pii p2-card"
FAKE_PII='Maria Lopez|Tom Becker|Kevin Wu|Sam Ortiz|Priya Shah|123-45-6789|maria\.lopez@example\.com|312-555-0147|4111 1111 1111 1111'

echo "== 0. Step 0: the new working rules"
check "CLAUDE.md: Claude Code writes the code"           grep -q 'Claude Code writes the code' CLAUDE.md
check "CLAUDE.md: tests/eval labels need Nitish's OK"    grep -qi 'expected values in tests' CLAUDE.md
check "DECISIONS.md: agent-first process decision"       grep -qiE 'agent-first|Claude Code writes' DECISIONS.md

echo "== 1. Files"
for f in "$MASKER" "$ADVISOR" "$CONFIG" \
         $TST/privacy/PiiMaskerTest.java $TST/ai/PiiMaskingWiringTest.java $TST/ai/ChatClientGuardTest.java \
         notes/week1-day2.md scripts/bench-w1d2.sh scripts/verify-w1d2.sh experiments/w1d2/explain-back.md; do
  check "exists and not empty: $f" test -s "$f"
done

echo "== 2. The masker (plain Java)"
for t in EMAIL PHONE SSN CARD NAME; do
  check "masker handles $t" grep -q "$t" "$MASKER"
done
check     "card numbers are checked with Luhn (no masking of random digit runs)" grep -qi 'luhn' "$MASKER"
check     "there is a restore method"                       grep -q 'restore' "$MASKER"
check     "your hand change: DOB detector"                  grep -q 'DOB' "$MASKER"
check_not "masker does not log (it holds the raw PII)"      grep -qE 'log\.[a-z]+\(' "$MASKER"

echo "== 3. The advisor (the one door)"
check     "advisor is a CallAdvisor"                          grep -q 'CallAdvisor' "$ADVISOR"
check     "advisor has an explicit order near HIGHEST_PRECEDENCE" grep -q 'HIGHEST_PRECEDENCE' "$ADVISOR"
check     "advisor calls the chain (nextCall)"               grep -q 'nextCall' "$ADVISOR"
check     "advisor fails closed on streaming"                grep -qE 'adviseStream|StreamAdvisor' "$ADVISOR"
check_not "advisor never logs text (only counts)"            grep -nE 'log\.[a-z]+\(.*(getText|text\(\)|prompt\(\)|originals\b[^.]|\.values\(\))' "$ADVISOR"
check     "AiConfig registers it as a default advisor"       grep -q 'defaultAdvisors' "$CONFIG"
n_builders=$(grep -rlE 'ChatClient\.(builder|create)\(|ChatClient\.Builder' $SRC --include='*.java' | grep -v 'ai/AiConfig.java' | wc -l)
if [ "$n_builders" -eq 0 ]; then ok "no class outside AiConfig builds a ChatClient"; else bad "$n_builders class(es) outside AiConfig build a ChatClient"; fi

echo "== 4. Tests (run ./gradlew build first)"
for pair in privacy.PiiMaskerTest:8 ai.PiiMaskingWiringTest:2 ai.ChatClientGuardTest:1; do
  t=${pair%%:*}; min=${pair##*:}
  xml="build/test-results/test/TEST-com.nitish.underwriting.$t.xml"
  if [ ! -f "$xml" ]; then bad "$t ran (no $xml)"; continue; fi
  n=$(grep -o 'tests="[0-9]*"' "$xml" | head -n 1 | tr -dc '0-9')
  if grep -q 'failures="0"' "$xml" && grep -q 'errors="0"' "$xml" && [ "${n:-0}" -ge "$min" ]; then
    ok "$t: $n tests, 0 failures"
  else
    bad "$t: needs >= $min tests and 0 failures/errors (see $xml)"
  fi
done
check "known gap is documented in a test (name without a cue word)" grep -qi 'known gap' $TST/privacy/PiiMaskerTest.java
for d1 in LoanApplicationSchemaTest IntakeRulesTest IntakeAssessorTest; do
  xml="build/test-results/test/TEST-com.nitish.underwriting.intake.$d1.xml"
  if [ -f "$xml" ] && grep -q 'failures="0"' "$xml" && grep -q 'errors="0"' "$xml"; then ok "Day 1 $d1 still green"; else bad "Day 1 $d1 not green (or not run)"; fi
done

echo "== 5. Bench"
for label in qwen3-4b openai; do
  case $label in qwen3-4b) want='qwen3:4b' ;; openai) want='gpt-5.4-mini' ;; esac
  files=0; bad_http=0; wrong_model=0; leaks=0; no_usage=0; failed=0
  for c in $CASES; do
    f="experiments/w1d2/$label/$c.json"; h="experiments/w1d2/$label/$c.http"
    [ -s "$f" ] || continue
    files=$((files + 1)); j=$(cat "$f")
    case "$(cat "$h" 2>/dev/null)" in 200|502) ;; *) bad_http=$((bad_http + 1)) ;; esac
    printf '%s' "$j" | grep -qE '\[(NAME|EMAIL|PHONE|SSN|CARD|DOB)_[0-9]+\]' && leaks=$((leaks + 1))
    if [ "$(field "$j" status)" = EXTRACTION_FAILED ]; then
      failed=$((failed + 1))
    else
      case "$(field "$j" model)" in "$want"*) ;; *) wrong_model=$((wrong_model + 1)) ;; esac
      case "$(field "$j" promptTokens)" in ''|null) no_usage=$((no_usage + 1)) ;; esac
    fi
  done
  if [ "$files" -eq 8 ]; then ok "$label: 8/8 result files"; else bad "$label: $files/8 result files"; fi
  if [ "$bad_http" -eq 0 ]; then ok "$label: only HTTP 200/502"; else bad "$label: $bad_http runs with other HTTP codes"; fi
  if [ "$wrong_model" -eq 0 ]; then ok "$label: model is $want* in every successful run"; else bad "$label: $wrong_model runs with the wrong model"; fi
  if [ "$leaks" -eq 0 ]; then ok "$label: no [TYPE_n] placeholder reached the client (restore works)"; else bad "$label: $leaks responses contain placeholders (restore broken)"; fi
  if [ "$no_usage" -eq 0 ]; then ok "$label: token usage survived the advisor"; else bad "$label: $no_usage runs lost usage metadata (advisor drops ChatResponse metadata?)"; fi
  if [ "$failed" -eq 0 ]; then ok "$label: no EXTRACTION_FAILED"; else warn "$label: $failed EXTRACTION_FAILED (send me the 'error' values)"; fi
done
rows=$(grep -cE '^\| (qwen3-4b|openai) \|' experiments/w1d2/RESULTS.md 2>/dev/null)
if [ "${rows:-0}" -ge 2 ]; then ok "RESULTS.md has both labels"; else bad "RESULTS.md missing rows (bash scripts/bench-w1d2.sh report)"; fi

echo "== 6. Logs: no PII"
LOG=build/app-w1d2.log
if [ ! -s "$LOG" ]; then
  bad "no $LOG (start the app with --logging.file.name=build/app-w1d2.log)"
else
  check "log is from the bench (has 'intake done' lines)" grep -q 'intake done' "$LOG"
  hits=$(grep -cE "$FAKE_PII" "$LOG")
  if [ "$hits" -eq 0 ]; then ok "no fake PII values in the app log"; else bad "$hits log lines contain fake PII (grep -nE to find them)"; fi
fi

echo "== 7. Explain-back"
EB=experiments/w1d2/explain-back.md
lines=$(grep -c . "$EB" 2>/dev/null)
if [ "${lines:-0}" -ge 15 ]; then ok "explain-back has $lines lines"; else bad "explain-back too short (${lines:-0} lines, need >= 15)"; fi
check "explain-back covers the advisor order"          grep -qi 'order' "$EB"
check "explain-back records what Claude Code corrected" grep -qiE 'wrong|missing|correct' "$EB"
check_not "explain-back has no real-looking PII"        grep -qE '[0-9]{3}-[0-9]{2}-[0-9]{4}' "$EB"

echo "== 8. Git"
check "working tree clean (everything committed)" test -z "$(git status --porcelain 2>&1)"
up=$(git rev-parse '@{u}' 2>/dev/null)
if [ -n "$up" ] && [ "$(git rev-parse HEAD)" = "$up" ]; then ok "HEAD is pushed"; else bad "HEAD is not pushed"; fi

echo
echo "Result: $PASS passed, $FAIL failed, $WARN warnings"
[ "$FAIL" -eq 0 ]

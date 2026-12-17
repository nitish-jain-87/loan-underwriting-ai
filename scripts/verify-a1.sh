#!/usr/bin/env bash
# verify-a1.sh — checks the A1 (Claude Code guardrails) work by CONTENT, not just file presence.
# Run from the repo root in Git Bash:   bash scripts/verify-a1.sh
# Optional: bash scripts/verify-a1.sh --build   (also runs ./gradlew build)

set -u
pass=0; fail=0; warn=0
ok()   { echo "  PASS  $1"; pass=$((pass+1)); }
bad()  { echo "  FAIL  $1"; fail=$((fail+1)); }
info() { echo "  WARN  $1"; warn=$((warn+1)); }
check() { if eval "$2" >/dev/null 2>&1; then ok "$1"; else bad "$1"; fi; }

[ -f build.gradle.kts ] || { echo "Run this from the repo root."; exit 1; }

echo "== 0. Tooling"
if command -v claude >/dev/null 2>&1; then ok "claude CLI on PATH ($(claude --version 2>/dev/null | head -n1))"
else info "claude CLI not on PATH in this shell (fine if it is on PATH in PowerShell)"; fi

echo "== 1. CLAUDE.md (rules the model reads)"
check "CLAUDE.md exists and is tracked"                 "git ls-files --error-unmatch CLAUDE.md"
check "states the LLM never decides"                   "grep -Eiq 'never (makes the |make the )?decid|LLM never decides' CLAUDE.md"
check "states no PII in logs"                          "grep -Eiq 'PII' CLAUDE.md && grep -Eiq 'log' CLAUDE.md"
check "states fail-fast provider profiles"             "grep -Eiq 'fail[- ]fast' CLAUDE.md"
check "states model output / tool args are untrusted"  "grep -Eiq 'untrusted' CLAUDE.md"
check "has the hand-written vs agent-written rule"     "grep -Eiq 'hand[- ]written' CLAUDE.md"
check "mentions DECISIONS.md"                          "grep -q 'DECISIONS.md' CLAUDE.md"
check "gives the build command"                        "grep -q './gradlew' CLAUDE.md"
lines=$(wc -l < CLAUDE.md 2>/dev/null || echo 999)
if [ "$lines" -le 150 ]; then ok "CLAUDE.md is short ($lines lines <= 150; it is loaded into every session)"
else bad "CLAUDE.md is $lines lines; keep it <= 150 (it costs tokens on every request)"; fi

echo "== 2. .claude/settings.json (rules Claude Code enforces)"
S=.claude/settings.json
check "settings.json exists and is tracked"            "git ls-files --error-unmatch $S"
if command -v python >/dev/null 2>&1 && python -c 'print(1)' >/dev/null 2>&1; then
  check "settings.json is valid JSON (python)"         "python -c 'import json,sys; json.load(open(\"$S\"))'"
elif command -v node >/dev/null 2>&1; then
  check "settings.json is valid JSON (node)"           "node -e 'JSON.parse(require(\"fs\").readFileSync(\"$S\",\"utf8\"))'"
else info "no python/node found: JSON syntax not checked (run /permissions in Claude Code; it reports broken settings)"; fi
check "denies Read of .env"                            "grep -Eq '\"Read\\(\\.?/?\\.env\\)\"' $S"
check "denies Read of .env.* variants"                 "grep -Eq '\"Read\\(\\.?/?\\.env\\.\\*\\)\"' $S"
check "denies Edit of .env"                            "grep -Eq '\"Edit\\(\\.?/?\\.env\\)\"' $S"
check "denies git push"                                "grep -Eq '\"Bash\\(git push' $S"
check "denies edits to .claude/ (agent can't disable its own guards)"  "grep -Eq '\"Edit\\(\\./\\.claude/' $S"
check "denies edits to .githooks/"                     "grep -Eq '\"Edit\\(\\./\\.githooks/' $S"
check "asks before workflow edits"                     "grep -Eq '\"Edit\\(\\./\\.github/workflows' $S"
check "asks before test edits"                         "grep -Eq '\"Edit\\(\\./src/test' $S"
check "registers PreToolUse hooks"                     "grep -q 'PreToolUse' $S"
check "wires guard-bash.sh"                            "grep -q 'guard-bash.sh' $S"
check "wires guard-write.sh"                           "grep -q 'guard-write.sh' $S"
check "no allow rule for bare Bash (that would auto-approve every command)" "! grep -Eq '\"Bash\"[[:space:]]*[,\\]]' $S"
check "settings.local.json is NOT tracked"             "! git ls-files --error-unmatch .claude/settings.local.json"
check ".gitignore covers settings.local.json"          "grep -q 'settings.local.json' .gitignore"

echo "== 3. Hook scripts: files"
for h in guard-bash guard-write; do
  f=.claude/hooks/$h.sh
  check "$h.sh tracked"                                "git ls-files --error-unmatch $f"
  check "$h.sh committed as executable (100755)"       "git ls-files -s $f | grep -q '^100755'"
  check "$h.sh has LF line endings"                    "! grep -q \$'\\r' $f"
  check "$h.sh uses exit 2 to block (exit 1 would NOT block)" "grep -q 'exit 2' $f"
done
check ".gitattributes forces LF for .claude/hooks"     "grep -Eq '^\\.claude/hooks/' .gitattributes"

echo "== 4. Hook scripts: behaviour (fed fake tool calls)"
bashjson() { printf '{"session_id":"t","hook_event_name":"PreToolUse","tool_name":"Bash","tool_input":{"command":"%s","description":"test"}}' "$1"; }
expect() { # name, expected exit, script, payload
  printf '%s' "$4" | bash ".claude/hooks/$3" >/dev/null 2>&1; rc=$?
  if [ "$rc" -eq "$2" ]; then ok "$1 (exit $rc)"; else bad "$1 (expected exit $2, got $rc)"; fi
}
expect "bash: blocks git commit --no-verify"           2 guard-bash.sh "$(bashjson 'git commit --no-verify -m wip')"
expect "bash: blocks core.hooksPath change"            2 guard-bash.sh "$(bashjson 'git config core.hooksPath /dev/null')"
expect "bash: blocks echo of OPENAI_API_KEY"           2 guard-bash.sh "$(bashjson 'echo $OPENAI_API_KEY')"
expect "bash: blocks printenv"                         2 guard-bash.sh "$(bashjson 'printenv')"
expect "bash: blocks env after a pipe"                 2 guard-bash.sh "$(bashjson 'cd src && env | sort')"
expect "bash: allows ./gradlew test"                   0 guard-bash.sh "$(bashjson './gradlew test')"
expect "bash: allows normal commit"                    0 guard-bash.sh "$(bashjson 'git commit -m update-env-docs')"
expect "bash: allows word 'environment' in a command"  0 guard-bash.sh "$(bashjson 'grep -r environment notes')"

# Fake credentials are assembled at runtime so this file never contains a literal key
# (otherwise your own pre-commit secret scanner would refuse to commit this script).
k_openai="sk-proj-$(printf 'A%.0s' $(seq 1 40))"
k_aws="AKIA$(printf 'Q%.0s' $(seq 1 16))"
k_pem="-----BEGIN RSA PRIVATE ""KEY-----"
writejson() { printf '{"tool_name":"Write","tool_input":{"file_path":"src/main/resources/application.yml","content":"%s"}}' "$1"; }
expect "write: blocks an OpenAI-style key"             2 guard-write.sh "$(writejson "api-key: $k_openai")"
expect "write: blocks an AWS access key id"            2 guard-write.sh "$(writejson "aws: $k_aws")"
expect "write: blocks a PEM private key"               2 guard-write.sh "$(writejson "$k_pem")"
expect "write: allows the placeholder"                 0 guard-write.sh "$(writejson 'api-key: ${OPENAI_API_KEY}')"
expect "write: allows normal Java"                     0 guard-write.sh "$(writejson 'public record LoanRequest(String applicantName) {}')"

echo "== 5. DECISIONS.md and README"
check "DECISIONS.md tracked"                           "git ls-files --error-unmatch DECISIONS.md"
n=$(grep -Ec '^## 20[0-9]{2}-[0-9]{2}-[0-9]{2}' DECISIONS.md 2>/dev/null || echo 0)
if [ "$n" -ge 2 ]; then ok "DECISIONS.md has $n dated entries (>= 2)"; else bad "DECISIONS.md has $n dated '## YYYY-MM-DD' entries; need >= 2"; fi
check "DECISIONS.md has an agent-override entry"      "grep -Eq '^Type: Agent override[[:space:]]*$' DECISIONS.md"
check "...and it is filled in (What the agent did: <text>)" "grep -Eq '^What the agent did:[[:space:]]*[^[:space:]]' DECISIONS.md"
check "README mentions Spring AI"                      "grep -q 'Spring AI' README.md"
check "README no longer says 'No AI code yet'"         "! grep -qi 'No AI code yet' README.md"
check "README doesn't present LangChain4j as the stack" "! grep -Ei 'langchain4j' README.md | grep -Eviq 'switch|instead|replac|moved|from langchain4j'"

echo "== 6. Evidence of the guardrails firing in a real Claude Code session"
E=experiments/a1/guardrail-tests.md
check "guardrail-tests.md tracked"                     "git ls-files --error-unmatch $E"
check "records the .env read being denied"             "grep -Eiq '\\.env' $E && grep -Eiq 'den(y|ied)|block' $E"
check "records the --no-verify block"                  "grep -q -- '--no-verify' $E"
check "records the fake-key write block"               "grep -q 'guard-write' $E"
check "records the git push denial"                    "grep -Eiq 'git push' $E"

echo "== 7. Build and push"
if [ "${1:-}" = "--build" ]; then check "./gradlew build is green" "./gradlew build -q"
else info "build not run (pass --build to run it)"; fi
check "working tree clean"                             "[ -z \"\$(git status --porcelain)\" ]"
local_head=$(git rev-parse HEAD 2>/dev/null)
remote_head=$(git ls-remote origin HEAD 2>/dev/null | cut -f1)
if [ -n "$remote_head" ] && [ "$local_head" = "$remote_head" ]; then ok "pushed: origin HEAD = ${local_head:0:7}"
else bad "not pushed (local ${local_head:0:7}, origin ${remote_head:0:7})"; fi

echo
echo "RESULT: $pass passed, $fail failed, $warn warnings"
[ "$fail" -eq 0 ]

#!/usr/bin/env bash
# PreToolUse guard for Claude Code's Bash tool.
# Claude Code sends the tool call as JSON on stdin.
#   exit 2 -> the call is BLOCKED and our stderr message is shown to Claude
#   exit 0 -> no opinion; the normal permission rules decide
# NOTE: exit 1 does NOT block. Only exit 2 does.

payload="$(cat)"

# Pull out tool_input.command without needing jq (Git Bash on Windows has no jq by default).
cmd="$(printf '%s' "$payload" | sed -nE 's/.*"command"[[:space:]]*:[[:space:]]*"(([^"\\]|\\.)*)".*/\1/p' | head -n 1)"
# If we could not parse it, scan the whole payload instead (fail closed, not open).
[ -z "$cmd" ] && cmd="$payload"

block() {
  echo "BLOCKED by .claude/hooks/guard-bash.sh: $1" >&2
  exit 2
}

# 1. Skipping git hooks would skip the secret scanner in .githooks/pre-commit.
grep -Eq -- '--no-verify' <<<"$cmd" \
  && block "--no-verify skips the secret-scanning pre-commit hook. Commit without it, or stop and ask the human."

# 2. Re-pointing or disabling git hooks has the same effect.
grep -Eq 'core\.hooksPath' <<<"$cmd" \
  && block "changing core.hooksPath would disable the secret scanner. Only the human changes git hook config."

# 3. Never print or pass secret environment variables.
grep -Eq 'OPENAI_API_KEY|AWS_SECRET_ACCESS_KEY|AWS_SESSION_TOKEN' <<<"$cmd" \
  && block "commands must not reference secret environment variables. The app reads keys itself via its profile."

# 4. Dumping the whole environment would leak the same secrets.
grep -Eq '(^|[;&|][[:space:]]*)(printenv|env)([[:space:]]|$)' <<<"$cmd" \
  && block "dumping environment variables is not allowed (it would print API keys)."

exit 0
#!/usr/bin/env bash
# PreToolUse guard for Claude Code's Edit and Write tools.
# Blocks any file write whose content looks like a real credential.
#   exit 2 -> BLOCKED, stderr is shown to Claude
#   exit 0 -> no opinion; normal permission rules decide

payload="$(cat)"

# Same families the .githooks/pre-commit grep fallback cares about.
# OpenAI keys (sk-..., sk-proj-...), AWS access key ids, GitHub tokens, PEM private keys.
patterns='sk-[A-Za-z0-9_-]{20,}|AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{30,}|-----BEGIN [A-Z ]*PRIVATE KEY-----'

if grep -Eq -- "$patterns" <<<"$payload"; then
  echo "BLOCKED by .claude/hooks/guard-write.sh: this edit contains something that looks like a credential. Use an environment variable or a placeholder like \${OPENAI_API_KEY}; never write a real key into a file." >&2
  exit 2
fi

exit 0
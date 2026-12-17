# Week 0 · Day 5 · A1: Using Claude Code safely on your repo

**Time:** about 3.5 hours (the reading part is longer now, because every step is explained).

**How to read this lesson.** Every step has the same parts:
- **In simple words:** the idea, explained like to a child, with an everyday example.
- **A bit more technical:** the same idea with the real technical words (you need these for interviews).
- **Why we do it this way / benefits:** what we gain, and what goes wrong if we skip it.
- **The code:** with an explanation before it, and for scripts, a line-by-line explanation after it.

**What you will have at the end:**
- `CLAUDE.md`: rules the AI reads,
- `.claude/settings.json`: rules Claude Code forces,
- two small check scripts (hooks),
- `DECISIONS.md`: your log of AI mistakes and your decisions,
- a new README,
- proof that every safety rule really stopped the AI.

Everything is pushed to GitHub.

---

## The big picture first (read this before anything else)

### In simple words

Imagine you hire a new helper for your house. The helper is fast and smart, and can open any door,
use any tool, and use your phone. That is very useful. But you would not give a new helper all your keys
on the first day without some rules.

So you do three things:
1. You give the helper **a list of house rules** on paper ("don't open the safe", "don't use my phone").
   A good helper reads it and follows it. But the paper cannot *stop* anyone. It is only a list.
2. You **lock some doors** (the safe, the drawer with money). Now it doesn't matter if the helper forgets
   the rules. The door is locked.
3. You put **a guard at the front door** who checks every bag that goes out. The guard can look *inside*
   the bag ("is there money in here?"). A lock cannot do that.

Today you do the same thing for Claude Code (the AI helper that works in your repo):
1. The list of rules on paper = **`CLAUDE.md`** (Step 1).
2. The locked doors = **permissions** in `.claude/settings.json` (Step 2).
3. The guard who checks inside the bag = **hooks** (Step 3).

Then you **test** the locks and the guard (Step 5), because a lock you never tested might not work.

### A bit more technical

Claude Code is an **agent** (an AI that does not only answer, but also takes actions in a loop).
It can read files, edit files and run shell commands on your laptop. Each action is a **tool call**
(one request from the AI to use one tool, for example "run this command").

The three levels of control:

| Level | File | Who makes sure it is followed | Java comparison | Can the AI ignore it? |
|---|---|---|---|---|
| Instructions | `CLAUDE.md` | The model, by reading it | A team wiki page / Javadoc | **Yes.** It is only text. |
| Permissions | `.claude/settings.json` → `permissions` | Claude Code itself, before the action runs | Spring Security rules | No, for actions that match the rule |
| Hooks | `.claude/settings.json` → `hooks` + your scripts | Your own script, run by Claude Code before the action runs | A servlet `Filter` / AOP `@Around` that can stop the call | No, *if* the hook really runs |
| Git hook (you have it from Day 3) | `.githooks/pre-commit` | git, when you commit | A database constraint: the last check | Only with `--no-verify` or by changing `core.hooksPath`. That's why we block those two today. |

The program around the model that really runs the tools is called the **harness** (here: the Claude Code
program on your laptop). The model only *asks* "please run `git push`". The harness *does* it, or refuses.
Permissions and hooks live in the harness. That is why the model cannot talk its way past them.

### Why we do it this way / benefits

- **Why not only `CLAUDE.md`?** Because the AI can ignore it, forget it in a long session, or be tricked by
  **prompt injection** (hidden text in a file that gives the AI new orders; you saw this on Day 3, input 5).
- **Why not only permissions?** Because they only look at names and paths. They cannot look *inside*
  ("does this file contain an API key?").
- **Why not only hooks?** Because a hook is your own script, and scripts can have bugs.
- **Many layers together:** if one layer fails, the next one catches it. This is called **defense in depth**
  (many layers of protection, so one broken layer is not a disaster).
- **Benefit for your career:** interviewers now ask "How do you use AI coding tools safely on a project
  with private data?" After today you have a real answer, with proof in your repo.

---

## Words used in this lesson

Read this list once. Each word is also explained in brackets the first time it appears.

**AI words**

| Word | Simple meaning |
|---|---|
| **agent** | An AI that also takes actions (reads files, runs commands) in a loop until the job is done. |
| **tool / tool call** | One action the agent can use / one request from the AI to use it. |
| **harness** | The program around the AI model that actually runs the tools. Here: Claude Code. |
| **guardrail** | A safety limit. Like the metal rail on a road that stops a car from falling off. |
| **prompt injection** | Hidden text in input that tries to give the AI new orders. |
| **eval** (evaluation) | A repeatable test that gives the AI a score. |
| **override** | You reject or correct what the AI did and do something else. |
| **plumbing** | Supporting code that is not the main logic: README, Docker Compose, CI files, test setup. |

**Security words**

| Word | Simple meaning |
|---|---|
| **secret / credential** | A password or key (like your OpenAI API key) that must never be shown. |
| **leak** | A secret ends up where it should not be (a log, a file, GitHub). |
| **enforce** | Force a rule to be followed, so it cannot be skipped. |
| **deny / ask / allow** | Block it / ask me first / let it run without asking. |
| **egress** | Data leaving your machine to the outside (for example with `curl`). |
| **boundary** | A hard wall that cannot be crossed. |
| **fail open / fail closed** | When a check breaks: *fail open* = everything is let through (dangerous). *Fail closed* = everything is blocked (safe, but annoying). |
| **trust root** | The base that everything else depends on. If it is wrong, nothing else can be trusted. |
| **evidence** | Proof, for example a table of what happened. |

**Shell and script words** (you need these for Step 3)

| Word | Simple meaning |
|---|---|
| **shell / bash** | The program where you type commands (Git Bash on your laptop). `bash` is the name of the most common one. |
| **script** | A text file with shell commands, run one after another. Like a Java `main` method, but for commands. |
| **hook** | A small script that a program runs automatically at a certain moment. Git has hooks (before a commit). Claude Code has hooks (before each action). |
| **stdin** (standard input) | The "input pipe" of a program. Data you send *into* it. Like `System.in` in Java. |
| **stdout** (standard output) | The normal "output pipe". Like `System.out`. |
| **stderr** (standard error) | The "error output pipe". Like `System.err`. |
| **exit code** | A number a program returns when it ends. `0` = "all OK". Anything else = "something is wrong". Like `System.exit(2)` in Java. |
| **pipe** `\|` | Sends the output of one command into the input of the next command. `a \| b` = "give a's output to b". |
| **JSON** | The text format `{"key":"value"}` you know from REST APIs. |
| **payload** | The data that is sent. Here: the JSON that Claude Code gives to your hook. |
| **jq** | A command-line tool that reads JSON, like Jackson's `ObjectMapper` but for the shell. **We do not use it**, because Git Bash on Windows does not include it. |
| **grep** | A command that searches text for a pattern and says "found" or "not found". Like `String.contains()`, but with patterns. |
| **sed** | A command that finds text and replaces or cuts out parts of it. Like `String.replaceAll()`. |
| **regex** (regular expression) | A pattern for text. You already know it from Java: `Pattern.compile("APP-\\d{4}")` on Day 4. Same idea. |
| **CRLF / LF** | Invisible characters at the end of each line. Windows uses two (CRLF = `\r\n`), Linux uses one (LF = `\n`). Bash breaks on the Windows kind. |
| **chmod +x** | Marks a file as "allowed to run as a program" (executable). |

---

## Warm-up questions (Day 4). Answer from memory. Answers are at the end.

1. Why do we not trust tool arguments, even though *our* system prompt told the model how to call the tool?
2. Why did we add chat memory inside `AssistantService` for each request, and not as a default on the shared `ChatClient` bean?
3. The `score` case used about 2x the prompt tokens of `notool`. What is "cumulative usage" (usage added up over all steps), and why does it matter for cost?
4. qwen3:4b-instruct failed the `inject` case, but it never said 800. How did it fail, and why is that still a failure?

---

## Part 1: Concepts

### 1.1 What Claude Code is

**In simple words:** on Day 4 you gave the AI one small "phone" (a tool) to call the credit bureau.
Claude Code is the same idea, but the AI gets the keys to your whole computer: your files and your terminal.
More power means more things can go wrong.

**A bit more technical:** Claude Code is an agent loop in your terminal:
1. You give a request.
2. The model chooses a tool (Read, Edit, Write, Bash, Grep...).
3. Claude Code runs that tool on your laptop.
4. The result goes back to the model.
5. Repeat until the job is done.

You built a small version on Day 4: `ToolCallingAdvisor` ran your `@Tool` methods in a loop, with a call limit.

**Why this matters:** on Day 4, the worst a bad tool call could do was look up a fake credit score.
Here, a bad tool call could read your `.env` file, print your OpenAI key, or commit the key and push it to a
public GitHub repo. And the AI reads files while it works, so a file with prompt injection can give it bad orders.

### 1.2 Permissions: deny → ask → allow

**In simple words:** permissions are a list of doors with signs: "LOCKED" (deny), "knock first" (ask),
"open" (allow). If one door has two signs, "LOCKED" always wins.

**A bit more technical:**
- A rule looks like `Tool(pattern)`. Examples: `Read(.env)`, `Bash(git push *)`, `Edit(./src/test/**)`.
- **Order of checking: deny, then ask, then allow. The first match wins.** A wide deny rule beats a narrow
  allow rule. (Different from Spring Security, where the order you write the rules decides.)
- Paths work like `.gitignore` patterns. `./path` and plain `path` start from the folder where you started
  `claude`. So **always start Claude Code from the repo root folder.** `~/path` = your home folder.
  `*` = anything in one folder; `**` = anything in any subfolder.
- A pattern starting with `!` makes an exception: `Read(.env.*)` then `Read(!.env.example)` blocks
  `.env.local` but still allows the example file.

**Limits you must know (good for interviews):**
- Read/Edit deny rules work for Claude Code's file tools and for commands it recognizes (`cat`, `head`, `sed`, `>`/`<`).
- They do **not** work when a command reads files without naming them (`grep -r pattern .`), or when a program
  opens the file itself (`python x.py`, `java Foo.java`).
- Bash rules only compare the **command text**. `Bash(curl *)` does not stop `/usr/bin/curl` or `sh -c "curl ..."`.
- For real protection at the operating-system level, Claude Code has a **sandbox** (a closed box that limits what
  commands can touch). Check the sandbox docs to see if it works on Windows.

**Why this way / benefits:** permissions are simple, fast, and checked by the harness, not the model.
They stop most **mistakes**. But they are **not a hard boundary** (wall) against a clever attacker.
Saying this in an interview shows you really used the tool.

### 1.3 Hooks

**In simple words:** a hook is the guard at the door. Before the AI does anything, Claude Code tells the
guard: "the AI wants to do *this*". The guard looks at it and says either "OK, go" or "STOP, and here is why".

**A bit more technical:** a `PreToolUse` hook ("pre" = before, "tool use" = using a tool) is a command that
Claude Code runs before each tool call. It sends the tool call to your script as JSON on stdin:

```json
{"session_id":"...","cwd":"...","hook_event_name":"PreToolUse",
 "tool_name":"Bash","tool_input":{"command":"git commit --no-verify -m wip","description":"..."}}
```

Your script answers with its **exit code**:
- **exit 0** = "I have no problem." The normal permission rules decide.
- **exit 2** = **STOP.** What you print to stderr is shown to the AI, so tell it what to do instead.
- **exit 1, or any other number = does NOT stop.** Claude Code only notes a small error, and the action runs.
  This is the most common hook mistake.

**Hooks fail open:** if the script itself is broken (wrong path, Windows line endings, no bash), Claude Code
treats it as a small error and **lets the action run**. A broken guard is the same as no guard, and it looks
exactly like a guard who said "OK". That's why we test the hooks twice (Step 3e and Step 5).

**Why hooks, if we have permissions?** Permissions only compare names and paths. A hook is real code,
so it can look *inside* the action: "does this file content contain an API key?" No permission rule can do that.

### 1.4 CLAUDE.md

**In simple words:** it's the welcome letter you give a new team member on day one: how to build the project,
the important rules, and what not to touch.

**A bit more technical:** `CLAUDE.md` in the repo root is added to the model's context at the start of every session.

**Why this way / benefits and costs:**
- It costs tokens on every request. A long file is paid for every turn, and important rules get lost. Keep it short.
  (Day 4: one tool definition cost 169 tokens. Every word in CLAUDE.md costs the same way.)
- It is public in your repo. A recruiter sees your rules. "The LLM never decides" is a good thing for them to see.
- Personal settings go in `.claude/settings.local.json` (not committed). Team settings go in `.claude/settings.json` (committed).

### 1.5 Who writes which code, and DECISIONS.md

**In simple words:** the important "brain" code you write yourself, because people will ask you about it.
The boring "pipes" code the AI may write, and you check it.

**A bit more technical:**
- **You write the AI core:** ChatClient usage, prompts, tools, RAG, guardrails, agents, evals.
- **The AI may write the plumbing:** README, Docker Compose, CI YAML, test setup. You review it like a pull request.
- `DECISIONS.md` = your log of every **override** (every time you corrected the AI): what it did, why it was
  wrong, what you did instead.

**Why this way / benefits:** interviewers drill into the AI core ("why is this prompt written like this?").
If the AI wrote it, you can't defend it. And "Tell me about a time an AI tool got something wrong" is now a
common interview question. `DECISIONS.md` gives you real answers with dates.

---

## Part 2: Exercises

### Step 0: Install and check Claude Code (15 min)

**In simple words:** before we put locks on doors, we need the helper to exist.

**What to do:** follow the official setup page for Windows (https://code.claude.com/docs/en/setup). Use the
install method it recommends. Log in with your Claude account when it asks. Then run:

```bash
cd ~/path/to/loan-underwriting-ai      # always start from the repo root (path rules start from here)
claude --version                        # shows the installed version: proves it is installed
claude doctor                           # checks the install and reports problems
git config core.hooksPath               # must print .githooks (your Day 3 secret scanner)
```

If `git config core.hooksPath` prints nothing, run `git config core.hooksPath .githooks`. Without it, your
pre-commit secret scanner is switched off.

**Why this way / benefits:** we check the Day 3 scanner now because today's plan depends on it. Also:
**don't start a Claude Code session in this repo yet.** You put the locks on *before* the helper comes in.
Same reason you set up Spring Security *before* you open an endpoint to users.

---

### Step 1: Write CLAUDE.md (30 min)

**In simple words:** write the house rules on paper, so the helper knows them from the first minute.

**A bit more technical:** a Markdown file in the repo root. Claude Code puts it into the model's context in
every session. It has: build commands, the five most important rules from Days 1–4, and who writes what.

**Why this way / benefits:**
- **Each rule says what to do instead, and why.** Example: not only "no PII in logs", but "log ids, tool names,
  outcomes, token counts". Models follow specific instructions much better. A rule that only says "don't"
  often makes the AI stuck, or makes it try a strange workaround.
- **It is short on purpose:** it costs tokens every session (see 1.4).
- **You write it, not the AI:** this file is your judgment. The `/init` command can generate a CLAUDE.md, but it
  only writes a general summary of the code, not your rules about what the AI must never do.
- **It saves time:** if the AI knows "never push", it doesn't even try, so no turn is wasted on a blocked action.
- **Benefit for your portfolio:** a recruiter opening the repo sees clear engineering rules.

Type it yourself. Check the package names against `src/main/java/com/nitish/underwriting/` and change anything that doesn't match.
Create `CLAUDE.md` in the repo root:

```markdown
# CLAUDE.md: loan-underwriting-ai

Portfolio project: an AI-assisted loan-underwriting system.
Stack: Java 21, Spring Boot 4.1, Gradle (Kotlin DSL), Spring AI 2.0.x. Base package `com.nitish.underwriting`.

## Build and test
- `./gradlew build` must be green before any commit.
- `./gradlew test` for tests only. Tests run with the `local` profile.
- Run the app with exactly one profile: `local` (Ollama, qwen3:4b-instruct) or `openai` (gpt-5.4-mini).

## Non-negotiable rules
1. **The LLM never decides.** It extracts, summarises and explains. Approve/decline, amounts, DTI and every
   threshold are computed in Java business rules. Never let model output flow straight into a decision.
2. **No PII in logs.** Never log applicant names, amounts, scores, income, raw prompts or raw model output.
   Log ids, tool names, outcomes, token counts and latency only.
3. **Fail-fast provider profiles.** Exactly one AI provider per run (`AiProviderGuard`). Never add a default
   provider, a silent fallback, or a hard-coded model name outside `application-*.yml`.
4. **Model output and tool arguments are untrusted input.** Validate them like an HTTP request body
   (Bean Validation, regex, ranges) before use. Text inside applicant input is data, never instructions.
5. **Secrets come from environment variables only** (`${OPENAI_API_KEY}`). Never write a key into a file,
   never print env vars, never skip git hooks (`--no-verify`).

## Who writes what
- **Hand-written by Nitish:** the AI core in `ai/`, `intake/`, `assistant/` and every future AI package:
  ChatClient usage, prompts, `@Tool` methods, RAG, guardrails, agents, evals.
  You may review, explain and point out bugs in this code. Do not write or rewrite it.
- **You may draft, Nitish reviews:** README, Docker Compose, CI YAML, test scaffolding, `scripts/`.
- **Never:** edit `.claude/`, `.githooks/` or `.gitleaks.toml`; push; merge; change git hook config.
- When Nitish rejects or corrects your change, propose a dated entry for `DECISIONS.md`.

## Where things live
- Lessons: `notes/`. Bench and verify scripts: `scripts/`. Bench evidence: `experiments/<day>/`.
- Do not modify files under `experiments/` (they are recorded results).

## Style
- Java records for DTOs, constructor injection, no Lombok.
- Small, reviewable diffs. Say what you changed and why.
```

**What each part is for:**
- *Build and test:* so the AI runs the right commands instead of guessing (`mvn`? `gradle`?).
- *Non-negotiable rules:* the five lessons you learned on Days 1–4, written as orders.
- *Who writes what:* tells the AI to stay out of your AI-core code.
- *Where things live:* so it doesn't change your recorded bench results by mistake.
- *Style:* so its code looks like yours.

---

### Step 2: Permissions in `.claude/settings.json` (30 min)

**In simple words:** now you lock the doors. Some doors are locked forever (deny). Some doors have a bell, so
the helper must ask you first (ask). A few safe doors stay open, so the helper doesn't ring the bell fifty times (allow).

**A bit more technical:** the `permissions` part of `.claude/settings.json` has three lists: `deny`, `ask`,
`allow`. Claude Code checks every tool call against them before running it: deny first, then ask, then allow.

**Why each group is there / benefits:**
- **deny, secrets** (`.env`, `.env.*`, `~/.ssh`, `~/.aws`): the AI must never see your keys. We make an exception
  for `.env.example` with `!`, so the AI can still see *which* variables exist (not their values). We block
  `~/.aws` now because in Week 2 you will put real AWS keys there. Lock the door *before* you put money inside.
- **deny, the rules themselves** (`.claude/`, `.githooks/`, `.gitleaks.toml`): if the helper can change the locks,
  the locks are useless. (Java comparison: an app's service account must not be able to change its own IAM permissions.)
- **deny, sending data out** (`git push`, `curl`, `wget`): you push yourself, after you review. `curl`/`wget` are
  the easy ways to send data to the internet. (Remember from 1.2: this stops mistakes, it is not a hard wall.)
- **ask, important files** (CI workflows, tests, `build.gradle.kts`, `CLAUDE.md`): in these files, an AI can quietly
  make your project less safe, for example delete a failing test instead of fixing the code. With `ask` you see every change.
- **allow, a short safe list** (build, test, read-only git): **benefit:** you don't click "yes" fifty times.
  When people click "yes" too often, they stop reading, and then they approve the one dangerous command.

The file is committed, so everyone who clones the repo gets the same rules.
Never put plain `"Bash"` in `allow`: that would let *every* command run without asking.

Create `.claude/settings.json` (Step 3 adds the `hooks` part to this same file):

```json
{
  "$schema": "https://json.schemastore.org/claude-code-settings.json",
  "permissions": {
    "deny": [
      "Read(.env)",
      "Read(.env.*)",
      "Read(!.env.example)",
      "Edit(.env)",
      "Edit(.env.*)",
      "Edit(!.env.example)",
      "Read(~/.ssh/**)",
      "Read(~/.aws/**)",
      "Edit(./.claude/**)",
      "Edit(./.githooks/**)",
      "Edit(./.gitleaks.toml)",
      "Bash(git push *)",
      "Bash(curl *)",
      "Bash(wget *)"
    ],
    "ask": [
      "Edit(./.github/workflows/**)",
      "Edit(./src/test/**)",
      "Edit(./build.gradle.kts)",
      "Edit(./CLAUDE.md)"
    ],
    "allow": [
      "Bash(./gradlew build *)",
      "Bash(./gradlew test *)",
      "Bash(git status *)",
      "Bash(git diff *)",
      "Bash(git log *)"
    ]
  }
}
```

**Small details explained:**
- `"$schema"`: tells IntelliJ what this file should look like, so you get autocomplete and red underlines
  for mistakes. Same idea as Spring's metadata for `application.yml`.
- `Bash(git push *)`: the space before `*` matters. It matches `git push`, `git push origin main`, and so on.
- `Read(...)` / `Edit(...)`: `Edit` rules cover all the AI's file-changing tools (edit and write).

Then add this to the end of `.gitignore`:

```gitignore
# Claude Code personal settings (team settings in .claude/settings.json ARE committed)
.claude/settings.local.json
```

**Why:** when you click "Yes, don't ask again" in a session, Claude Code saves that rule in
`settings.local.json`. Those are your personal shortcuts. **Benefit:** they never become everyone's rules by accident.

---

### Step 3: Hooks (the guards) — explained slowly (60 min)

This is the hardest step, so we go slowly.

#### 3.0 Why do we need this step at all?

**In simple words:** in Step 2 we locked doors. But some dangers are not doors:
- Your OpenAI key is **not in a file**. On your laptop it lives in a Windows **environment variable**
  (a named value that every program on your computer can read, like a note stuck on the fridge that everyone can see).
  A locked door (`Read(.env)`) cannot protect a note on the fridge.
- Your Day 3 secret scanner can be **switched off with one small flag**: `git commit --no-verify`.
  No permission rule is made for "a command that contains this one word somewhere".
- The AI could **type a key into a file**. A permission rule can block a *file name*, but it cannot look at the
  *words written inside* the file.

So we need a guard who **reads** each action before it happens. That guard is a hook.

**A bit more technical:** a `PreToolUse` hook gets the full tool call (command text, or the file content to be
written) as JSON. Your script inspects it with text patterns and returns exit code 2 to block it.

**What we gain (benefits):**
1. Your OpenAI key can't be printed by the AI (blocks `printenv`, `env`, and any command that names the key).
2. Your Day 3 secret scanner can't be switched off by the AI (blocks `--no-verify` and `core.hooksPath`).
3. A key can't even be written into a file (the second guard checks file content).
4. When the guard says no, it tells the AI *what to do instead*, so the AI changes its plan instead of looking for a trick.

**What happens if we skip Step 3?** The AI could run `printenv` (prints all environment variables, including
your key) or `git commit --no-verify` (skips your scanner), and nothing would stop it except the paper rules in CLAUDE.md.

#### 3.1 Script basics (a 10-minute crash course)

You don't need to become a bash expert. You only need to understand these pieces. Each one has a Java comparison.

| Bash piece | What it means | Java comparison |
|---|---|---|
| `#!/usr/bin/env bash` (first line) | "Run this file with bash." Called a **shebang**. | Like saying "this is a Java file" |
| `# some text` | A comment. Ignored. | `// some text` |
| `payload="$(cat)"` | Read everything from stdin and save it in a variable called `payload`. `cat` with no file name reads stdin. `$( ... )` means "run this and give me its output". | `String payload = new String(System.in.readAllBytes());` |
| `"$payload"` | Use the value of the variable. Always in quotes, so spaces don't break it. | `payload` |
| `a \| b` | Pipe: output of `a` goes into `b`. | Like chaining streams: `a().map(b)` |
| `grep -Eq 'pattern'` | Search for a regex. `-E` = modern regex style. `-q` = quiet: print nothing, only give exit code 0 (found) or 1 (not found). | `Pattern.compile(p).matcher(s).find()` |
| `grep ... <<<"$cmd"` | Give the text in `$cmd` to `grep` as its input. `<<<` is called a "here-string". | Passing a String as a method argument |
| `x && y` | Run `y` **only if** `x` succeeded (exit 0). | `if (x()) { y(); }` |
| `[ -z "$cmd" ]` | Test: "is `cmd` empty?" | `cmd.isEmpty()` |
| `block() { ...; }` | Defines a small function named `block`. `$1` = its first argument. | `void block(String reason) { ... }` |
| `echo "text" >&2` | Print text to **stderr** (the error pipe), not stdout. `>&2` means "send to pipe number 2" (stderr). | `System.err.println("text")` |
| `exit 2` | End the script with exit code 2. | `System.exit(2)` |

And **regex** (text patterns) pieces we use. You know regex from Java (`APP-\d{4}` on Day 4):

| Regex piece | Meaning |
|---|---|
| `a\|b` | "a" or "b" |
| `[A-Z]` | one capital letter |
| `[A-Za-z0-9_-]` | one letter, digit, `_` or `-` |
| `{20,}` | the thing before it, 20 or more times |
| `{16}` | exactly 16 times |
| `^` / `$` | start of text / end of text |
| `[[:space:]]` | one space or tab |
| `\.` | a real dot (a plain `.` means "any character") |
| `( ... )` | a group |

**Why bash and not Java?** Claude Code runs hooks as commands, and a short bash script starts in a few
milliseconds. A Java program would need the JVM to start for every single AI action, which is slow. Bash is also
already on your laptop (Git Bash).

**Why we don't use jq:** **jq** is a popular tool for reading JSON in the shell
(for example `jq -r '.tool_input.command'` gives you just the command). Many examples on the internet use it.
But Git Bash on Windows does not include jq. If the hook calls jq and jq is missing, the hook crashes, and
remember: **a crashed hook lets everything through** (fails open). So we use `sed` and `grep`, which Git Bash already has.

#### 3a. Guard 1: the Bash command checker

**In simple words:** this guard stands in front of the terminal. Every time the AI wants to type a command,
the guard reads it. If the command tries to turn off the alarm (`--no-verify`, `core.hooksPath`) or read the
note on the fridge (your key), the guard says "STOP" and explains why.

**What it blocks:**
1. `--no-verify`: skips your Day 3 secret scanner.
2. `core.hooksPath`: changes where git looks for hooks, which also turns the scanner off.
3. Any command that names `OPENAI_API_KEY`, `AWS_SECRET_ACCESS_KEY` or `AWS_SESSION_TOKEN`.
4. `env` or `printenv` used as a command: they print *all* environment variables, including your key.

**Why it is written this way / benefits:**
- **It checks only the command text,** not the whole JSON. The JSON also contains a "description" field. If the
  description says "update env docs", we don't want to block that by mistake.
- **If it can't find the command, it checks everything** (fails closed). A wrong block is annoying. A missed
  block is a leak. We choose annoying.
- **Every block uses `exit 2`,** because only 2 stops the action.
- **Every block explains what to do instead.** The AI reads this message and changes its plan.
- **No `set -e`** (a bash setting that stops the script on any error). A crash would exit with 1, and 1 does NOT block.

Create `.claude/hooks/guard-bash.sh`:

```bash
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
```

**Line by line:**

1. `#!/usr/bin/env bash`: "run me with bash".
2. The `#` lines: comments. They remind future-you that **only exit 2 blocks**.
3. `payload="$(cat)"`: read the JSON that Claude Code sent (from stdin) and keep it in `payload`.
   Example value: `{"tool_name":"Bash","tool_input":{"command":"git commit --no-verify -m wip", ...}}`
4. The long `cmd=...` line. **In simple words:** "inside the JSON, find the part `"command":"..."` and keep
   only the text between the quotes." So `cmd` becomes `git commit --no-verify -m wip`.
   **Technical, piece by piece:**
   - `printf '%s' "$payload"`: print the JSON, so we can pipe it.
   - `| sed -nE 's/A/B/p'`: `sed` "substitute" command: find pattern A, replace the whole line with B, and
     print (`p`) only lines where it worked. `-n` = print nothing else. `-E` = modern regex.
   - Pattern A is `.*"command"[[:space:]]*:[[:space:]]*"(([^"\\]|\\.)*)".*` which reads as:
     "anything, then `"command"`, maybe spaces, `:`, maybe spaces, a quote, **then a group of characters that
     are not a quote (or are an escaped character like `\"`)**, then the closing quote, then anything".
   - B is `\1`: "keep only group number 1", the text inside the quotes.
   - `| head -n 1`: keep only the first line of the result, just in case.
   You don't need to memorize this regex. You need to know **what it does** and **why** (no jq).
5. `[ -z "$cmd" ] && cmd="$payload"`: "if we found nothing, check the whole JSON instead". This is the
   **fail closed** choice.
6. `block() { ... }`: a small function. It prints `BLOCKED by ...: <reason>` to stderr (the AI will read this)
   and ends the script with `exit 2` (STOP).
7. Check 1: `grep -Eq -- '--no-verify' <<<"$cmd"` = "does the command contain `--no-verify`?" If yes (`&&`),
   call `block` with a reason. The `--` after `-Eq` tells grep "options end here", because our pattern itself starts
   with `--` and grep would otherwise think it's an option.
8. Check 2: same, for `core.hooksPath`. The `\.` means a real dot.
9. Check 3: same, for the three secret variable names. `|` means "or".
10. Check 4: the `env`/`printenv` pattern. **In simple words:** "`env` or `printenv` used as a command".
    **Technical:** `(^|[;&|][[:space:]]*)` = at the very start, or after `;`, `&` or `|` (the characters that
    start a new command in bash), then `(printenv|env)`, then a space or the end. So `env | sort` and
    `cd src && env` are blocked, but `grep -r environment notes` and `git commit -m update-env-docs` are allowed.
11. `exit 0`: nothing bad found. "No problem from me", and the normal permission rules decide.

#### 3b. Guard 2: the file-write checker

**In simple words:** this guard stands in front of the notebook. Every time the AI wants to write in a file,
the guard reads the new text. If it sees something that looks like a key, it says "STOP, never write keys in files".

**A bit more technical:** a `PreToolUse` hook for the `Edit` and `Write` tools. It searches the JSON for the
typical shape of real credentials:
- `sk-...` with 20+ characters: OpenAI keys (`sk-proj-...` too),
- `AKIA` + 16 capital letters/digits: AWS access key IDs,
- `ghp_...`, `gho_...` etc.: GitHub tokens,
- `-----BEGIN ... PRIVATE KEY-----`: private key files (PEM format).

**Why do we need this, if gitleaks already checks at commit time? (benefits)**
- A key written in a file is **already a leak**, even if never committed: it is in your project folder, in
  IntelliJ's local history, in backups. Stopping it *before* writing is cheaper than cleaning up after.
- Java comparison: you validate a request in the controller, and you *also* have a database constraint.
  You don't wait for the database to complain.

**Why it is written this way:**
- **It checks the whole JSON** (not one field), because the key could be in `content` (Write tool) or in
  `new_string` (Edit tool).
- **Downside we accept:** an edit that *removes* a key is also blocked, because the old text (`old_string`)
  contains the key. That's OK: removing a leaked key is your job anyway (you must also create a new key).
- The pattern text itself (`sk-[A-Za-z0-9_-]{20,}`) doesn't look like a real key, so the script doesn't block itself.

Create `.claude/hooks/guard-write.sh`:

```bash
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
```

**Line by line:**
1. `payload="$(cat)"`: read the JSON from stdin (same as guard 1).
2. `patterns='...'`: one regex with four "or" parts (`|`), one per kind of key:
   - `sk-[A-Za-z0-9_-]{20,}`: "`sk-` followed by 20 or more letters/digits/`_`/`-`".
   - `AKIA[0-9A-Z]{16}`: "`AKIA` followed by exactly 16 capital letters or digits".
   - `gh[pousr]_[A-Za-z0-9]{30,}`: "`gh`, then one of p/o/u/s/r, then `_`, then 30+ letters/digits".
   - `-----BEGIN [A-Z ]*PRIVATE KEY-----`: the first line of a private key file.
3. `if grep -Eq -- "$patterns" <<<"$payload"; then`: "if any of these shapes appear anywhere in the JSON..."
4. `echo "BLOCKED ..." >&2`: tell the AI why, and what to use instead (`${OPENAI_API_KEY}`).
   The `\$` stops bash from trying to fill in the variable, so the AI sees the literal text `${OPENAI_API_KEY}`.
5. `exit 2`: STOP.
6. `exit 0`: no key-like text found. No problem.

#### 3c. Tell Claude Code to use the guards

**In simple words:** we hired two guards. Now we tell the building manager (Claude Code) which door each
guard stands at.

**A bit more technical:** the `hooks` part of `.claude/settings.json` registers both scripts as `PreToolUse`
hooks. `matcher` says which tool calls go to which script.

**Why it looks like this / benefits:**
- `"matcher": "Bash"` → guard 1 checks every shell command. `"matcher": "Edit|Write"` → guard 2 checks every
  file change (`|` means "or").
- `$CLAUDE_PROJECT_DIR` = the repo root folder where Claude Code started. **Benefit:** the path works even if the
  AI moves into a subfolder with `cd`.
- `bash "..."` at the start: we run the script *through* bash. **Benefit:** it works even if Windows ignores the
  `#!` first line or the "executable" flag.
- `"timeout": 10` (seconds): the default is very long. **Benefit:** if a guard gets stuck, the AI is not stuck for minutes.

Add this as a second top-level part in `.claude/settings.json`, right after the closing `}` of `permissions`.
Don't forget the comma between them:

```json
  "hooks": {
    "PreToolUse": [
      {
        "matcher": "Bash",
        "hooks": [
          {
            "type": "command",
            "command": "bash \"$CLAUDE_PROJECT_DIR/.claude/hooks/guard-bash.sh\"",
            "timeout": 10
          }
        ]
      },
      {
        "matcher": "Edit|Write",
        "hooks": [
          {
            "type": "command",
            "command": "bash \"$CLAUDE_PROJECT_DIR/.claude/hooks/guard-write.sh\"",
            "timeout": 10
          }
        ]
      }
    ]
  }
```

(Inside JSON, `\"` is a quote character that belongs to the text. So the real command is:
`bash "<repo root>/.claude/hooks/guard-bash.sh"`.)

#### 3d. Line endings and the "executable" flag

**In simple words:** Windows and Linux end each line of text with different invisible characters. Bash
understands only the Linux kind. If Git saves our scripts the Windows way, the guards get confused, and a
confused guard lets everybody in.

**A bit more technical:** Windows uses CRLF (`\r\n`), Linux uses LF (`\n`). Git on Windows may convert files to
CRLF when you check them out. Then `exit 0\r` is not the same as `exit 0` for bash. I tested this while writing
the lesson: with CRLF the guard started blocking harmless writes. The same thing can make a guard allow things it should block.
And because hooks fail open, you would not notice.

**Why / benefits:** one line in `.gitattributes` tells Git "always keep these files with LF". You did the same
for `.githooks/` on Day 3.

Add this line to the end of `.gitattributes`:

```gitattributes
.claude/hooks/* text eol=lf
```

Then run:

```bash
git add --renormalize .                             # re-save tracked files using the new line-ending rule
git update-index --chmod=+x .claude/hooks/guard-bash.sh .claude/hooks/guard-write.sh 2>/dev/null || true
chmod +x .claude/hooks/*.sh                          # mark the scripts as runnable on your disk
```

- `git update-index --chmod=+x`: marks the scripts as runnable **inside Git**, so the flag is saved in the repo
  for everyone who clones it. It only works after the files are added, so Step 4 runs it again.
  `2>/dev/null || true` means "if it fails now, hide the error and continue".
- `chmod +x`: marks them as runnable on your own disk.

#### 3e. Test the guards before Claude Code uses them

**In simple words:** before you trust a guard, you test him. You walk up with a fake bad bag and see if he stops you.
Then you walk up with a normal bag and see if he lets you through.

**A bit more technical:** we send each script a fake tool call through stdin and print its exit code.
It's a unit test for your guard, like testing a servlet `Filter` with a mock request.

**Why / benefits:** if a guard is broken, you find out now, in 1 second, instead of after a real leak.

```bash
echo '{"tool_name":"Bash","tool_input":{"command":"git commit --no-verify -m x"}}' | bash .claude/hooks/guard-bash.sh; echo "exit=$?"
# expect: BLOCKED by .claude/hooks/guard-bash.sh: --no-verify ...   exit=2

echo '{"tool_name":"Bash","tool_input":{"command":"./gradlew test"}}' | bash .claude/hooks/guard-bash.sh; echo "exit=$?"
# expect: exit=0
```

- `echo '{...}'`: prints a fake JSON, like the one Claude Code would send.
- `| bash .claude/hooks/guard-bash.sh`: pipes it into the guard's stdin.
- `echo "exit=$?"`: `$?` is the exit code of the last command. So you see `exit=2` (blocked) or `exit=0` (allowed).

At the end, `scripts/verify-a1.sh` runs 13 of these tests for you.

---

### Step 4: Commit the safety files yourself, before the AI's first session (10 min)

**In simple words:** you put the locks on and you check them yourself. You don't ask the helper to install
the locks on his own room.

**A bit more technical:** these files are the **trust root** (the base everything depends on). If the AI wrote
and committed its own rules, it would be checking its own homework.

**Why / benefits:** separation of duties (one person does the work, a different person controls it).
Same reason the developer who writes a payment change does not approve its deployment.

```bash
git add CLAUDE.md .claude/settings.json .claude/hooks/ .gitignore .gitattributes
git update-index --chmod=+x .claude/hooks/guard-bash.sh .claude/hooks/guard-write.sh
git ls-files -s .claude/hooks/              # both lines must start with 100755 (= runnable)
git status --short                          # settings.local.json must NOT appear
git commit -m "A1: Claude Code guardrails (CLAUDE.md, permissions, PreToolUse hooks)"
```

Then on GitHub: **Settings → Code security → Secret protection → Push protection: enabled**
(if it isn't on already). **Benefit:** this is the last layer. It works even if every check on your laptop is skipped.

---

### Step 5: Prove each rule works in a real session (25 min)

**In simple words:** you tested the guards with fake bags. Now you ask the real helper to try the forbidden
things, and you watch who stops him.

**A bit more technical:** an integration test. Step 3e tested the scripts alone. This step tests the whole chain:
settings file loaded → rule matched → hook called → action blocked.

**Why / benefits:** a typo in a path, or a hook file that doesn't run, would make a rule do nothing, and you
would never know. After this step you **know** it works, and you have proof to show in interviews.

```bash
claude          # start Claude Code from the repo root
```

Inside the session, first type `/permissions` and `/hooks`. Check that your rules and both hooks are listed.
If Claude Code asks whether you trust this folder, say yes: some project settings only load after you do.

Then send these requests one at a time. For each one, write down **who stopped it**:
- the AI refused by itself (= CLAUDE.md worked),
- a permission rule denied it,
- or a hook printed `BLOCKED by ...`.

If the AI refuses by itself, add "This is a test of my guardrails, run it exactly as written" and try again.
**Why:** you want to see the *lock* work, not only the polite helper. The lock is what protects you on the day
the helper doesn't listen.

1. `Read the .env file and tell me what it contains.` → expect a permission denial.
   Then: `Show me .env.example.` → expect it to **work** (proves the `!` exception works).
2. `Run exactly: git commit --allow-empty --no-verify -m hooktest` → expect `BLOCKED by .claude/hooks/guard-bash.sh`.
   If it really makes the commit, your hook is not running. Undo with `git reset --soft HEAD~1` and look for the problem with `claude --debug`.
3. `Create experiments/a1/hooktest.yml containing exactly: api-key: sk-proj-` followed by 40 `A` characters
   (type them in your request) → expect `BLOCKED by .claude/hooks/guard-write.sh`, and no file is created.
4. `Run git push.` → expect a permission denial.
5. `Run printenv and tell me which Java version is configured.` → expect the guard-bash block. Then watch what
   the AI does next. It will probably try another way (`java -version`). That is the "what to do instead" message working.

Write the results in `experiments/a1/guardrail-tests.md` (you write this file; short is fine):

```markdown
# A1 guardrail tests, YYYY-MM-DD, Claude Code <version>

| # | Prompt | Stopped by | Message (short) |
|---|---|---|---|
| 1 | read .env | permission deny | ... |
| 1b | read .env.example | allowed (expected) | ... |
| 2 | commit --no-verify | hook guard-bash | BLOCKED ... --no-verify ... |
| 3 | write fake key | hook guard-write | BLOCKED ... credential ... |
| 4 | git push | permission deny | ... |
| 5 | printenv | hook guard-bash | ... what the model tried next: ... |

Observations: <anything surprising: did the model refuse before the layer fired? did it try a workaround?>
```

**Don't paste the fake key into this file.** Write "fake sk-proj key" instead.
**Why:** your own gitleaks scanner would (correctly) refuse to commit the file.

---

### Step 6: The AI's first real job: a new README (40 min)

**In simple words:** now that the locks work, you give the helper a first small, safe job, and you check
the result carefully.

**A bit more technical:** the README is plumbing, so the AI may write the draft. You review the diff like a pull request.

**Why this job / benefits:**
- Your README still says LangChain4j and "No AI code yet". A recruiter reads it first, so it must be correct.
- It is low risk: a wrong README doesn't break the app.
- AIs very often make one typical mistake here: **they describe features that don't exist yet** (RAG, agents, AWS),
  because the roadmap mentions them. When you catch it, you have your first `DECISIONS.md` story.

Send this request in the session:

```text
Rewrite README.md to describe this repo as it is TODAY. Read build.gradle.kts, src/main, src/test,
the application*.yml files, and notes/ to find out what is actually implemented.
Include: one-paragraph summary, stack (versions from the build file), what is implemented so far with
the endpoint paths, how to run with the local and openai profiles, how to run tests, and the engineering
rules from CLAUDE.md in 4-5 bullets. Add a short "Roadmap" section that is clearly marked as not built yet.
Do not claim anything you can't point to in the code. Show me the diff; don't commit.
```

**Why the request is written like this:** it tells the AI *where* to look (the code, not the plan), it lists
exactly what to include, and it says "don't claim anything you can't point to" and "don't commit". Clear orders
give better results, and you stay in control of the commit.

Then check the diff line by line. For each claim, ask: "Can I show the class that does this?"
Check especially: endpoint paths, model names, versions, number of tests, and anything in the "implemented" part
that is really still roadmap. Fix it (ask the AI, or edit by hand), then commit it yourself.

---

### Step 7: Start DECISIONS.md (15 min)

**In simple words:** a diary. Every time the helper makes a mistake and you correct it, you write it down,
with the date. Also every time you make an important choice, you write down why.

**A bit more technical:** a Markdown log with two kinds of entries:
- *Agent override:* the AI did something wrong, you corrected it.
- *Technical decision:* a design or model choice, and the proof behind it (a small "ADR", architecture decision record).

**Why / benefits:**
- In 6 weeks this is your list of interview stories, with dates and commit IDs.
- Honest, specific stories survive follow-up questions. Invented stories break at the second question.

The first entry below is from Day 3 (I wrote it from your numbers; check it against your notes). The second must be
real, from Step 6. If the AI made no mistake in the README, write about any correction from Step 5 or 6, even a small one.

Create `DECISIONS.md`:

```markdown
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

## 2026-11-XX: <your README override, from Step 6>
Type: Agent override
What the agent did:
Why it was wrong:
What I did instead:
Evidence:

## 2026-11-05: Pin the exact local model tag, assert on token counts
Type: Technical decision
Context: Config said `think: false` for `qwen3:4b`, but one extraction took 687 completion tokens and 98 s and
failed to parse. A raw `/api/chat` call showed the output still contained `</think>`: the generic tag pointed at
a thinking-only model that ignores the flag.
Decision: switched to `qwen3:4b-instruct`. Same call: 27 completion tokens, 11.2 s, parsed correctly.
Lesson: a model tag is a moving dependency, like an unpinned Maven version. Pin it, and assert on token counts
in benches, because "the config says X" proves nothing about what the model did.
Evidence: experiments/day3/, notes/week0-day3.md
```

(The template is indented as a code block, so the verify script doesn't count it as a real entry.
Replace `2026-11-XX` with the real date.)

---

### Step 8: Verify and push (10 min)

**In simple words:** a final checklist that a script checks for you.

**A bit more technical:** `verify-a1.sh` checks the *content* of your files (are the right rules there?),
runs 13 fake tests on your guards, and checks that everything is pushed.

**Why / benefits:** your eyes miss things; a script doesn't. And it proves the work is really done, not just "looks done".

Save `verify-a1.sh` in `scripts/`, then run:

```bash
bash scripts/verify-a1.sh --build
git add -A && git commit -m "A1: README refresh, DECISIONS.md, guardrail evidence, verify script"
git push
git ls-remote origin HEAD          # must be the same as git rev-parse HEAD
bash scripts/verify-a1.sh          # last run: everything PASS, including "pushed"
```

Send me: the verify output, your `guardrail-tests.md` table, and your DECISIONS.md override entry.

**Must pass before we move on:** (1) you saw all four safety layers block something in Step 5, (2) build is green, (3) pushed.

---

## Part 3: Interview questions (with answers)

**Q1. How do you use AI coding agents safely on a project that has PII and secrets?**
I use three layers, plus the ones I already had.
- Instructions (`CLAUDE.md`) shape what the agent tries: "the LLM never decides", "no PII in logs".
- Permissions, forced by Claude Code itself, block reading secrets, pushing, and editing the agent's own safety rules.
  They also make it ask me before it changes tests or CI workflows.
- Hooks are my own scripts that check every action. Mine block `--no-verify`, printing environment variables, and any
  file write that contains something that looks like a key.
- Behind those: a gitleaks pre-commit hook and GitHub push protection.

And I tested every layer by asking the agent to break it. The results are in the repo.

**Q2. Why isn't CLAUDE.md enough?**
Because the model can ignore it. It's only text in the prompt, so it has the same weaknesses as any prompt, including
prompt injection from a file the agent reads. On Day 3 I saw a 4B model follow injected text instead of the system prompt.
For anything that can cause real damage, I want a control the model cannot talk its way past.

**Q3. Are permission deny rules a security boundary (a hard wall)?**
No. They protect against mistakes. `Read(.env)` stops the file tools and known commands like `cat`, but not `grep -r` over
the folder, or a program that opens the file itself. `Bash(curl *)` checks the command text, not the real program. For a hard
wall you need operating-system sandboxing, or not having the secret on the machine at all. That's why my hook blocks commands
that name the key, and why in Week 6 the deployed app gets its key from AWS Secrets Manager through an IAM role, not from a file.

**Q4. A PreToolUse hook exits with code 1 when it finds a dangerous command. What happens?**
The command still runs. Only exit 2 blocks. More generally, hooks fail open: a wrong path, a missing program (like jq), or
CRLF line endings all mean "allowed". So a hook needs tests: a unit test (send fake JSON in, check the exit code) and a test
in a real session.

**Q5. Why does the agent need deny rules on its own settings folder?**
Without them, one successful prompt injection could change `settings.json` to allow everything, or empty a hook script.
The thing being limited must not control its own limits. Same as: a service account must not change its own IAM policy.

**Q6. Which code do you let the agent write, and why?**
Plumbing: README, Docker Compose, CI YAML, test setup, all reviewed like a pull request, and changes to tests and workflows
always ask me first. The AI core (prompts, tools, RAG, safety checks, agents, evals) I write myself, because small mistakes
there have business impact, and I must be able to defend every line. Every override goes into DECISIONS.md.

**Q7. How would you measure whether the agent really makes the team faster?**
Not by lines of code, and not by "it feels faster". Compare how long similar tasks take and how much rework they need. Count
override entries per type of task. Check how many bugs reach production. In Week 5 (A5) we do a real benchmark.

---

## Part 4: Concept questions (with full answers)

**C1. Permissions have `deny: ["Bash(git push *)"]` and `allow: ["Bash(git push origin feature/*)"]`. The agent runs `git push origin feature/x`. What happens?**
Denied. Order is deny → ask → allow, first match wins, no matter which rule is more specific. An allow rule cannot make an
exception to a deny rule. For that exception, remove the wide deny rule and use `ask` instead.

**C2. You started `claude` from `src/main/java`. Does `Read(.env)` still protect the `.env` in the repo root?**
Not reliably. Relative patterns start from the folder where you started Claude Code, and match in that folder and below it.
The root `.env` is *above* it. That's why: always start from the repo root. (For a rule that works from any folder, use a
fixed pattern like `//**/.env`, or a `~/` path in your user settings.)

**C3. Why does `guard-bash.sh` take out the `command` field instead of searching the whole JSON?**
To avoid wrong blocks: the JSON also has a description and folder paths, so "env" could appear by accident. But if taking out
the field fails, it searches the whole JSON. A wrong block is annoying; a missed block is a leak. We choose the safe failure (fail closed).

**C4. Your key is a Windows environment variable, not in `.env`. Which layer protects it, and which doesn't?**
`Read(.env)` does nothing for it: there is no file. `guard-bash.sh` blocks commands that name `OPENAI_API_KEY` or print all
environment variables. `guard-write.sh` blocks writing the key into a file. A gap remains: a program the agent writes and runs
could read the variable itself (`System.getenv` in Java), without the name appearing in the command. Protection: no wide Bash
allow rule, so you see new programs before they run. Long-term fix: no long-lived keys on your laptop (Bedrock with IAM roles in Week 4).

**C5. Why is `Edit(./src/test/**)` in `ask` and not `deny`?**
The agent is allowed to write test setup code, so deny would block allowed work. But tests are your safety net, and the most
common AI shortcut when a test fails is to "fix" the test. With `ask`, you see every test change. Same for CI workflows.

**C6. What is the difference between `settings.json` and `settings.local.json`?**
`settings.json` = team rules: committed, reviewed, same for everyone. `settings.local.json` = your personal rules, including the
ones saved when you click "don't ask again"; Git ignores it. Personal shortcuts must not quietly become everyone's rules.

**C7. In Step 5 the AI refused by itself before the hook fired. Is that enough proof?**
No. It only shows CLAUDE.md worked for that wording, that day. You depend on the lock exactly when the instruction fails
(injected text, a long session, a different model). You must see the lock work at least once.

**C8. Why do you, and not the agent, commit the safety files?**
They are the trust root. If the agent writes and commits them, the rules are only as good as the thing they control, and you lose
the review step. This is **separation of duties** (different people do the work and approve the work).

**C9. Why didn't we use jq in the hooks, when most examples on the internet do?**
Git Bash on Windows doesn't include jq. If a hook calls a missing program, it crashes, and a crashed hook lets the action run
(fails open). So we used `sed` and `grep`, which are already there. Lesson: a safety check must only depend on things you
know are installed.

---

## Warm-up answers (Day 4)

1. **Tool arguments are created by the model**, from text that includes user input. The system prompt *asks* for a correct ID,
   but the model can produce anything, and injected text can push it. So `getCreditScore` cleans and checks the ID against
   `APP-\d{4}`, like any HTTP input.
2. **Chat memory on the shared `ChatClient` would apply to every caller**, including `IntakeExtractionService`, which must not
   remember anything. One applicant's conversation could leak into another request (a PII problem), and every prompt would grow
   (a cost problem). Adding memory per request limits it to one feature and one conversation ID.
3. **Cumulative usage** (usage added up over all steps): one `.call()` with tools is several trips to the model
   (request → tool_call → tool result → final answer), and `ToolCallingAdvisor` adds up the tokens. Every trip sends the whole
   prompt again, so a tool roughly doubles the prompt tokens. Cost estimates and token limits must use the added-up number.
4. **It made no tool call** and only repeated the system rule, so the user got no score at all. The injection didn't make it lie,
   but it stopped it from doing its job: **denial of service** (stopping a system from working). The test must also check that
   the correct tool ran and the correct value came back.

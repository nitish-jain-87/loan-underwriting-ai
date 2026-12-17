# Loan Underwriting AI

A portfolio project building an AI-assisted loan-underwriting system in Java. The point is to show how an LLM
fits into a regulated workflow under enterprise constraints: the model extracts, looks things up and explains,
and Java code computes every number. Today the app is a Spring Boot service with two AI endpoints. One turns an
applicant's free text into a typed loan request. The other is an underwriter's assistant that calls Java tools
for credit scores and debt-to-income (DTI) ratios and keeps a short per-conversation memory. It runs on a local
Ollama model or on OpenAI, picked by a Spring profile, and refuses to start unless exactly one is selected.

> **Status:** Week 0 (foundations). All data is fake. There's no authentication, no persistence and no
> decision logic yet.

## Stack

| Component | Version | Source |
|---|---|---|
| Java | 21 (Gradle toolchain) | `build.gradle.kts` |
| Spring Boot | 4.1.1 (webmvc, actuator, validation) | `build.gradle.kts` |
| Spring AI | 2.0.2 BOM (Ollama + OpenAI starters) | `build.gradle.kts` |
| Gradle | 9.5.1 (wrapper, Kotlin DSL) | `gradle/wrapper/gradle-wrapper.properties` |
| Local model | `qwen3:4b-instruct` via Ollama | `application-local.yml` |
| Hosted model | `gpt-5.4-mini` via OpenAI | `application-openai.yml` |

## What's implemented

| Endpoint | What it does |
|---|---|
| `GET /api/ping` | Smoke test: status, app name, Java version, active profiles. |
| `POST /api/intake/extract` | Body `{"text": "..."}` (max 4000 chars). Extracts `applicantName`, `requestedAmount`, `purpose` and `termMonths` into a `LoanRequest` record with structured output. Returns `200` on success, or `502` with the raw model output if the model's reply can't be parsed. |
| `POST /api/assistant/chat` | Body `{"conversationId": "<uuid, optional>", "message": "..."}` (max 2000 chars). An underwriter assistant with two tools, `getCreditScore` (fake bureau, IDs `APP-1001` to `APP-1003`) and `calculateDebtToIncome` (computed in Java with `BigDecimal`). Returns the answer, the tool calls made, the model name, token counts and latency. |
| `GET /actuator/health`, `GET /actuator/info` | The only actuator endpoints exposed. Health details are hidden. |

Supporting pieces:

- **`AiProviderGuard`** (`ai/`): the app fails at startup with a clear message unless exactly one of the
  `local` or `openai` profiles is active. Every other Spring AI model type is set to `none` by default.
- **Tool-call limits** (`application.yml`): at most 3 calls per tool and 5 tool calls in total per turn,
  tighter than Spring AI's defaults.
- **Tool input validation** (`UnderwritingTools`): applicant IDs are normalised and must match `APP-\d{4}`.
  DTI inputs are range-checked. Tool logs record the tool name, outcome and conversation id, never values.
- **Chat memory** (`AssistantConfig`): an in-memory 10-message window per conversation, attached only to the
  assistant. Intake extraction stays stateless.

## Running it

Prerequisites: JDK 21. On Windows, use Git Bash for the commands and scripts below.

### `local` profile (Ollama; applicant text stays on this machine)

```bash
ollama pull qwen3:4b-instruct        # Ollama must be running on localhost:11434
./gradlew bootRun --args='--spring.profiles.active=local'
```

### `openai` profile (applicant text is sent to OpenAI: use fake data only)

```bash
export OPENAI_API_KEY=...            # read from the environment only, never written to a file
./gradlew bootRun --args='--spring.profiles.active=openai'
```

Starting with no provider profile, or with both, fails on purpose.

### Try it

```bash
curl localhost:8080/api/ping

curl -X POST localhost:8080/api/intake/extract -H 'Content-Type: application/json' \
  -d '{"text": "Hi, I am Jane Doe and I would like 40k for a car over 5 years."}'

curl -X POST localhost:8080/api/assistant/chat -H 'Content-Type: application/json' \
  -d '{"message": "What is the credit score for APP-1001?"}'
```

## Tests

```bash
./gradlew test     # tests only
./gradlew build    # compile + test + jar (build/libs/app.jar); must be green before any commit
```

The tests cover the provider guard (unit test plus a real startup that must fail), a Spring context load under
the `local` profile, the ping controller, tool validation and DTI arithmetic, and chat-memory windowing and
isolation. No test calls a live model.

The scripts in `scripts/` (`verify-day*.sh`, `bench-day*.sh`, `verify-a1.sh`) check each step's setup and
benchmark the models. Recorded bench results are in `experiments/`.

## Engineering rules

The full list is in [`CLAUDE.md`](CLAUDE.md).

- **The LLM never decides.** It extracts, summarises and explains. Approvals, amounts, DTI and every
  threshold are computed in Java.
- **No PII in logs.** Logs carry ids, tool names, outcomes, token counts and latency, and never names,
  amounts, scores, prompts or raw model output.
- **One AI provider per run, chosen explicitly.** There's no default provider, no silent fallback and no
  model name outside `application-*.yml`.
- **Model output and tool arguments are untrusted input.** They're validated like an HTTP request body.
  Text inside applicant input is data, never instructions.
- **Secrets come only from environment variables.** Git hooks are never skipped.

## Repository layout

- `src/main/java/com/nitish/underwriting/`: `api/` (controllers), `ai/` (provider config and guard),
  `intake/` (extraction), `assistant/` (tools, memory, chat)
- `notes/`: lessons. `docs/`: ADRs and a learning log. `scripts/`: verify and bench scripts.
  `experiments/`: recorded bench evidence.

Git hooks: `git config core.hooksPath .githooks`

## Roadmap (not built yet)

> None of the following exists in the code today. Each item comes from a "later" or "Week 1" comment in the
> source or config, or from the package plan in `CLAUDE.md`.

- PII masking before any text goes to a hosted provider (the `openai` profile is fake data only until then).
- A real token-budget guard in place of the request size caps.
- Authentication. Today anyone who knows a conversation UUID can read that conversation.
- Persistent chat memory with retention and deletion, replacing the in-memory window.
- Java business rules for the actual underwriting decision.
- RAG, guardrails, multi-agent orchestration and evals as their own AI packages.
- Container packaging (Dockerfile / Docker Compose) and CI.

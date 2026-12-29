# Week 1 · Day 2 — PII masking as one door every model call must go through

**Format:** the new **agent-first** format (first day). Claude Code writes the code. You write the spec (what the code must do), check the plan, review the diff, and prove you understand it.
**Time:** about 2.5–3 hours: Step 0 ~20 min, reading ~40 min, building with Claude Code ~70 min, bench + logs ~25 min, reading the Q&A ~10 min, verify + push ~10 min.
**Where this file goes:** `notes/week1-day2.md` in the repo. **Copy it there first:** Claude Code will read it.
**Scripts for today:** `scripts/bench-w1d2.sh`, `scripts/verify-w1d2.sh`.
**Evidence folder:** `experiments/w1d2/`.

---

## How a day works now (read once)

Until Day 1, you typed every line. Week 0 was planned as 5 days and took 8 weeks. From today, **Claude Code writes the code**, and you are the **architect** (the person who designs), the **reviewer** and the **owner**.

Every build step has the same parts:

| Part | What you do |
|---|---|
| Concept | Read it. Same format as before. |
| Spec | Read it. You may change it before you give it to the agent. **You decide what is correct.** |
| Prompt | Copy-paste it into Claude Code. Always two moves: **plan first**, then **build**. |
| What a good result looks like | Compare the agent's result with this. |
| Review checklist | Check the diff. AI risks first, then normal Java. |
| Understand-it checks | Predict before you run, explain back, one small change by hand. |

For **core AI code** (today: the masker and the advisor), there is also a **Core walk-through**: the expected code with a line-by-line explanation, so you can check the agent's version against it. For **plumbing** (config wiring, tests, scripts), there is only a review checklist. If one line is unclear, ask Claude Code: `Explain line N of <file> in simple English.`

**Changed 2026-12-29:** no explain-back file. Step 6 has the questions with full answers to read.

**Plan mode in Claude Code:** press **Shift+Tab** until the status line at the bottom shows plan mode. In plan mode Claude Code only reads and plans; it doesn't edit files. Press Shift+Tab again to leave plan mode. The plan prompts below also say "do not edit files yet", in case the mode is not on.

---

## Words used in this lesson

| Word | Simple meaning |
|---|---|
| PII | Personally Identifiable Information: data that points to one real person (name, SSN, email, phone, card number, date of birth). |
| masking | Hiding PII before text leaves our code. |
| redaction | Masking that can't be undone: `123-45-6789` → `***`. |
| tokenization (here) | Masking that **can** be undone: `123-45-6789` → `[SSN_1]`, and we keep a private table to put it back. (Not the same as LLM tokens.) |
| placeholder | The stand-in text, like `[NAME_1]`. |
| restore | Putting the original values back after the model answered. |
| advisor | Spring AI's interceptor: code that runs before and after every model call. Like a servlet `Filter` or a Spring AOP `@Around` aspect. |
| advisor chain | All advisors in a row. Each one does its part and calls the next. |
| order (of an advisor) | A number. Lower number = runs first on the way in, last on the way out. |
| one door | Our design rule: every model call goes through the same `ChatClient`, so no code can skip masking. |
| fail closed | When something isn't supported, block it. (Fail open = let it through.) A1's hooks fail open; today's advisor fails closed. |
| data egress | Data leaving our system to an outside company (here: OpenAI). |
| NER | Named Entity Recognition: an ML model that finds names, places, companies in text. Better than regex for names, but heavier. |
| Luhn check | A simple checksum that every real card number passes. Random digit runs usually fail it. |
| false positive / false negative | Masked something that isn't PII / missed real PII. |

---

## Warm-up recall (answers at the end)

1. Day 1: which of the three checks may send an error back to the model, and why must the other two never do it?
2. Day 1: how did you prove the NATIVE flag was really applied, and not silently ignored?
3. Day 4: `MessageChatMemoryAdvisor` stores which messages? (Hint: not all of them.)
4. A1: hooks "fail open". What does that mean, and why did it matter?

---

## Step 0 (~20 min) — New working rules, and close Day 1

### 0a. Copy today's files into the repo

`notes/week1-day2.md` (this file), `scripts/bench-w1d2.sh`, `scripts/verify-w1d2.sh`.

### 0b. Update `CLAUDE.md` by hand

Open `CLAUDE.md` in IntelliJ. **Replace** your "Who writes what" section (the section that says the AI core is hand-written) with this text. Do it by hand, not through Claude Code: the rules the agent follows are your decision.

```markdown
## Who writes what

- **Claude Code writes the code**, including the AI core, in small, reviewable diffs.
  For AI-core packages (`ai/`, `intake/`, `assistant/`, `privacy/` and every future AI package):
  one method or one class per step, plan first, and explain the design in simple English after each step.
- **Nitish decides:** the spec, the prompts' rules, thresholds, model choice, and what counts as "correct" in tests and evals.
- **Never without Nitish's explicit OK:** changing expected values in tests or eval labels, weakening or deleting a test,
  editing `.claude/`, `.githooks/`, `.gitleaks.toml`, workflow files; push; merge.
- When Nitish rejects or corrects a change, propose a dated `DECISIONS.md` entry.
```

Keep the other parts of `CLAUDE.md` (the 5 rules: LLM never decides, no PII in logs, ...). Your `.claude/settings.json` stays as it is: the "ask" rule on `src/test` is now **more** important, because the agent writes tests now and must ask before it touches one.

(I added `privacy/` to the package list. It's new today.)

### 0c. Write the process decision in `DECISIONS.md`

This is a real decision, and it's a good interview story ("how I use coding agents without losing understanding"):

```markdown
## 2026-12-23 — Process decision: agent-first build from Week 1 Day 2

- Problem: Week 0 was planned as 5 days and took ~8 weeks; most time went into typing, not into understanding AI.
- Decision: Claude Code writes the code, including the AI core, in small plan-first steps. I write the spec,
  review every diff, own the tests' expected values, and read a question-and-answer review of the core code each day.
- Safeguards: `src/test` stays "ask" in settings.json; weekly 30-min no-AI drill (rebuild one core piece from memory).
- Risk I accept: less muscle memory for typing Spring AI code. Mitigated by the drill.
```

### 0d. Day 1 check

Day 1 must be pushed and verified. I haven't seen your Day 1 results in a chat yet. In the Day 2 review, send the **Day 1** commit hash, verify summary line, `experiments/w1d1/RESULTS.md` and `schema.json` too. Your Day 1 default mode matters today: today's bench calls the endpoint **without** `?mode=`, so your choice is what gets tested.

Commit Step 0 now (Git Bash):

```bash
git add CLAUDE.md DECISIONS.md notes/week1-day2.md scripts/bench-w1d2.sh scripts/verify-w1d2.sh
git commit -m "Week 1 Day 2 step 0: agent-first working rules"
```

---

## The big picture first

### In simple words

Imagine the bank sends letters to an **outside translator** (the LLM). The translator is good, but works for another company. So the bank has a **mail room**:

- Before a letter goes out, the mail room **blacks out** personal details and writes a code instead: "Maria Lopez" → `[NAME_1]`, "123-45-6789" → `[SSN_1]`.
- It keeps a **key sheet** in a locked drawer: `[NAME_1] = Maria Lopez`.
- The translator works with `[NAME_1]`. The translator never sees the real name.
- When the answer comes back, the mail room uses the key sheet to **write the real name back in**.
- **Every** letter must go through the mail room. There is only **one door** out of the building. If one employee could post letters directly, the mail room would be useless.

The amounts (income, loan) are **not** blacked out. The translator needs them to do the job. That's an honest limit: masking hides *who* the person is, not *what* their finances are.

Technical version:

| Mail room | Our system |
|---|---|
| Blacking out details | `PiiMasker.mask(...)` (regex + Luhn check) |
| Key sheet in a drawer | a `Map<String,String>` that lives only for one request |
| Mail room at the door | `PiiMaskingAdvisor`, a Spring AI advisor |
| Only one door | One `ChatClient` bean (in `AiConfig`) with the advisor as a default advisor, plus a test that fails if anyone builds another `ChatClient` |
| Writing names back | `PiiMasker.restore(...)` in the advisor, after the model answers |

---

## The whole flow on one page

### The request, from top to bottom (new parts marked ★)

```
  HTTP POST /api/intake/applications      body: {"text": "My name is Maria Lopez, SSN 123-45-6789 ..."}
            │
            ▼
  ┌──────────────────────────────────┐   CONTROLLER
  │ IntakeAgentController            │   unchanged
  └────────────────┬─────────────────┘
                   ▼
  ┌──────────────────────────────────┐   SERVICE
  │ IntakeAgent                      │   unchanged: it doesn't even know masking exists
  └────────┬──────────────────┬──────┘
           │ chatClient.prompt()...   │ (after the answer) IntakeAssessor: unchanged
           ▼
  ┌──────────────────────────────────┐   OUTBOUND: the ChatClient's advisor chain
  │ ★ PiiMaskingAdvisor  (order +100)│   IN:  mask user text  "Maria Lopez" → [NAME_1]
  │      uses ★ PiiMasker            │   OUT: restore answer  [NAME_1] → "Maria Lopez"
  ├──────────────────────────────────┤
  │   (memory advisor +200, only on  │   only ever sees masked text
  │    the assistant endpoint)       │
  ├──────────────────────────────────┤
  │   tool calling / schema          │   only ever see masked text
  │   validation advisors            │
  └────────────────┬─────────────────┘
                   ▼  HTTP
       Ollama / OpenAI: sees "[NAME_1], SSN [SSN_1] ... earns 85,000"
```

### The data that travels

```
"My name is Maria Lopez, SSN 123-45-6789"  ──mask──►  "My name is [NAME_1], SSN [SSN_1]"  ──►  model
                                                         key sheet: {[NAME_1]=Maria Lopez, [SSN_1]=123-45-6789}
model answer: {"applicantName":"[NAME_1]",...}  ──restore──►  {"applicantName":"Maria Lopez",...}  ──►  IntakeAgent
```

### New and changed classes

| Class | Logic or data | Layer | Its ONE job | Called by | Calls | If it was missing |
|---|---|---|---|---|---|---|
| ★ `PiiMasker` (`privacy/`) | logic | Domain (plain Java) | Find PII, replace with placeholders; restore them | `PiiMaskingAdvisor` | — | Nobody knows what PII looks like. |
| ★ `PiiMaskingAdvisor` (`ai/`) | logic | Outbound (advisor chain) | Mask every request, restore every response, block streaming | Spring AI (on every `.call()`) | `PiiMasker`, the next advisor | PII goes to OpenAI and into chat memory. |
| `AiConfig` (`ai/`, changed) | config | Configuration | Build the **one** `ChatClient`, now with the advisor as a default | Spring (startup) | `ChatClient.Builder` | Some calls would skip the advisor. |
| ★ `PiiMaskingWiringTest` | test | — | Proves the real wiring masks before the model and restores after | Gradle | `AiConfig`'s wiring code, a fake `ChatModel` | You'd believe it works without proof. |
| ★ `ChatClientGuardTest` | test | — | Fails if any class except `AiConfig` builds a `ChatClient` | Gradle | reads `src/main/java` files | A second door could appear unnoticed. |

### Where is this in Controller → Service → Repository → DB?

- The advisor sits **between the service and the outside system**: inside the "repository" (outbound adapter) layer, as a **cross-cutting concern** (something every call needs, like logging, security or transactions).
- Java comparison: a servlet `Filter` checks every HTTP request before any controller sees it. A Spring `@Transactional` aspect wraps every service call. `PiiMaskingAdvisor` wraps every model call. Same idea.
- **Why not mask in `IntakeAgent`?** Then `AssistantService` (Day 4), Day 3's `IntakeExtractionService`, and every future agent would each need to remember to do it. One will forget. The advisor makes masking a property of the **door**, not of each agent.
- Still no database today. Nothing is stored.

---

## Concepts

### Concept 1 — Why mask, even with a local model?

**In simple words.** Personal data should go only where it really must. Every extra place it goes is a place it can leak from.

**A bit more technical.** Places our applicant text can reach:
1. **OpenAI** (openai profile): data egress to another company, other country, their retention rules.
2. **Chat memory** (Day 4): stored in memory today, a database later.
3. **Logs**: our own, and any DEBUG logging someone turns on later.
4. **Traces** (Week 4): span data in a tracing tool.
5. **Future providers**: Bedrock (Week 4), and whatever comes next.

With the local profile, point 1 is gone, but 2–5 stay. So we mask on **all** profiles: one rule, no "it depends on the profile" surprises.

**Why we do it this way / benefits.**
- Data minimization: send the model only what the task needs. To fill a loan form, the model needs the **amounts**, not who the person is.
- Interview line: "masking is one layer. The others are the local/Bedrock option for data residency, no PII in logs, and access control."
- **Honest limit:** income and loan amounts still go to the model. Financial data is sensitive too. Masking reduces the risk; it doesn't remove it.

### Concept 2 — Redaction vs tokenization (reversible placeholders)

**In simple words.** Redaction is a black marker: gone forever. Tokenization is a code with a key sheet: you can put it back.

**A bit more technical.** Intake **must** return the applicant's real name in `LoanApplication.applicantName`. With redaction the model would return `***`, and we'd lose the name. With tokenization the model returns `[NAME_1]` (it copies the placeholder like any other value), and the advisor restores `Maria Lopez`.

**Why we do it this way / benefits.**
- The model can still do its job (copy the name into the right box) without ever seeing the name.
- The key sheet lives only in one method's local variable, for one request. Nothing to store, nothing to leak later.
- Risks you must check: (1) the model changes the placeholder (`[Name 1]`) → restore misses it → the client sees a placeholder (the bench grades this as `PLACEHOLDER-LEAK`); (2) the restored value breaks JSON (a `"` inside a name). Our patterns never capture `"` or `\`, so (2) can't happen by construction. Know why.

### Concept 3 — Finding PII: regex for structured data, and the name problem

**In simple words.** Some PII has a fixed shape (an SSN is always `3-2-4` digits). That's easy to find. Names have no shape. "Grace" can be a name or a word.

**A bit more technical.**

| Type | How we find it | Main risk |
|---|---|---|
| EMAIL | regex `x@y.z` | low |
| SSN | regex `ddd-dd-dddd` | SSN without dashes is missed (9 digits look like an amount) |
| CARD | regex for 13–19 digits (spaces/dashes allowed) **+ Luhn check** | without Luhn, order IDs would be masked |
| PHONE | regex for US formats `(312) 555-0147`, `312-555-0147`, `+1 312.555.0147` | other countries' formats are missed |
| NAME | a **cue word** + capitalized words: "my name is", "I am", "I'm", "Name:", "this is" | names without a cue ("contact Daniel Kim") are **missed** |
| DOB | your hand change (Step 1) | — |

**Why we do it this way / benefits.**
- Regex is fast, has no dependencies, and is easy to test. It's the right first layer.
- Names really need **NER** (an ML model like OpenNLP or Microsoft Presidio). That's a bigger dependency and a later decision (Week 4 hardening). Today we **document the gap in a test**, so nobody believes names are fully covered. Interviewers respect "here is exactly what we miss" much more than "we mask PII".
- Order matters: CARD runs before PHONE, so a card number is never cut into a "phone number" piece.
- Amounts must **never** be masked. The model needs them. Our patterns don't allow commas, so `85,000` and `1,000,000` are safe. A test proves it.

### Concept 4 — The advisor: an interceptor around every model call

**In simple words.** A guard at the door who checks everything going out and everything coming back in.

**A bit more technical.**
- `CallAdvisor` has one method: `adviseCall(request, chain)`. You change the request, call `chain.nextCall(request)` (the next advisor, and finally the model), then change the response, and return it.
- **Order:** lower number = outer. On the way in, outer runs first. On the way out, outer runs last. We use `HIGHEST_PRECEDENCE + 100`:
  - outside chat memory (`+200`), so memory only stores masked text;
  - outside tool calling (`+300`), so tool rounds see masked text.
- **What an outer advisor can't see:** messages that inner advisors add **during** the loop. Tool results (Day 4: the credit score) are added inside `ToolCallingAdvisor`, after our masking ran. Today that's fine: tool results are scores, not names. But if a tool ever returns PII, it bypasses our door. The fix then: mask inside the tool or add an inner advisor. Know this limit; it's a classic follow-up question.
- **Streaming:** `.stream()` goes through `StreamAdvisor`, not `CallAdvisor`. We don't stream. If our advisor only implemented `CallAdvisor`, a future `.stream()` call would **skip masking silently**. So the advisor also implements `StreamAdvisor` and **returns an error**: fail closed.

**Why we do it this way / benefits.**
- Same pattern as `Filter`/AOP: you write the concern once, and it applies everywhere.
- Fail closed: a missing feature becomes a loud error, not a quiet leak. Compare A1, where hooks fail open and we had to *see* them fire.

### Concept 5 — One door: make skipping impossible, then test it

**In simple words.** A mail room only helps if there is no back door.

**A bit more technical.**
- There is one `ChatClient` bean, built in `AiConfig`. We add the advisor with `.defaultAdvisors(...)`. Every service that injects `ChatClient` gets it.
- The back doors: someone writes `ChatClient.builder(chatModel)` or injects `ChatClient.Builder` in another class and builds a second client without the advisor. `ChatClientGuardTest` reads all files in `src/main/java` and fails if any class except `AiConfig` does that.
- `PiiMaskingWiringTest` uses a **fake `ChatModel`** that records what it receives. It builds the client through **the same wiring method production uses** (not a copy), sends a text full of fake PII, and checks that the fake model saw only placeholders, and that the caller got the real name back.

**Why we do it this way / benefits.**
- A guard that nobody can prove is working is a hope, not a control. These two tests turn "we mask PII" into a checked fact on every build.
- The fake model test needs no Ollama and no tokens. It runs in CI (A2) on every PR.

### Concept 6 — Restore, and keep everything else intact

**In simple words.** When we write the name back, we must not lose anything else from the answer.

**A bit more technical.** The response is a `ChatClientResponse` → `ChatResponse` → list of `Generation` → `AssistantMessage` (the text) + metadata. When we rebuild it with the restored text, we must keep:
- the `ChatResponseMetadata` (**model name and token usage**: Day 1's `IntakeResult` and the bench need them);
- the assistant message's **tool calls** and properties;
- each generation's metadata (finish reason).

If the agent's code drops the metadata, everything still "works", but `promptTokens` becomes `null`. Your verify script checks for that.

**Why we do it this way / benefits.** Agents often write the "happy path" and quietly drop fields they don't see a use for. This is exactly the kind of bug a reviewer must catch.

---

## Step 1 — `PiiMasker` (core code)

### Spec (what the code must do)

You may change this before you give it to the agent. Your changes are the rules.

- **Class:** `com.nitish.underwriting.privacy.PiiMasker`, a Spring `@Component`, stateless, **no logging at all** (it holds raw PII).
- **`String mask(String text, Map<String,String> originals)`**
  - Replaces EMAIL, SSN, CARD, PHONE, NAME (in this order) with placeholders `[TYPE_n]`, n = 1, 2, ... per type.
  - Adds `placeholder → original` to `originals`. The map is passed in, so several messages of one request share one key sheet.
  - The same value twice → the same placeholder.
  - CARD only if the digits pass the Luhn check.
  - NAME: only the name is replaced, the cue word stays (`my name is [NAME_1]`).
  - `null` or empty text → returned unchanged.
- **`String restore(String text, Map<String,String> originals)`**: puts every original back. Empty map → text unchanged.
- **Must NOT mask:** amounts with commas (`85,000`, `1,000,000`), a 16-digit number that fails Luhn (`1234 5678 9012 3456`), `APP-1001` style IDs.
- **Known gap (documented, not fixed):** a name without a cue word ("Please contact Daniel Kim") is not masked.

**Test cases for `PiiMaskerTest` (you own these expected values):**

| # | Input | Expected masked text | Expected map |
|---|---|---|---|
| 1 | `email maria.lopez@example.com` | `email [EMAIL_1]` | `[EMAIL_1]=maria.lopez@example.com` |
| 2 | `SSN 123-45-6789` | `SSN [SSN_1]` | `[SSN_1]=123-45-6789` |
| 3 | `call 312-555-0147 or (312) 555-0147 or +1 312.555.0147` | `call [PHONE_1] or [PHONE_2] or [PHONE_3]` | 3 entries |
| 4 | `card 4111 1111 1111 1111` | `card [CARD_1]` | 1 entry |
| 5 | `order 1234 5678 9012 3456` | unchanged (fails Luhn) | empty |
| 6 | `earn 85,000 and borrow 1,000,000` | unchanged | empty |
| 7 | `My name is Maria Lopez. I am employed.` | `My name is [NAME_1]. I am employed.` | `[NAME_1]=Maria Lopez` |
| 8 | `I'm Priya Shah and my name is Priya Shah` | `I'm [NAME_1] and my name is [NAME_1]` | 1 entry (same value, same placeholder) |
| 9 | p1 text from the bench (all types) → mask, then restore | restore gives back exactly the input | — |
| 10 | `Please contact Daniel Kim about this loan.` | unchanged | empty. **Test name/comment says "known gap: name without a cue word, needs NER"** |
| 11 | your DOB test (Step 1, hand change) | `born [DOB_1]` | — |

### Prompt 1 (plan mode)

```text
Read CLAUDE.md and the section "Step 1 — PiiMasker (core code)" in notes/week1-day2.md.
Plan the class com.nitish.underwriting.privacy.PiiMasker and its test
src/test/java/com/nitish/underwriting/privacy/PiiMaskerTest.java, following that spec exactly.
Do not edit any file yet. Show me:
1. the public methods with their signatures,
2. each regex, and what it matches in simple English,
3. the masking order and why that order,
4. the test cases with their expected output (use the spec's table; tell me if you think one is wrong, but don't change it).
```

Check the plan against the spec and the Core walk-through below. If it's different, say what to change.

### Prompt 2 (build, one class)

```text
Plan approved. Build PiiMasker only (not the test yet). Small diff. Then explain the design in simple English:
why each regex, why this order, and what the class will miss. Run ./gradlew compileJava.
```

### Prompt 3 (the test)

```text
Now write PiiMaskerTest with exactly the test cases 1-10 from the spec table. Do not change any expected value
without asking me. Run ./gradlew test --tests '*PiiMaskerTest' and show me the result.
```

Claude Code will ask permission to create a file in `src/test` (your "ask" rule). Read the test before you allow it.

### What a good result looks like

- One new file `src/main/java/com/nitish/underwriting/privacy/PiiMasker.java`, ~90 lines, `@Component`.
- One new test file with 10 tests, all green.
- No `Logger` in `PiiMasker`. No change to any other file.

### Core walk-through: the expected code

The agent's code doesn't have to be identical. It must do the same things. I compiled and ran this version against all of today's bench texts: every placeholder restored exactly, amounts untouched, the non-Luhn order ID untouched, and "Daniel Kim" missed (the known gap).

```java
@Component
public class PiiMasker {

    private enum Type { EMAIL, SSN, CARD, PHONE, NAME }

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");
    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){12,18}\\d\\b");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:\\+1[ .-]?)?\\(?\\d{3}\\)?[ .-]\\d{3}[ .-]\\d{4}(?!\\d)");
    private static final Pattern NAME = Pattern.compile(
            "(?i:\\b(?:my name is|i am|i'm|name:|this is)\\s+)(\\p{Lu}[\\p{L}'-]+(?:\\s+\\p{Lu}[\\p{L}'-]+){0,2})");

    public String mask(String text, Map<String, String> originals) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = replace(text, EMAIL, Type.EMAIL, 0, originals, s -> true);
        result = replace(result, SSN, Type.SSN, 0, originals, s -> true);
        result = replace(result, CARD, Type.CARD, 0, originals, PiiMasker::passesLuhn);
        result = replace(result, PHONE, Type.PHONE, 0, originals, s -> true);
        result = replace(result, NAME, Type.NAME, 1, originals, s -> true);
        return result;
    }

    public String restore(String text, Map<String, String> originals) {
        if (text == null || originals.isEmpty()) {
            return text;
        }
        String result = text;
        for (Map.Entry<String, String> e : originals.entrySet()) {
            result = result.replace(e.getKey(), e.getValue());
        }
        return result;
    }

    private static String replace(String text, Pattern pattern, Type type, int group,
                                  Map<String, String> originals, Predicate<String> accept) {
        Matcher m = pattern.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String found = m.group(group);
            if (!accept.test(found)) {
                m.appendReplacement(out, Matcher.quoteReplacement(m.group()));
                continue;
            }
            String placeholder = placeholderFor(found, type, originals);
            String whole = m.group();
            String replaced = whole.substring(0, m.start(group) - m.start())
                    + placeholder
                    + whole.substring(m.end(group) - m.start());
            m.appendReplacement(out, Matcher.quoteReplacement(replaced));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String placeholderFor(String original, Type type, Map<String, String> originals) {
        for (Map.Entry<String, String> e : originals.entrySet()) {
            if (e.getValue().equals(original)) {
                return e.getKey();
            }
        }
        String prefix = "[" + type.name() + "_";
        long used = originals.keySet().stream().filter(k -> k.startsWith(prefix)).count();
        String placeholder = prefix + (used + 1) + "]";
        originals.put(placeholder, original);
        return placeholder;
    }

    static boolean passesLuhn(String candidate) {
        String digits = candidate.replaceAll("[ -]", "");
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}
```

**Regex crash course (only the pieces used here):**

| Piece | Meaning | Java comparison |
|---|---|---|
| `\\d` | one digit (in a Java string, `\` is written `\\`) | `Character.isDigit` |
| `{3}` / `{12,18}` | exactly 3 / between 12 and 18 times | a loop with a count |
| `\\b` | a word boundary: the start or end of a "word" | — |
| `[ -]?` | an optional space or dash | — |
| `(?:...)` | a group just for structure, not captured | brackets in maths |
| `(...)` | a captured group: `m.group(1)` gives its text | — |
| `(?<!\\d)` / `(?!\\d)` | "no digit just before" / "no digit just after" | look at `charAt(i-1)` / `charAt(i+1)` |
| `(?i:...)` | case-insensitive only inside this group | `equalsIgnoreCase` |
| `\\p{Lu}` / `\\p{L}` | one uppercase letter / one letter (any language: also `É`, `Ş`) | `Character.isUpperCase` / `isLetter` |

**Line by line:**
- `private enum Type` — the five kinds of PII. Its name becomes the placeholder prefix: `[EMAIL_1]`.
- `EMAIL` — letters/digits/dots before `@`, a domain, a dot, 2+ letters. Simple, not a full RFC check (that's fine for masking: a small miss here is a false negative we accept).
- `SSN` — `3 digits - 2 digits - 4 digits`, with word boundaries so it isn't part of a longer number.
- `CARD` — 13 to 19 digits, each optionally followed by a space or dash. It matches more than real cards, which is why the Luhn check filters it.
- `PHONE` — optional `+1`, optional brackets around the area code, then `3-3-4` digits with a space, dot or dash. `(?<!\\d)` and `(?!\\d)` stop it from matching the middle of a longer number.
- `NAME` — the cue part is case-insensitive (`My name is`, `my name is`); the **name part is not**: it must start with an uppercase letter. So "I am employed" is not a name, but "I am Tom Becker" is. Up to 3 words.
- `mask(...)` — runs the five replacements **in order**. Each one works on the result of the previous one, so a value masked as EMAIL can't be masked again as something else.
- `replace(..., group, ...)` — for most types the whole match (group 0) is the PII. For NAME only group 1 is (the cue stays). The `substring` lines rebuild the match: text before the group + placeholder + text after the group.
- `Matcher.quoteReplacement(...)` — in `appendReplacement`, `$` and `\` have special meaning. Without this, a value with `$` would break. Classic Java regex trap.
- `accept.test(found)` — a `Predicate`: for CARD it's `passesLuhn`, for the others always true. If the test fails, the original text is written back unchanged.
- `placeholderFor(...)` — first, look for the same value in the map (same value → same placeholder). If it's new: count the placeholders of this type so far, +1.
- `restore(...)` — a plain `String.replace` for each placeholder. `[NAME_1]` can never be found inside `[NAME_10]`, because the `]` comes right after the `1`. Brackets make the placeholders safe.
- `passesLuhn(...)` — from the right, double every second digit, subtract 9 if the result is > 9, add everything up; a real card number gives a sum that ends in 0.
- No `Logger` anywhere: this class has the raw values in memory. Logging here would be the leak.

### Review checklist (look at the agent's diff)

AI and privacy risks first:
- [ ] No logging in `PiiMasker`, not even DEBUG, not even counts.
- [ ] CARD has the Luhn check. Test 5 (fails Luhn → unchanged) exists and passes.
- [ ] Amounts stay unchanged (test 6). An over-eager regex that masks amounts **breaks intake silently**: the model would see `earns [PHONE_1]`.
- [ ] The NAME pattern keeps the cue word and only replaces the name.
- [ ] The known-gap test exists and is honest (it asserts the name is **not** masked, with a comment).
- [ ] `quoteReplacement` is used (or the agent avoided `appendReplacement` in another correct way).

Normal Java:
- [ ] Patterns are `static final` (compiled once).
- [ ] No test expected value is different from the spec table. If the agent wanted to change one, it must have asked you.

### Understand-it checks

**Predict before you run.** Before Prompt 3 runs the tests, write down (in your head or on paper) the masked version of the p1 text:
`My name is Maria Lopez, SSN 123-45-6789, email maria.lopez@example.com, phone 312-555-0147. ...`
Which placeholder gets number 1 in each type? Does "I am employed" get masked? Then compare with the test output.

**One small hand change (you type it, ~5 lines): add DOB (date of birth).**
1. Add `DOB` to the `Type` enum.
2. Add the pattern (US format `MM/DD/YYYY`):
   ```java
   private static final Pattern DOB = Pattern.compile("\\b(?:0[1-9]|1[0-2])/(?:0[1-9]|[12]\\d|3[01])/(?:19|20)\\d{2}\\b");
   ```
   (Simple meaning: month 01–12, slash, day 01–31, slash, a year from 1900 to 2099.)
3. Add one line in `mask(...)`, **after SSN, before CARD**: `result = replace(result, DOB, Type.DOB, 0, originals, s -> true);`
4. Add test 11 yourself: `born 04/12/1985` → `born [DOB_1]`.
5. Run `./gradlew test --tests '*PiiMaskerTest'`. Then **break it on purpose**: change `1[0-2]` to `1[0-1]`, use `born 12/01/1985`, see the test fail and read the message. Change it back.

---

## Step 2 — `PiiMaskingAdvisor` (core code)

### Spec

- **Class:** `com.nitish.underwriting.ai.PiiMaskingAdvisor`, `@Component`, implements `CallAdvisor` **and** `StreamAdvisor`.
- **Order:** `public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 100;` (outside chat memory +200 and tool calling +300). `getName()` returns `"PiiMaskingAdvisor"`.
- **`adviseCall`:**
  1. One new `LinkedHashMap` key sheet per call (a local variable: never a field; the advisor is a singleton shared by all requests).
  2. Mask the text of **every `UserMessage`** in the prompt with the same key sheet. System messages stay as they are (they are ours).
  3. Call `chain.nextCall(maskedRequest)`.
  4. If the key sheet is not empty: restore the text of every generation in the response. **Keep** the `ChatResponseMetadata` (model, usage), each generation's metadata, and the assistant message's tool calls and properties.
  5. Log only: `log.debug("pii masked placeholders={}", count)`. Never text, never the map.
- **`adviseStream`:** return `Flux.error(new UnsupportedOperationException(...))`. Fail closed.
- **Must not:** store the key sheet anywhere, change system messages, drop metadata.

### Prompt 1 (plan mode, with an API check first)

I could check the advisor interfaces in the Spring AI 2.0 docs, but not every method name of the request/response classes. Claude Code can read the real jars on your machine, so it checks them first.

```text
Read CLAUDE.md and the section "Step 2 — PiiMaskingAdvisor (core code)" in notes/week1-day2.md.
Before planning, check the real Spring AI 2.0.x API on this machine: find the spring-ai jars in the Gradle cache
(~/.gradle/caches/modules-2/files-2.1/org.springframework.ai/). Use a -sources.jar if there is one, otherwise javap -public.
Confirm the exact names of: CallAdvisor, StreamAdvisor, ChatClientRequest.mutate(), ChatClientResponse.chatResponse()
and mutate(), Prompt.getInstructions() and how to rebuild a Prompt with new messages, how to copy a UserMessage with new
text, how to rebuild an AssistantMessage with new text while keeping its tool calls and properties, the ChatResponse
constructor or builder that keeps ChatResponseMetadata, and the getOrder() values of MessageChatMemoryAdvisor,
ToolCallingAdvisor and StructuredOutputValidationAdvisor.
List each name with the jar it came from. Then plan the class. Do not edit any file yet.
```

Claude Code will ask permission to run `find`, `unzip` or `javap`. Read each command, then allow it. Reading jars is harmless.

**Read its answer carefully. Two things to look for:**
- The order values. If `StructuredOutputValidationAdvisor` turns out to be **outside** us (a lower number than ours), that's OK: each retry then goes through our masking again, and the same text gives the same placeholders. Ask the agent to explain which one it is.
- Any name that differs from the walk-through below. The real jar wins, not my lesson.

### Prompt 2 (build)

```text
Plan approved. Build PiiMaskingAdvisor only. Small diff. Do not change AiConfig yet.
Then explain in simple English: where the key sheet lives and why, what the order number means for chat memory and
tool calls, and what this advisor cannot see. Run ./gradlew compileJava.
```

### What a good result looks like

- One new file `src/main/java/com/nitish/underwriting/ai/PiiMaskingAdvisor.java`, ~70 lines.
- `adviseCall` shape: **mask → nextCall → restore**. One local `Map`. One `log.debug` with a number.
- `adviseStream` returns an error `Flux`.

### Core walk-through: the expected code

Method names marked ⚠ are the ones Prompt 1 checks in your jars. If your jars say otherwise, the agent uses the jar's names; the logic stays the same.

```java
@Component
public class PiiMaskingAdvisor implements CallAdvisor, StreamAdvisor {

    private static final Logger log = LoggerFactory.getLogger(PiiMaskingAdvisor.class);

    /** Outside chat memory (+200) and tool calling (+300): they only ever see masked text. */
    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 100;

    private final PiiMasker masker;

    public PiiMaskingAdvisor(PiiMasker masker) {
        this.masker = masker;
    }

    @Override
    public String getName() {
        return "PiiMaskingAdvisor";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        Map<String, String> originals = new LinkedHashMap<>();        // the key sheet: this call only

        List<Message> maskedMessages = request.prompt().getInstructions().stream()
                .map(message -> message instanceof UserMessage user
                        ? user.mutate().text(masker.mask(user.getText(), originals)).build()     // ⚠
                        : message)
                .toList();
        ChatClientRequest maskedRequest = request.mutate()
                .prompt(request.prompt().mutate().messages(maskedMessages).build())             // ⚠
                .build();
        log.debug("pii masked placeholders={}", originals.size());

        ChatClientResponse response = chain.nextCall(maskedRequest);
        return originals.isEmpty() ? response : restore(response, originals);
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        return Flux.error(new UnsupportedOperationException(
                "Streaming is blocked: PII masking supports call() only"));
    }

    private ChatClientResponse restore(ChatClientResponse response, Map<String, String> originals) {
        ChatResponse chatResponse = response.chatResponse();
        if (chatResponse == null) {
            return response;
        }
        List<Generation> restored = chatResponse.getResults().stream()
                .map(g -> new Generation(
                        g.getOutput().mutate()                                                   // ⚠
                                .content(masker.restore(g.getOutput().getText(), originals))     // ⚠
                                .build(),
                        g.getMetadata()))
                .toList();
        ChatResponse restoredResponse = new ChatResponse(restored, chatResponse.getMetadata());     // ⚠
        return response.mutate().chatResponse(restoredResponse).build();                         // ⚠
    }
}
```

**Line by line:**
- `implements CallAdvisor, StreamAdvisor` — `CallAdvisor` runs for `.call()`. `StreamAdvisor` is here only to **block** `.stream()` (fail closed).
- `ORDER = HIGHEST_PRECEDENCE + 100` — `HIGHEST_PRECEDENCE` is `Integer.MIN_VALUE`, the "most outer" value. `+100` leaves room for something even more outer later (e.g. a rate limiter in Week 4) and stays outside memory (+200) and tool calling (+300).
- `Map<String, String> originals = new LinkedHashMap<>()` — the key sheet. A **local variable**, so each request has its own, and two requests at the same time never mix their PII. If it were a field, request A's names could be restored into request B's answer. That's a real multi-user data leak.
- `getInstructions()` — all messages in the prompt (system, user, ...).
- `message instanceof UserMessage user ? ... : message` — pattern matching (Java 16+): only user messages are masked; everything else passes unchanged.
- `user.mutate().text(...).build()` — messages are immutable, so we build a copy with the masked text (keeping media and metadata).
- `request.mutate().prompt(...).build()` — same idea for the request: a copy with the masked prompt. The original request object is not changed.
- `log.debug(... originals.size())` — a number only. Even this is DEBUG, so it's off by default.
- `chain.nextCall(maskedRequest)` — hand over to the next advisor (memory, tool calling, validation) and finally the model. Everything after this point only sees placeholders.
- `originals.isEmpty() ? response : restore(...)` — no PII found → nothing to restore → return the response untouched (fast path, and no risk of breaking anything).
- `Flux.error(...)` — a reactive stream that fails immediately. A caller using `.stream()` gets a clear error instead of a silent leak.
- `restore(...)` — rebuild the response from the inside out: new text in each `AssistantMessage` → new `Generation` with the **old** generation metadata → new `ChatResponse` with the **old** `ChatResponseMetadata` (model + usage) → new `ChatClientResponse` (keeping its context). Everything is copied except the text.

### Review checklist

AI and privacy risks first:
- [ ] The key sheet is a **local variable**, not a field.
- [ ] Only `UserMessage`s are masked; the system prompt is untouched.
- [ ] `ChatResponseMetadata` is kept (model + usage). Generation metadata kept. Tool calls on the assistant message kept.
- [ ] No log line contains text, the map, or the prompt. Only the count, at DEBUG.
- [ ] `adviseStream` fails closed (no "TODO: implement later" that just calls `chain.nextStream(...)`).
- [ ] The order constant is explicit and has a comment saying why.
- [ ] The agent told you the real order of `StructuredOutputValidationAdvisor`, and what it means.

Normal Java:
- [ ] Constructor injection, `final` field.
- [ ] No change to `AiConfig` in this step (one class per step).

### Understand-it checks

**Predict before you run (answer in Step 5):**
1. For bench case `c1-clean`, will prompt tokens go **up** or **down** compared with Day 1, and by about how much? (Hint: count the tokens of `Maria Lopez` vs `[NAME_1]`.)
2. What will a caller see if they call `.stream()` on our `ChatClient`?

---

## Step 3 — Wire it as the one door, and prove it (plumbing + tests)

### Spec

- **`AiConfig`:** the existing `ChatClient` bean method gets `PiiMaskingAdvisor` injected and adds it with `.defaultAdvisors(...)`. Move the builder configuration into a **package-private static method** (e.g. `static ChatClient configure(ChatClient.Builder builder, PiiMaskingAdvisor advisor)`), so the test can use the **same** code as production. The fail-fast provider guard stays first, unchanged.
- **`PiiMaskingWiringTest`** (`src/test/java/com/nitish/underwriting/ai/`), no Spring context, no Ollama:
  - a fake `ChatModel` that records the `Prompt` it receives and returns a fixed answer;
  - build the client with `AiConfig.configure(ChatClient.builder(fakeModel), new PiiMaskingAdvisor(new PiiMasker()))`;
  - **test A:** send the bench's p1 text → the recorded prompt contains **none** of `Maria Lopez`, `123-45-6789`, `maria.lopez@example.com`, `312-555-0147`, and **does** contain `[SSN_1]`;
  - **test B:** the fake model answers `{"applicantName":"[NAME_1]"}` → `.call().content()` contains `Maria Lopez` and no `[NAME_1]`;
  - **test C:** `.stream().content()` gives an error (fail closed).
- **`ChatClientGuardTest`** (`src/test/java/com/nitish/underwriting/ai/`): reads every `.java` file under `src/main/java`. Fails if any file **except** `ai/AiConfig.java` contains `ChatClient.builder(`, `ChatClient.create(` or `ChatClient.Builder`. The failure message names the file.
- Expected values in these tests come from this spec. The agent asks before it changes one.

### Prompt 1 (plan mode)

```text
Read the section "Step 3" in notes/week1-day2.md, then read src/main/java/com/nitish/underwriting/ai/AiConfig.java,
ai/PiiMaskingAdvisor.java and privacy/PiiMasker.java.
Plan: the change to AiConfig (keep the fail-fast guard first and unchanged), PiiMaskingWiringTest (tests A, B, C)
and ChatClientGuardTest, exactly as the spec says. Show me the new AiConfig method signatures and how the fake ChatModel
records the prompt. Also list every class in src/main that injects ChatClient today. Do not edit any file yet.
```

### Prompt 2 (build)

```text
Plan approved. Make the AiConfig change and write both tests. Small diff. Do not change any other main class.
Run ./gradlew build and show me the result, including the Day 1 tests.
```

### What a good result looks like

- `AiConfig`: the bean method still calls the provider guard first; a new static `configure(...)` method has `.defaultAdvisors(piiMaskingAdvisor)` and `.build()`.
- Two new test classes: `PiiMaskingWiringTest` (3 tests), `ChatClientGuardTest` (1 test).
- `./gradlew build` green, **including** all Day 1 tests and older tests (`AiProviderGuardTest`, `StartupFailFastTest`, `UnderwritingToolsTest`, ...).
- The list of classes that inject `ChatClient`: you should recognize `IntakeExtractionService` (Day 3), `AssistantService` (Day 4) and `IntakeAgent` (Day 1). All of them now get masking without one line changed.

### Review checklist

- [ ] The wiring test calls **`AiConfig.configure(...)`**, the production method. A test that builds its own `ChatClient.builder(fake).defaultAdvisors(...)` would prove nothing about production.
- [ ] Test A checks the **recorded prompt** (what the model received), not the text we sent.
- [ ] The guard test really reads files from `src/main/java` (try it: Step 3 understand-it check).
- [ ] The fail-fast guard in `AiConfig` is still the first thing in the bean method. Agents like to "tidy up" and move it.
- [ ] No test was weakened (e.g. a Day 1 assertion changed to make the build green). If any old test file is in the diff, ask why.
- [ ] `StartupFailFastTest` still passes: the context still fails fast without a profile.

### Understand-it checks

**Break the one door on purpose (2 minutes, by hand):** in `IntakeExtractionService` (Day 3), add a field `private final ChatClient.Builder spare = null;` (with the import). Run `./gradlew test --tests '*ChatClientGuardTest'`. It must fail and name the file. Remove the line. Run it again: green.

---

## Step 4 — Run it: bench + log check

The log check needs the app's log in a file. Start the app with the **local** profile **and a log file** (Git Bash, window 1):

```bash
./gradlew bootRun --args='--spring.profiles.active=local --logging.file.name=build/app-w1d2.log'
```

(`--logging.file.name` tells Spring Boot to also write the log to this file. `build/` is ignored by Git, so the log is never committed.)

Window 2: one warm-up call (cold model load), then the bench:

```bash
curl -s -X POST 'http://localhost:8080/api/intake/applications' -H 'Content-Type: application/json' \
  -d '{"text":"My name is Maria Lopez, SSN 123-45-6789. I earn 85,000 dollars a year."}'
bash scripts/bench-w1d2.sh run qwen3-4b
```

Expected from the warm-up: `"applicantName":"Maria Lopez"` (restored!), no `[NAME_1]` anywhere, status `MISSING_INFO` (the text has no loan amount).

Then stop the app (Ctrl+C), start it with **openai** and the **same** log file (Spring Boot appends to it):

```bash
./gradlew bootRun --args='--spring.profiles.active=openai --logging.file.name=build/app-w1d2.log'
```

Window 2:

```bash
bash scripts/bench-w1d2.sh run openai
bash scripts/bench-w1d2.sh report
```

**The bench (8 cases, your Day 1 default mode):** the 6 Day 1 cases (now masked) + `p1-all-pii` (name, SSN, email, phone) + `p2-card` (a card number). Two new grades:
- `PLACEHOLDER-LEAK`: a `[TYPE_n]` reached the client → restore is broken, or the model changed the placeholder.
- `NAME-WRONG(x)`: values right, but the restored name is wrong (e.g. the model returned `[NAME_1` without the bracket).

`RESULTS.md` also prints your **Day 1 row for the same mode**, so you can compare "without masking" vs "with masking" side by side.

**Log check, by hand (the verify script does it too):**

```bash
grep -nE 'Maria Lopez|123-45-6789|maria\.lopez@example\.com|312-555-0147|4111 1111 1111 1111' build/app-w1d2.log
```

(`grep -n` prints matching lines with line numbers. `-E` allows `|` = "or". `\.` = a real dot.) **Expected: no output.** Any line printed is a PII leak into logs: find which class wrote it.

---

## Step 5 — Read your results

Answer for yourself, and send me the answers in the review:

1. Compare PASS counts: Day 1 row vs Day 2 row, same model and mode. Did masking make extraction **worse**, the same, or better?
2. Any `PLACEHOLDER-LEAK` or `NAME-WRONG`? Open the JSON. What did the model do with the placeholder?
3. Your token prediction from Step 2: compare `Avg prompt tok` Day 1 vs Day 2. Were you right? (Masking changes a few tokens per value. It's not a cost problem; say so with your number.)
4. `c5-inject`: same result as Day 1? (Masking should not change it. If it did, that's interesting; tell me.)
5. Did the log check find anything?

If extraction got worse because the small model mishandles placeholders, **don't fix it alone**. Bring the JSON to the review. That's a real trade-off (privacy vs quality) and it gets a `DECISIONS.md` entry.

---

## Step 6 — Read: the core code, questions with answers

You don't write anything here. Good way to use it: read the question, say your answer out loud, then read mine.

**1. What do we mask, how do we find it, and in which order?**
Order: EMAIL → SSN → DOB → CARD → PHONE → NAME. The first five have a fixed shape, so a regex (a text pattern) finds them.
CARD also needs the Luhn check (a checksum that real card numbers pass), so a normal order number is not masked.
NAME has no fixed shape. We find it only after a cue (a signal) such as "my name is" or "I am".
CARD runs before PHONE, so a piece of a card number is never taken for a phone number.

**2. Where does the key sheet live, and why not in a field?**
It is a local variable (`originals`) in `PiiMaskingAdvisor.adviseCall`. Spring creates only one advisor object, and all requests
share it. With a field, Maria's name could be written into Tom's answer. A local variable belongs to one call and is then gone.

**3. What does the order number do for chat memory and tool calls?**
A lower number is further outside: first on the way in, last on the way out. Masking is +100, memory is +200, tool calling is +300.
So memory saves `[NAME_1]`, not "Maria Lopez", and the tool rounds also see only masked text.

**4. What can the advisor NOT see?**
(a) Tool results: they are added further inside, after masking ran. Today they are only scores. A tool that returns a name must
mask it itself. (b) Calls that don't use our `ChatClient`, for example code that calls `ChatModel` directly.
The guard test does not look for direct `ChatModel` use.

**5. How does restore work, and what must not get lost?**
It looks for each placeholder in the answer and puts the original value back. Then we must build a new response object, because
the old one can't be changed. We must copy the model name, token usage, finish reason and tool calls. If we forget them,
nothing crashes, but the token count is lost, and later the cost numbers are wrong.

**6. What if the model changes the placeholder?**
This really happened. In 2 cases (c3 and p2), qwen3:4b returned `NAME_1` without brackets. An exact search for `[NAME_1]` found nothing,
so the client got `applicantName: "NAME_1"` (in p2 even with status `VALID`). gpt-5.4-mini kept the brackets. Fix: restore also accepts the
placeholder without brackets. Lesson: a placeholder that comes back from a model is model output, so don't trust its exact form.

**7. How do we know there is no second door?**
`ChatClientGuardTest` reads all source files and fails if any class except `AiConfig` builds a `ChatClient`.
`PiiMaskingWiringTest` uses the real `AiConfig.configure` with a fake model that records what it received.

**8. Which gaps do we know about?**
Names without a cue ("please contact Daniel Kim"), an SSN without dashes, addresses, and dates such as "April 12, 1985".
In the chat assistant, `[NAME_1]` can mean two different people in two turns, because each call has its own key sheet.
Loan and income amounts are not masked on purpose: the model needs them.

---

## Step 7 — Verify, commit, push

```bash
./gradlew build
git add -A
git status            # only today's files? no .env? no build/app-w1d2.log (build/ is ignored)?
git commit -m "Week 1 Day 2: PII masking advisor as the one door, wiring + guard tests, bench"
git push
git ls-remote origin  # your new commit hash must be there
bash scripts/verify-w1d2.sh
```

If gitleaks blocks the commit because of a fake test value (the Visa test card `4111 1111 1111 1111` can look like a card to scanners): **don't** use `--no-verify`. Show me the gitleaks message; we'll decide together whether the test file needs an allowlist entry for exactly that value.

`FAIL` → fix before review. `WARN` → push, but tell me.

**Send me for the review:** Day 1 *and* Day 2 commit hashes + verify summary lines, both `RESULTS.md` files, `schema.json`, your Step 5 answers, and anything surprising from the agent's API check in Step 2.

---

## Interview questions (with answers)

**Q1. How do you keep customer PII away from the LLM provider?**
A: Data minimization at one door. Every model call in the app goes through one `ChatClient` bean with a Spring AI advisor that tokenizes PII before the call (`Maria Lopez` → `[NAME_1]`) and restores it in the response. The key sheet is a local variable, per request, never stored. A guard test fails the build if any class builds a second `ChatClient`, and a wiring test with a fake model proves that the provider receives only placeholders. For data residency, we also have a local model profile and Bedrock in Week 4.

**Q2. Why tokenization and not simple redaction?**
A: Intake must return the applicant's real name. With redaction the model would return `***`. With reversible placeholders the model copies `[NAME_1]` like any other value, and we restore it after the call. The model does its job without ever seeing the name.

**Q3. What does your masking miss?**
A: Names without a cue word ("please contact Daniel Kim"): regex can't tell a name from a word. That needs NER, which is a later decision; a test documents the gap. Also: SSNs without dashes, non-US phone formats, addresses. And by design we don't mask amounts: the model needs them, so financial data still goes to the provider. Masking reduces risk; it doesn't remove it.

**Q4. Why an advisor and not masking in each service?**
A: It's a cross-cutting concern, like a servlet filter or a transaction aspect. Three services already call the model, and every future agent will too. If each one must remember to mask, one will forget. With the advisor as a default on the only `ChatClient`, masking is a property of the door, not of each caller.

**Q5. Your advisor runs outside chat memory and tool calling. What can it NOT see?**
A: Anything inner advisors add during the call: tool results added inside the tool-calling loop never pass our masking step. Today they're credit scores, not names, but a tool that returns PII would bypass the door. Then I'd mask in the tool or add an inner advisor. And streaming: `.stream()` uses a different interface, so our advisor implements it only to fail closed.

**Q6. Why is the key sheet a local variable?**
A: The advisor is a singleton shared by all requests. A field would be shared state: under concurrent load, request A's names could be restored into request B's response, which is a cross-customer data leak. A local variable gives each call its own key sheet, and it disappears when the call ends.

**Q7. How do you prove the masking works, beyond "the code looks right"?**
A: Three ways. A unit test suite for the masker, including false positives (amounts, non-Luhn numbers) and the documented gap. A wiring test that uses the production configuration with a fake `ChatModel`, which records exactly what the provider would receive. And an end-to-end bench + log scan: 8 cases on two models, checking that names come back correctly, no placeholder leaks, and the app log contains none of the fake PII.

**Q8. You now let a coding agent write your AI code. How do you make sure you understand it?**
A: Plan first, then small diffs, one class at a time. I write the spec and own the tests' expected values; the agent must ask before changing a test. For core code I check the agent's version against a reference walk-through, study a question-and-answer review of it, and once a week I rebuild one core piece from memory without AI. Every correction I make goes into `DECISIONS.md`.

---

## Warm-up answers

1. Only the **schema check** may send an error back (the model made a format mistake). Bean Validation and business rules must not: their failures are facts from the applicant. Sending "must be ≤ 360" back would make the model silently change the customer's data.
2. In native mode the schema leaves the prompt text, so **prompt tokens go down**. Same tokens in PROMPT and NATIVE = the flag was silently ignored. Measure, don't trust config.
3. Only the **last user message and the final answer**, not tool messages. Today that matters again: memory sits **inside** our masking advisor, so what it stores is masked.
4. If a hook crashes or doesn't run, the action is **allowed**, not blocked. So a broken hook looks exactly like a working one until you see it fire. Today's advisor does the opposite for streaming: it **fails closed**.

---

## Not covered today (on purpose)

- **NER for names** (OpenNLP, Presidio): a heavier dependency. Week 4 hardening, if the eval shows the regex gap matters.
- **Tool results and PII**: no tool returns PII yet. If one does, mask it in the tool.
- **Chat memory across turns**: placeholders are per call. In the assistant (Day 4), `[NAME_1]` in turn 1 and turn 2 can mean different people. Not a leak, but a quality issue if names matter in a conversation. Noted for Week 3.
- **Traces**: Week 4 adds tracing; the rule "no prompts or PII in trace data" starts there.
- **Advisor chain for metrics and the injection guardrail**: Week 4 moves them into the same chain.

**Next:** Week 1 Day 3: eval set (10 hand-labelled applications) + scoring test + token-budget guard. Start a new chat and type `Week 1 Day 3`.

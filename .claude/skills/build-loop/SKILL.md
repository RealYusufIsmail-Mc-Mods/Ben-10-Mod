---
name: build-loop
description: How work on the Ben 10 mod is split between models. Opus plans and reviews, Sonnet writes the code, Haiku scouts and checks diffs, and Gemini gives a cross-family or image review. Use before starting any feature, alien batch, boss, bug fix or release item in this repo, when someone says "build", "implement", "add", "next item", "delegate", or when deciding who should write code.
---

# Build loop

Opus (the session root) **does not write feature code** in this repo. It plans, writes the brief, integrates, reviews and verifies. Sonnet writes the code. A one-line fix the root spots while reviewing is the only exception.

## Seats

| Step | Who | How |
|---|---|---|
| Scout | Haiku 5.5, `low` | `Agent` with `model: "haiku"`, read-only. Find files, existing patterns, and test wrappers. Return paths and line numbers, not file dumps. |
| Plan | Opus (root) | Read the roadmap section and the scout notes, then write the brief below. For a boss, a dimension or a vehicle, run a fresh read-only Opus `Plan` agent first. |
| Build | Sonnet 5.5, `medium` (`high` for networking, saved data, new keybinds/packets or a dimension) | `Agent` with `model: "sonnet"`, `isolation: "worktree"`, `run_in_background: false`. One builder at a time. |
| Diff check | Haiku 5.5, `low` | Checks the builder's diff against the brief's acceptance list, item by item. |
| Review | Opus, `high`, fresh read-only agent | For anything touching `IPlatformHelper`, networking, saved data, death/damage hooks or both loader entry points. |
| Cross-family review | Gemini (`antigravity` / `gemini-4-neon`, `thinking_level: high`) | Optional second opinion on a risky diff, run after the Opus review. Use the Gemini recipe below. |
| Image review | Gemini, `thinking_level: medium` | One alien preview PNG or in-game screenshot per run, checked against the character brief. |

Build Sonnet escalations once: one targeted follow-up, then Opus `high` as the builder.

## Builder brief (copy and fill)

```
Goal: <one sentence>. Issue #<n>.
Worktree base: t3/2.2.0-original-series (or the current release branch). Do not commit, push, or touch other branches.
Read first: CLAUDE.md, docs/multiloader.md, <roadmap section>, <files the scout found>.
Rules: game logic in common; loader hooks only in BenTenModForge/BenTenModFabric (or IPlatformHelper);
register through RegistrationProvider; assets only in common; aliens via tools/alien-gen (skill alien-assets);
lang strings in forge/.../ModEnLangProvider then :forge:runData.
Acceptance:
- [ ] <item>
- [ ] GameTest in common/.../GameTestChecks + wrappers in ForgeGameTests and FabricGameTests
Verify (JDK 21, one Gradle run at a time):
  export JAVA_HOME="$(/usr/libexec/java_home -v 21)" GRADLE_USER_HOME="<shared gradle home>"
  ./gradlew :forge:runData && ./gradlew build && ./gradlew :forge:runGameTestServer && ./gradlew :fabric:runGameTestServer
Return: STATUS (completed|blocked|needs-input), summary, files changed, each command with its result
(including "All N required tests passed"), risks, next action.
```

## After the builder returns

1. Read `git status`, the diff, and the test output yourself. A claim without output isn't done.
2. Run the Haiku diff check, then the Opus review where the table requires one.
3. Anything visual (models, animations, screens, HUD, particles) still needs `runClient` on both loaders. Write it as "needs a client check" in the handoff, not as done.
4. Update `docs/HANDOFF.md` (skill `handoff`) and the roadmap status row.

## Gemini recipe (lessons from T3 threads, 2026-12-07)

- **Paste the content into the brief**: the diff, the acceptance criteria, the fact sheet. A Gemini child that had to read 18 files itself went silent for 15 minutes, and T3 killed the turn. The same review with the content inline finished in about 3 minutes.
- Say "Read only. Do not edit files, run commands or look anything up." Ask for **JSON only** with a fixed shape, e.g. `{"verdict": "pass|fix", "findings": [{"file", "line", "severity", "problem", "fix"}]}`.
- Gemini can only open files in the parent checkout and `/Users/yusufismail/.t3/userdata/attachments`. A builder's worktree (`.claude/worktrees/agent-*`) is out of reach, so copy images to `attachments/ben10-previews/` first (lesson 2026-12-08). Ask for `{"verdict":"error"}` when it can't open the file, rather than a guess.
- Keep each run small: one diff, or one image. Split anything bigger into separate `delegate_task` calls.
- If it fails or times out, retry once with the content inline. Never fall back to the `gemini` CLI or another provider.
- Gemini findings are evidence. Tests and the Opus review decide.
- Send only this repo's code and art. Never send secrets or `.env` files.

## Machine limits

The Mac runs short of memory (the RAM guard hook warns at pressure 2). Run one agent and one Gradle build at a time, and start long Gradle runs with `run_in_background`. Point every worktree at one shared `GRADLE_USER_HOME`, so each one doesn't download its own copy of the cache.

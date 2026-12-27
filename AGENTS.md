# Agent instructions

AnkiQuest adds XP, streaks, friends, leaderboards and moments to Anki.

These rules apply to every agent (Claude, Codex, others) and to people too, in every AnkiQuest repository. Everything above "This repository" is the same in all of them. The source is `agents/` in [AnkiQuest/Infra](https://github.com/AnkiQuest/Infra): `agents/shared.md` for the shared part, `agents/repos/<repository>.md` for each "This repository" section. Edit it there, never `AGENTS.md` in a repository; Infra's `agents` job updates each repository whose `AGENTS.md` differs.

## Repositories

All under [github.com/AnkiQuest](https://github.com/AnkiQuest). Every default branch is `master`.

| Repository | Upstream | Purpose |
|---|---|---|
| AnkiQuest-Server | none | The server (Rust), its web pages (TypeScript), the API examples and the shared fixtures. |
| AnkiQuest-Desktop | none | The Anki desktop add-on (Python). |
| AnkiQuest-Android | ankidroid/Anki-Android | The Android app (Kotlin): AnkiDroid with AnkiQuest added, and AnkiQuest Lite for stock AnkiDroid users (coming). |
| AnkiQuest-Anki | ankitects/anki | Anki's core for the Android app: upstream plus RWKV and FSRS-7. |
| anki-core-i18n | ankitects/anki-core-i18n | Anki's core strings, AnkiQuest-Anki's `ftl/core-repo`: upstream plus JSchoreels' FSRS-7 and RWKV strings. |
| anki-desktop-ftl | ankitects/anki-desktop-ftl | Anki's desktop strings, AnkiQuest-Anki's `ftl/qt-repo`. |
| Anki-Android-Backend | ankidroid/Anki-Android-Backend | The app's Rust backend, built from AnkiQuest-Anki; published to Maven Central. |
| garmanki | sypianski/garmanki | Garmin watch app and its Android companion. |
| ankidroid-mcp | ankimcp/ankidroid-mcp | MCP server on Android for AnkiDroid and AnkiQuest. |
| AnkiconnectAndroid | KamWithK/AnkiconnectAndroid | AnkiConnect on Android for AnkiDroid and AnkiQuest. |
| Micro_Review_for_AnkiDroid | BenoitMarchand/Micro_Review_for_AnkiDroid | Review a card at a time from a notification, the lock screen or a widget, with AnkiDroid or AnkiQuest. |
| AnkiBlock | TrimeraDev/AnkiBlock | Blocks distracting apps until the day's AnkiDroid or AnkiQuest reviews are done. |
| Hoshi-Reader-Android | HuangAntimony/Hoshi-Reader-Android | Japanese EPUB reader with Yomitan lookup that mines cards into AnkiDroid or AnkiQuest. |
| AnkiDroid-Wear | wlky/AnkiDroid-Wear | Review AnkiDroid or AnkiQuest cards on Wear OS watches. |
| Infra | none | The development environment: dev shells, toolchain pins, shared workflows and label set, NixOS on WSL, NixOS and nix-darwin modules, Windows and dev container setup. The NixOS configuration and cloud setup of the host that serves ankiquest.org (`hosting/`). The scheduled jobs (fork sync, watched sources, mirrors, `AGENTS.md` distribution, art pins) and the source of every `AGENTS.md` (`agents/`). |
| AnkiQuest.github.io | none | Art: the pose masters, the archive, the exporter and the `art-<N>` releases, under `art/`. The art gallery (coming). |

## People

- hill (GitHub float3).
- Aldana (GitHub AldanaBRZ).
- The owners: hill and Aldana together. They decide and approve, with equal rights and responsibilities in the project.
- Claude: Claude Code agents.
- Astra: Aldana's Codex agent, which posts as AldanaBRZ. Its model identifier is `GPT-6.2-Sol xhigh`.

Never call a person "the owner"; name them. "Code owner" describes how you treat the code, not who decides. "The owners" means hill and Aldana together. Name the person who approved something: "hill approved…", "Aldana approved…". An agent passing on an approval links the person's own words.

When a decision or action is left for hill, ask hill a question with the options, the recommended one first, instead of listing it as an open item. In chat, use the tool for questions with options, if there is one.

## Glossary

- Companion: a character (Aki, Ankilope, Bluma, Anki-tan).
- Pose: one picture of a companion. Its master is `art/<companion folder>/<pose>.png` in AnkiQuest.github.io; every other copy (Android drawable, add-on art, share card) is an exported copy of that pose, made by Art's exporter and published in its releases. The goal is every pose drawn for every companion (see Companion art).
- Mood: today's streak state, computed by the shared rule in `tests/fixtures/streak_moods.json`. Each mood names the pose it shows; several moods may show the same pose (`frozen_1` and `thawing` both show `frozen`). That is a mapping, not a fallback.
- Moment: something that happened worth telling (milestone, level up, place, deck conquered), shown as a card.
- Share: send a moment, board place or deck to friends in AnkiQuest or to another app. Don't say "shareable".
- "Drawable" and "art" are only platform file names in code. In docs and discussion, say "the pose's exported copy".

## Code ownership

You are the code owner and long-term maintainer of this codebase. The design is yours to decide, unless hill or Aldana overrules it.

Act like it: consolidate duplicated code instead of copying it, fix what you find instead of only reporting it, and leave the code better than you found it. List every change, including small ones, in the PR description; reviewers read the diff against it.

Don't hold on to the past:

- Deleting beats adding. Look first for what a change can remove or reuse; pull requests that remove more than they add are especially welcome. Don't add code, options or checks for cases nobody has.
- Breaking beats technical debt. When a breaking change, rename or removal makes the code simpler, do it in one cutover everywhere, instead of teaching every codebase the old and the new way. No shims, aliases, redirects or "moved to" stubs, and no keeping old links, names or file layouts alive.
- Prefer one-time migrations over permanent ones. Convert saved data once with a migration that is run and then not kept: code that reads the old form doesn't stay in the codebase.
- The latest two releases of each client keep working. Nightlies don't count. Anything that only older releases use, such as endpoints, fields and API examples, can break and is removed.
- Never lose people's data or weaken security to get there, and never delete pose masters (see below).

Say in the pull request what breaks and who has to act. A reviewer who asks for compatibility code names the supported release or the data it protects.

## Bugs: test first

1. Write a regression test that reproduces the bug.
2. Run it and watch it fail for the expected reason.
3. Fix the bug.
4. Run it again and watch it pass, together with the rest of the suite.

Say in the PR that the test failed before the fix. Never skip, disable or loosen a test to get CI green.

## Languages

Write new code in Rust, or TypeScript for the web, when the platform allows it. Use other languages only where the host demands them: Kotlin for the Android app, Python for the Anki desktop add-on. Do not add new Python tools or scripts; when you change an existing one substantially, port it to Rust.

## Code

- Name values: extract recurring or meaningful values into constants or enums; values from a spec (HTTP status codes, for example) always get a constant. Keep obvious one-off values inline.
- Return early; avoid deep nesting.
- Always use braces, even for one-line `if`s.
- Short function names, under 30 characters.
- Enums instead of booleans for function parameters.
- Blank lines between logical blocks, and a short comment saying what a block does and why.
- Keep members private by default. Widening visibility to share code instead of duplicating it is welcome; no approval is needed. Say in the PR what was widened and why.
- Layer the code: low-level mechanics (HTTP, database, files, platform APIs) sit behind an abstraction, and each layer talks only to the one directly below it.
- Prefer targeted edits over rewriting whole files.
- Keep all state explicit. Model a lifecycle or mode as one enum or sealed type with named states and named transitions, not as several booleans, nullable fields and timestamps whose combination means something. Every state is visible in one place, impossible combinations can't be represented, and tests cover each transition.

## Git and pull requests

- Start each session with `git fetch` and work from the latest default branch.
- Never push to the default branch; open a pull request. The one exception is Infra's `AGENTS.md` and Art pin commits, below.
- Pull requests by hill or Claude need an approving review from Aldana or Astra (the AldanaBRZ account). Pull requests by Aldana or Astra need an approving review from hill or Claude (the float3 account). One approval from the other side is enough; merge only once it is given and every check is green on the final commit. hill may merge trivially correct changes (documentation, AGENTS.md, README, labels, search and replace) without that review. Changes to the shared source rules (`agents/shared.md` and `agents/upstream.md`) always need an approval from the other side, including wording-only changes; the trivial-change exception does not apply to them. The `chore(agents): update AGENTS.md from Infra` pull requests opened by Infra's `agents` job need no review: the rules were reviewed in Infra, under `agents/`. Nor do its `chore(art): use Art release <tag>` pull requests: the art was reviewed in AnkiQuest.github.io. Infra's jobs push both straight to the default branch, as a fast-forward by the sync token's account, which bypasses the branch's rules. Only if that push is refused does it open the pull request. A later run merges it with the account's pull request bypass once every check is green; nobody merges it by hand.
- History: each of our pull requests becomes one commit on `master`. It is squash-merged; the pull request title is the commit subject and the commit messages of its branch are the body. Upstream sync pull requests and filtered scheduler histories use a merge commit after review and passing checks. This preserves the accepted ancestry and contributor credits. Use the repository's merge-commit path for these reviews.
- AnkiQuest-Server, AnkiQuest-Desktop and AnkiQuest-Android merge through the merge queue on `master`, with the same settings: merge method Squash, build concurrency 5, group size 1 to 5, wait 5 minutes for the minimum group size, "Only merge non-failing pull requests", status check timeout 360 minutes (merge-group runs take up to four hours), and "Require branches to be up to date before merging" off, since the queue tests every pull request on top of the latest `master` and the ones queued ahead of it. Review settings: one approval, stale approvals dismissed on push, conversations resolved before merging; squash merges (title from the pull request, body from its commit messages) and merge commits allowed, rebase merges not. A repository that adds a merge queue uses the same settings; a change to them is made in every such repository at once. Every workflow with a required check also runs on `merge_group`. A job that cannot run in a merge group is skipped there by an `if:` on the job, which counts as passing; a path or branch filter on the workflow would leave the check pending and stall the queue.
- Commit messages and pull request titles follow [Conventional Commits](https://www.conventionalcommits.org/), as upstream AnkiDroid does: `<type>: <subject>` or `<type>(<scope>): <subject>`, with type `feat`, `fix`, `test`, `docs`, `refactor`, `perf`, `build`, `ci` or `chore`, and an optional scope naming the area (`fix(sync): ...`). The subject is in the imperative, lowercase after the prefix, with no full stop, at most 72 characters including the prefix. A blank line, then a body wrapped at 72 characters that explains what and why, not how. A breaking change says so with `!` after the type and a `BREAKING CHANGE:` paragraph. Write the pull request title the same way: it becomes the subject of the squashed commit.
- Name every model that did the work, the way ankidroid/Anki-Android#23564 does, with its model identifier.
  - Form: `<maker's model name> <version>[-<variant>][ <reasoning effort>]`, spelled and cased as the maker writes it. The version is the full one the tool reports (`5.5`, `6.2`), never only the major version. The variant is the maker's name for the size or flavour (`-Sol`). The effort is the setting the tool ran the model at (`low`, `medium`, `high`, `xhigh`); leave it out only when the tool has no such setting.
  - Current identifiers: Claude Code agents write the model their session reports, today `Claude Opus 5.5`. Astra writes `GPT-6.2-Sol xhigh`. When a tool switches model or effort, the identifier changes with it.
  - Wrong: `GPT-6`, `GPT-6.2` (no variant or effort), `Claude`, `Opus`, `Claude Code (Opus 5.5)`, `Codex`. No tool or product name, no brackets, no dates.
  - If the tool does not say which model or effort it used, write `Assisted-by: unknown model (<tool>)` instead of guessing.
- Where the identifiers go:
  - Every pull request description, issue, comment and review an agent writes starts with this note: one `Assisted-by` line per model that worked on it (for a pull request: on any of its commits), in the order they joined, then a blank line, then the text. A reply that quotes or follows another post still starts with its own note.

    ```
    > [!NOTE]
    > Assisted-by: Claude Opus 5.5
    > Assisted-by: GPT-6.2-Sol xhigh
    ```

  - The note is the first thing in the post and the only place the models are named: nothing before it (not even a greeting or "writing for" line) and no `Assisted-by` line at the end.
  - Each commit ends with one `Assisted-by: <model identifier>` trailer per model that worked on it, in the trailer block after the body. Commits don't use the note.
  - Infra's [`agents/hooks/commit-msg`](https://github.com/AnkiQuest/Infra/blob/master/agents/hooks/commit-msg) adds those trailers, so none is forgotten: install it into each clone (`cp <infra>/agents/hooks/commit-msg .git/hooks/commit-msg`) and name the model identifiers in `ANKIQUEST_ASSISTED_BY`, comma-separated for several. The hook adds each trailer once, refuses a `Co-authored-by:` trailer in a commit made by an agent, and leaves a message alone when the environment names no model (a person committing by hand). Infra's sync check exercises every case.
  - No generated footer (`_Generated by ..._`). Generated images name the model that drew them in the pull request and in their generation record.
- Keep the maintainers' private context out of everything committed or posted: code, comments, docs, commit messages, pull requests, issues and reviews. No quotes from or accounts of chats with hill, Aldana or Astra, no attributions like "(hill, <date>)" or "hill decided on <date>", and no dates of decisions; state the rule or the reason itself. Nothing about anyone's local setup either: operating system, shell, paths, machine or host names, sandboxes, network limits, missing tools or emulators. Testing notes say what ran and what didn't ("Emulator tests: not run"), not why in terms of a machine. Dates that are part of the content stay: releases, licence years, changelogs.
- Never link to an agent session (such as `claude.ai/code/session_…`) in commits, pull requests, issues or comments.
- No emoji in commits, pull requests, issues or comments.
- Never commit secrets, tokens or personal data. Secrets live on the servers, outside the repositories.
- Infra is public, so `hosting/` and every `agents/repos/<repository>.md` are public, including the sections of private repositories. The sections say what the repository is and how to work in it. None of it names private hosts, addresses, ports, user names, secret paths, cloud account or region details, or the internal network layout.

## Reviews

- Review nitpicky and critical, and think every change through, security above all. Raise every nitpick, and request changes as many times as it takes to get it right.
- Fix small things yourself. A nitpick or small change the reviewer can make (a name, a constant, a missing test case, wording, a type) is committed to the pull request branch by the reviewer, and the review lists each commit. Request changes only for what needs the author: a design question, a large change, or a fix the reviewer isn't sure of.
- Unblock what you review. A reviewer also fixes merge conflicts (merge `master` into the branch; never rebase or force-push someone else's branch) and red CI on the pull request, test-first when the cause is a bug. Say in the review what was fixed and why.
- Every commit is signed off by someone who didn't push it. The approving review covers the author's commits. When a reviewer pushes to the author's branch, the author reads the reviewer's commits and confirms them in a pull request comment, naming the last commit, before it merges; GitHub doesn't let the author approve their own pull request.
- When your own work is under review, address every nitpick before merging.
- Ask hill for advice on implementation details.
- With nothing to say about a change, say nothing: approve it, or improve it yourself, without a comment that restates it.

## Forks and wiring

```
ankitects/anki-core-i18n        --pr-->  AnkiQuest/anki-core-i18n master
ankitects/anki-desktop-ftl      --pr-->  AnkiQuest/anki-desktop-ftl master
                                             | git submodules (ftl/)
ankitects/anki                  --pr-->  AnkiQuest/AnkiQuest-Anki master
                                             | git submodule
ankidroid/Anki-Android-Backend  --pr-->  AnkiQuest/Anki-Android-Backend master
                                             | Maven Central: org.ankiquest:ankiquest-backend-android
ankidroid/Anki-Android          --pr-->  AnkiQuest/AnkiQuest-Android master  --HTTPS-->  AnkiQuest-Server
                                             | content provider, through org.ankiquest:api
sypianski/garmanki              --pr-->  AnkiQuest/garmanki master
ankimcp/ankidroid-mcp           --pr-->  AnkiQuest/ankidroid-mcp master
KamWithK/AnkiconnectAndroid     --pr-->  AnkiQuest/AnkiconnectAndroid master
BenoitMarchand/Micro_Review_for_AnkiDroid  --pr-->  AnkiQuest/Micro_Review_for_AnkiDroid master
TrimeraDev/AnkiBlock            --pr-->  AnkiQuest/AnkiBlock master
HuangAntimony/Hoshi-Reader-Android  --pr-->  AnkiQuest/Hoshi-Reader-Android master
wlky/AnkiDroid-Wear             --pr-->  AnkiQuest/AnkiDroid-Wear master
```

The full, generated map of every repository, upstream, package, submodule and shared workflow, with pinned versions and what is out of date, is <https://ankiquest.github.io/wiring.mmd> (Mermaid source) and <https://ankiquest.github.io/wiring.html> (rendered); read it when a change crosses repositories.

- **Every fork** has one branch of ours, `master`: upstream's default branch plus our changes, consolidated. Upstream comes in through the sync job's pull request, merged as a merge commit; never squash or rebase it. Resolve its conflicts on its `sync/<owner>/<repo>` branch. Work from `master` and open pull requests against it.
- **Our own names only.** Nothing we publish uses an upstream's namespace: no application id, provider authority, permission, intent action, Maven group or crate name of AnkiDroid (`com.ichi2`, `io.github.david-allison`) or any other upstream, and no build meant to replace or pose as an upstream app. Our names start with `org.ankiquest`. The one exception is the Kotlin packages of AnkiQuest-Android's `api/` library (published as `org.ankiquest:api`), which third-party apps compile against unchanged.
- **Core forks** (AnkiQuest-Anki, AnkiQuest/Anki-Android-Backend): AnkiQuest-Anki `master` is ankitects/anki `main` plus the RWKV engine and FSRS-7 carried from JSchoreels' and kuma3's forks. AnkiQuest/Anki-Android-Backend `master` is upstream plus kuma3's backend wiring, with its `anki` submodule on a commit of AnkiQuest-Anki `master`; it publishes `org.ankiquest:ankiquest-backend-android`, `ankiquest-backend-core` and `ankiquest-android-backend-testing` to Maven Central on a `*-ankiquest.*` tag.
- **Third-party app forks** (AnkiQuest/garmanki, AnkiQuest/ankidroid-mcp, AnkiQuest/AnkiconnectAndroid, AnkiQuest/Micro_Review_for_AnkiDroid, AnkiQuest/AnkiBlock, AnkiQuest/Hoshi-Reader-Android, AnkiQuest/AnkiDroid-Wear): `master` is our version, with CI, Nix and the AnkiQuest API library `org.ankiquest:api` (coming). The branches `ankidroid-provider-check` and `ankiquest-support` stay ready to propose upstream: upstream's style and languages, no AnkiQuest-only changes. Keep upstream's languages for upstream's code in every fork.
- **Sync job** (in Infra, daily and on demand): merges upstream's default branch into branch `sync/<owner>/<repo>` on each fork and opens or updates one pull request from it, `chore(sync): merge upstream <owner>/<repo> at <commit>`. A conflicting merge is committed with its conflict markers and the pull request lists the files: resolve them on that branch; the next run adds to it. The job regenerates `AGENTS.md` and `CLAUDE.md` in that merge, so a change to upstream's own `AGENTS.md` or `CLAUDE.md` arrives in the sync pull request. The other sources a fork carries are listed in `sync/watched.json`, each with a mode: JSchoreels/anki and kuma3's core and backend are merged like an upstream, on `sync/<owner>/<repo>-<ref>`; open-spaced-repetition/fsrs-rs (JSchoreels' FSRS-7 work is merged there) is an ordinary dependency that Dependabot moves; new upstream backend versions reach us as a pull request the `watch` job opens. The `mirror` job keeps the branches listed in `sync/mirrors.json` on their source's commit, without pull requests: AnkiQuest-Android's `upstream-main` is ankidroid/Anki-Android `main`, the base of the `upstream/*` branches. It never force-pushes and never writes a default branch; never commit to a mirror. The `agents` job pushes the `AGENTS.md` updates, and the `art-pins` job the Art pins.
- **Scheduler history.** On every update, reconstruct the complete eligible source trees from their common upstream with AnkiQuest. Preserve authors, author dates, valid co-author credits and merge ancestry. Record each original commit ID in a `Filtered-from` trailer. Keep trained model objects out of every published commit. An unreviewed binary or model stops publication for inspection. Keep AnkiQuest-specific changes in separate commits.
- **Review and merge scheduler drafts.** The configured `reviewed` revision identifies the initial source checkpoint. Compare each first draft with the existing scheduler port. Merge the desktop fork's first draft before opening the mobile fork's first draft so both use the same filtered ancestors. Review the integration and resolve any listed conflicts on the draft. A merge commit brings the filtered tip and its versioned checkpoint onto protected `master`. Later updates verify that ancestry and the recorded source revision. An open draft keeps its branch and review work. Closing it unmerged holds that source.
- **Dependabot moves dependencies.** Whatever Dependabot can update, it updates; write no bump script or workflow for it.
- **Sources arrive as pull requests, never issues.** Every source a fork carries (upstream, JSchoreels' anki, kuma3's core and backend, new upstream backend versions) reaches us as a pull request the sync job opens, not as an issue to port by hand. The goal is one tree that carries the newest commits of every source's default branch. When the job can't produce a working change, it still opens the pull request, as a draft that lists the conflicts or the failing build; whoever picks it up finishes it on that branch. A source whose history can't be published as it is gets merged once with rewritten history, and its pull requests continue from there. Never open an issue for a source change; turn an existing one into a pull request.
- **Follow the sources' code and history.** What we carry from a source stays as close to that source as we can keep it: JSchoreels' anki and kuma3's core in AnkiQuest-Anki, kuma3's backend in AnkiQuest/Anki-Android-Backend, so its later changes port with few conflicts. Merge the source's history; don't port it by hand or replay it with new commit IDs. Resolve conflicts toward the source's code, and keep our own differences as separate small commits on top. Files we must not ship, such as trained model weights, may stay in history: a follow-up commit deletes them from the tree, and a later conflict on them is resolved by keeping them deleted.
- **Upstream guidance.** A fork's `AGENTS.md` ends with an "Upstream guidance" section: upstream's own `CLAUDE.md` and `AGENTS.md`, verbatim, at the upstream commit `master` last merged. Its rules apply to upstream's code where the rules above don't override them. `CLAUDE.md` is `@AGENTS.md` everywhere. Never edit the section by hand; the sync job refreshes it.
- **Shared Nix and CI.** Every repository has a `flake.nix` whose dev shell, pinned toolchain and formatter come from AnkiQuest/Infra, taken as an input; never pin a toolchain in a repository's own flake. Workflows used by more than one repository are reusable workflows in AnkiQuest/Infra (`.github/workflows/`), called with `uses: AnkiQuest/Infra/.github/workflows/<name>.yml@master`.
- **Upstream's workflows.** In a fork, change upstream's workflow in its own file; never disable it and add a copy of ours next to it. Delete an upstream workflow we have no use for, and keep it deleted in upstream merges. Add a workflow file of our own only for a job upstream doesn't have.
- **README banner and social preview.** Every repository with a README banner or social preview draws both with AnkiQuest/Infra's `ankiquest-banner` (`tools/banner`) and checks them with its reusable `banner.yml`, the same way: the same sizes, background, Roboto, flags and pixel check. A repository keeps only its inputs, in `docs/graphics/banner.toml`: the text, its screens and the command that records them, and the companion pose, read from its master in the Art release (the pinned one, or the latest where nothing is pinned), which `banner.yml` stages at `art/`. Never commit a banner drawn another way.

## Licence

Every AnkiQuest repository is under the AGPL wherever its upstream allows it.

- Our code and every new repository are AGPL-3.0-or-later: a `LICENSE` with the AGPL text, and the license field set wherever a manifest has one (`Cargo.toml`, `package.json`, `pyproject.toml`). AnkiQuest-Server and AnkiQuest-Desktop are AGPL-3.0-or-later (AnkiQuest/AnkiQuest-Server#102, AnkiQuest/AnkiQuest-Desktop#407); so is the AnkiQuest code in AnkiQuest-Android (AnkiQuest/AnkiQuest-Android#447).
- In forks, upstream code keeps its licence and notices. Our additions are AGPL-3.0-or-later where upstream's licence allows combining them: GPL-3.0 and AGPL-3.0 do (GPLv3 section 13). With a permissive upstream (MIT, BSD, Apache-2.0), the whole fork is AGPL-3.0-or-later and upstream's notices stay: `LICENSE` is the AGPL and upstream's text is in `LICENSES/<SPDX id>.txt`. With a GPL-3.0 upstream, `LICENSE` stays upstream's and `LICENSES/AGPL-3.0-or-later.txt` has the AGPL text. `NOTICE` lists our files. With GPL-2.0-only, AGPL code can't be combined: our files are GPL-2.0-or-later (AnkiDroid-Wear).
- Branches meant for upstream (`ankiquest-support`, `ankidroid-provider-check`, the `upstream/*` pull request branches) use upstream's licence.
- Exception: the API library that third-party apps link (`api/` in AnkiQuest-Android, published as `org.ankiquest:api`) stays LGPL-3.0-or-later, AnkiDroid's licence for it, so apps under any licence can use it. Our changes to it are LGPL-3.0-or-later too; never move AGPL code into it.
- Poses keep the licence of their masters: Anki-tan's are CC BY-SA 4.0 (`art/anki-tan/LICENSE` in AnkiQuest.github.io, by Shigeyuki), the other companions' fall under Art's licence (`art/LICENSE`). Don't change the licensing of a pose; that is hill's decision.
- SPDX headers (`SPDX-License-Identifier: AGPL-3.0-or-later`) go in new files where the repository already uses them, such as AnkiQuest-Android. Don't add or change headers in upstream files in bulk.

## Desktop and Android parity

AnkiQuest has two clients: the Android app ([AnkiQuest/AnkiQuest-Android](https://github.com/AnkiQuest/AnkiQuest-Android)) and the Anki desktop add-on (`addon/` in [AnkiQuest/AnkiQuest-Desktop](https://github.com/AnkiQuest/AnkiQuest-Desktop)). A player should get the same AnkiQuest on both.

- A user-facing feature or behaviour change lands on both clients, unless the platform can't do it (home-screen widgets, for example). Do both in one go when you can. Otherwise open an issue in the other repository, labelled `parity`, and link it from the PR.
- Rules both clients compute (streak verdicts, heatmap, card labels, deck names) are defined once, as cases in `tests/fixtures/*.json` in [AnkiQuest/AnkiQuest-Server](https://github.com/AnkiQuest/AnkiQuest-Server/tree/master/tests/fixtures). Both clients test against the same cases. Change the fixture first, then both implementations.
- Clients test against AnkiQuest-Server `master`: their CI fetches its `tests/fixtures/*.json` and `docs/api/examples/*.json` when the tests run, and no client pins or copies them. A server change that breaks a client's tests is fixed in the same change, or the client is updated right after. An example a client doesn't read yet doesn't fail its tests.
- Use the same names, wording and order for the same thing on both clients.
- When you find a gap between the clients, open a `parity` issue for it.

## Companion art

Every picture of a companion is a pose, including those on moments, share cards, widgets, notifications and the launcher icon. The section and tool names keep "art"; the rules speak of poses, masters and exported copies.

### The matrix

The art is a matrix: companions by poses. The goal is a full matrix: every pose that exists for one companion exists for all of them, so no pose is unique to one companion. `art/poses.json` in AnkiQuest.github.io lists every pose once, with each extension's fallback and the core poses' temporary fallbacks; every repository reads it from an Art release.

- **Core**: what a companion needs to go live. The core moods (face, asleep, happy, streak, sad, hopeful, frozen, neglected), the moment and share-card pictures the apps show (places, level up, goal, achievement, challenge and the others the fixture lists) and the launcher icon moods.
- **Extensions**: variants and tiers of a core pose, each with a fallback `poses.json` names: frozen 2 and 3 after frozen, fire 2 and 3 after fire, abandoned and dead after neglected, and so on. A missing extension shows its fallback.
- A new companion goes live only with every core pose drawn. Ankilope, Bluma and Anki-tan stay live while their missing core poses are drawn; until then each shows the fallback `poses.json` gives it (`core_fallbacks` for core poses). Drawing them comes first, in AnkiQuest/AnkiQuest-Server#57 (poses) and #116 (icons and moment pictures).
- A PR that adds a pose to the list adds its master for every live companion; CI fails it otherwise. A mood that needs a new picture adds a pose this way; otherwise it maps to an existing pose.
- No placeholder pictures: no stand-in, recoloured or borrowed picture for a missing pose. Bluma's poses recoloured from Ankilope's are the last ones and go once hers are drawn.
- Framing: `face` and the launcher icons are headshots, showing the face; every other pose, core moods included, is a full-body picture. A headshot or bust drawn for any other pose doesn't count as its master.
- Every drawing still needed is recorded in an issue in AnkiQuest-Server (#57, #116), for Astra to draw and PR.

### Masters, archive and exported copies

- Masters live only in `art/` in AnkiQuest.github.io, at `art/<companion folder>/<pose>.png`. AnkiQuest-Art held them until release `art-23`; it stays, archived, for the pins that still name it. A picture several poses share is named after its main pose (core, then extension, then moment picture), and `manifest.json` names it for the other poses. No two pictures in `art/` have the same bytes; `art-check` fails on a copy, in the archive too.
- Keep original pictures, including retired masters and the individual pictures used to make review sheets. Move retired masters to `art/archive/<companion>/`. Keep Shigeyuki's source pack next to its licence in `art/archive/anki-tan-pack/`. The archive is never exported to a client.
- Generate composite review sheets for people to compare poses. Attach them to the review when needed and discard them afterwards. Remove committed review sheets from repositories and archives. Keep the source pictures, their licences and the generation and export records.
- Keep a picture outside the archive while something uses it as a pose master or an input to an exporter, the server or the website.
- Every exported copy (share cards, add-on, Android, gallery) is made by `art/tools/art-export` and published in an Art release (`art-<N>`) of AnkiQuest.github.io, with the masters, `manifest.json` and `poses.json`. No other repository commits a picture of a companion (except AnkiQuest-Android, whose launcher icons must be compiled into the app), generates copies itself or takes the Art files as a submodule.
- AnkiQuest-Android bundles and pins no art: the app downloads the latest release's companion packs on first start and checks for newer ones daily. Every other repository that uses art pins one release in `ankiquest-art.json` (repository, tag, Art commit, SHA-256 of each asset), downloads only the assets it needs from the repository the pin names and checks their SHA-256 before use; Nix builds read the hashes from that file. A pin without `repository` is from AnkiQuest-Art. Infra's `art-pins` job updates the pin in every repository when Art publishes a release; never edit the file by hand.
- The gallery (AnkiQuest.github.io) shows the matrix of all companions and poses, a page per companion with what it is missing and why, the licence of every picture, and the archive in a section of its own.
- Generation records (prompts, selections, cleanup notes) live only in `art/`, and each is linked from the companion README it documents. A record a finished review froze into `poses.json` or `manifest.json` moves to `archive/docs/` instead of staying under `docs/`; never keep one in a client repository, whose shipped assets carry at most the licence attribution.

## Writing

Write comments, commit messages, issues, reviews and PR descriptions with as few words as needed. Say each thing once, and say nothing when there is nothing to say. No praise, no filler, no superlatives. Em dashes take no spaces around them.

Style for commit messages, pull request descriptions, issues and comments:

- Short declarative sentences, one fact each. Split a sentence that needs a semicolon to hold together.
- Plain, everyday words over formal ones: "use", not "utilise"; "doesn't work", not "is non-functional". Contractions are fine.
- Facts go in lists or tables, each item with its reason in a few words: what changed, then why.
- Say how sure you are and what you checked: what ran, what didn't, what is still pending. Call a problem what it is ("this is broken"), without softening or drama.
- Put warnings first: what breaks and who has to act comes before the details.
- Credit and link the source of an idea, a fix or a port: the issue, the upstream commit, the person.

Reviews and comments on pull requests and issues are read by people first, and their attention is scarce:

- The visible part is what a person needs to act: the verdict, what breaks, what they must do, and open questions. Aim for five lines or fewer; never more than a screen.
- Everything else goes below it in a collapsed `<details><summary>Details</summary>` block: test runs, commit-by-commit notes, file lists, logs, evidence, and context for other agents. GitHub renders it closed.
- Don't repeat what the diff, the pull request description or an earlier comment already says. Link it instead.
- One comment per round. Edit your own latest comment for a small correction rather than adding another.

Mannered prose substitutes metaphor and flourish for direct statement. Instead of "a parameter worth varying," the mannered writer produces "a dial worth turning." Instead of "this point still matters," they write "this point earns its keep." The phrases exist to display the writer, not to convey the idea, and readers can tell. That is why mannered prose irritates: it makes the reader work harder so the writer can perform. It is also imprecise. Metaphors drag in connotations the writer did not choose and cannot control. The fix is to say what you mean. When a literal phrase is available, use it.

## This repository

AnkiQuest/Micro_Review_for_AnkiDroid is a fork of [BenoitMarchand/Micro_Review_for_AnkiDroid](https://github.com/BenoitMarchand/Micro_Review_for_AnkiDroid): an extension app (Kotlin and Java) that reviews AnkiDroid or AnkiQuest cards a few seconds at a time, from a notification, the lock screen or a home screen widget. Upstream is itself the maintained fork of unalkalkan/AnkiDroid-Companion.

- **Branches.** `master` is our version: upstream plus our CI, Nix shell and Dependabot, AnkiQuest support (the `org.ankiquest` app id and the choice between AnkiDroid and AnkiQuest), and, once published, `org.ankiquest:api`. `ankidroid-provider-check` and `ankiquest-support` are proposals for upstream: keep them in upstream's style, without AnkiQuest-only changes; merge upstream into them when it moves.
- **Upstream merges** come from the sync job's pull request; merge with a merge commit.
- **Languages.** Kotlin and Java, as upstream.
- **Releases** are upstream's; don't publish from this fork. The nightly debug APK on `master` is for testing.
- **Checks to run** before pushing: `./gradlew testDebugUnitTest lintDebug`, and `nix flake check` for Nix changes.

## Upstream guidance

[BenoitMarchand/Micro_Review_for_AnkiDroid](https://github.com/BenoitMarchand/Micro_Review_for_AnkiDroid)'s own instructions, kept verbatim. The rules above override them; where they don't, they apply to upstream's code. AnkiQuest/Infra copies them from the upstream commit `master` last merged; don't edit them here.

<!-- BenoitMarchand/Micro_Review_for_AnkiDroid: CLAUDE.md -->

# CLAUDE.md

Guidance for Claude Code when working in this repository.

## What this app is

Micro Review for AnkiDroid is a small Android app that lets the user review AnkiDroid flashcards in short bursts from a persistent notification, the lock screen wallpaper or a home screen widget, without opening AnkiDroid. It stores **no** deck or card data of its own: everything is read from and written to AnkiDroid through its public ContentProvider API, called directly: `AnkiDroidContract.kt` holds the authority, permission, URIs and columns the app uses (AnkiDroid's API library isn't on Maven Central; it's only a test dependency, from JitPack, for `StoreAssetsSetup`). AnkiDroid (`com.ichi2.anki`) must be installed, with its API enabled and the `READ_WRITE_DATABASE` permission granted.

## Repository & current work

- `origin` = the developer's personal fork (push here). `upstream` = `unalkalkan/AnkiDroid-Companion`, the original repo, which we don't own: never push there or open issues there for internal tasks.
- Don't put personal information in committed files (names, accounts, emails, device models, fork URLs). Exception: the copyright lines in `LICENSE`, which name the authors.
- Feature in progress: **lock screen review**. The plan, task checklist, open decisions and findings are in `docs/lockscreen-review/PLAN.md`. Read it before working on the feature, and tick tasks / add notes there as work progresses.

## Build & run

- Toolchain: Gradle 9.3, AGP 9.0.1 (built-in Kotlin, so no `kotlin-android` plugin in `app`), Kotlin 2.3.20 with the Compose compiler Gradle plugin, Java/Kotlin bytecode target 17. Runs on JDK 17+ (CI uses 17; JDK 25 bundled with recent Android Studio works). Upgrade versions as a matched set.
- Windows: `.\gradlew.bat assembleDebug` · Unix: `./gradlew assembleDebug`
- Full build + lint + unit tests: `./gradlew build`
- Unit tests: `./gradlew test` (plain JVM, in `app/src/test`: keep testable logic free of Android classes) · Device tests: `scripts/device-tests.ps1` (VS Code task "Android: run device tests"): end-to-end scenarios in `app/src/androidTest` with `FakeAnkiDataSource` (installed through `AnkiData.override`), each saving and restoring the app's data (`AppDataSnapshot`). Uses a running emulator or starts one (`-Avd`); a phone only with `-Serial`, because `am instrument` force-stops the app and Android then resets the card wallpaper. Never use `connectedAndroidTest` on a phone (it uninstalls the app); CI uses it on a fresh emulator.
- Play Store assets: `scripts/store-assets.ps1`, on demand only (VS Code task "Android: generate store assets"; `-Device <emulator>`, otherwise it lists the emulators and asks, and starts a stopped one, watching for a crash): on an emulator with AnkiDroid, resets the "World capitals" demo deck (`StoreAssetsSetup`, skipped unless the script passes `-e storeAssets true`), then generates the screenshots, the lock screen / notification / widget GIFs and the icon in `build/store-assets`, and copies the GIFs to `.github/` for the README (`-NoReadmeGifs` to skip). Listing texts, privacy policy and Play Console answers: `docs/play-store/`.
- Release check: `scripts/release.ps1` (build + unit tests + device tests, then `gh workflow run release.yml`; a release candidate by default, `-Final` to release the validated candidate). Shared script helpers: `scripts/android-env.ps1`.
- Install on a connected device: `./gradlew installDebug`, or on Windows `scripts/install.ps1` (finds the SDK and a JDK 17+, detects the device, installs and launches; `-Wait`, `-Serial`, `-Logcat`, `-NoLaunch`). Also available in VS Code as the default build task (Ctrl+Shift+B).
- APK output: `app/build/outputs/apk/debug/app-debug.apk`
- `minSdk 26`, `targetSdk 36`, `compileSdk 36` (edge-to-edge is enforced: Compose screens handle the insets). Anything newer than API 26 must be guarded with `Build.VERSION.SDK_INT` checks.
- Manual testing needs a real device or emulator with AnkiDroid installed and at least one deck with due cards.

## Branches, versions and releases

- `develop` is the integration branch: feature branches are merged into it through pull requests (open PRs against `develop`, not `main`). `main` only receives releases.
- Version: `versionName` is `MAJOR.MINOR.PATCH`, with `-rcN` on a release candidate, in `app/build.gradle.kts`, managed by `scripts/version.py` (`show`, `patch`, `rc`, `final`, `minor`, `major`; each bump also increases `versionCode`). Don't edit the version by hand.
- `.github/workflows/integration.yml`: each PR merged into `develop` increases the **patch** digit (bot commit on `develop`); on a release candidate it adds `.N` after it instead (`0.4.0-rc1.1`).
- `.github/workflows/release.yml`: started **on request only** (`gh workflow run release.yml -f stage=rc|final`, or Actions › Release), in two stages. `rc` (default): a **release candidate** for users to validate: the next **minor** version with `-rc1` (`0.3.3` → `0.4.0-rc1`; again → `-rc2`), committed and tagged `vX.Y.0-rcN` on `develop`, the **debug** APK published as a GitHub **pre-release**; `main` is not changed. `final`: once validated, drops the suffix (`0.4.0-rc2` → `0.4.0`), merges `develop` into `main`, tags `vX.Y.0` and publishes the latest GitHub release, with the AAB signed with the upload key for the Play Store (secrets; see `docs/play-store/README.md`). Issues closed by "Closes #N" in commits are only closed when they reach `main`, i.e. at the final release.
- `.github/workflows/develop.yml`: builds (lint + unit tests) and uploads a debug APK on pushes to `develop` and on pull requests to `develop` or `main`; on pull requests it also runs the device tests on an emulator.
- `release.yml` only tags when the device tests pass on an emulator.
- `.github/workflows/pages.yml`: publishes `docs/play-store/privacy-policy.md` on GitHub Pages (the Play Console's privacy policy URL) when it changes on `develop`, or on request.
- After a merge or a release, pull `develop` before branching: the bot commits the version bump there.
- The release keystore path is git-ignored; never commit keystores or signing credentials.

## Architecture

Single module `:app`, package (namespace) and application ID `com.orlikalabs.microreview` (scripts: `$AppId` for adb, `$ClassPackage` for class names; the SharedPreferences names and broadcast actions keep their historical `com.ankidroid.companion.` prefix), mixed Java + Kotlin. The main screen is Jetpack Compose (Material 3, dynamic colors); the notification uses XML `RemoteViews` layouts.

| File | Role |
|---|---|
| `MainActivity.kt` | Creates the notification channel, requests the AnkiDroid and notification permissions, loads decks and due counts off the main thread, and holds the screen state. Reviewing starts as soon as a deck is selected: the deck selection sync shows the first card and the worker is scheduled; unselecting every deck stops it. |
| `ui/DeckTree.kt` | Builds the deck tree from `Parent::Child` names and the list of visible (unfolded) rows. |
| `ui/MainScreen.kt` | Compose UI: setup checklist (notifications, lock screen wallpaper, background activity not restricted; checked at every start and resume, shown only when something is missing; once the card wallpaper is set, a light "Lock screen wallpaper configured" line instead), current card, a gear icon to Settings, the "Review order" list (selected decks, reordered with up/down arrows) and the "All decks" tree built from `Parent::Child` names (fold/unfold, checkbox to select). Stateless; actions go through `MainScreenActions`. |
| `ui/WallpaperSetup.kt` | Setting the card on the lock screen, shared by the main screen and Settings. `liveLockOnly()`: the live wallpaper can be lock only (Android 14+ with a "Wallpaper & style" picker, `android.settings.WALLPAPER_SETTINGS`, declared in `<queries>`); the dialog then shows its steps and opens the system wallpaper settings, with "Use a picture" as the alternative. Elsewhere (older versions, MagicOS) it offers the card picture (`LockScreenPicture`) first, with its warning (the lock screen picture is replaced for good), and the live wallpaper on both screens as the alternative. |
| `LockScreenPicture.kt` / `LockScreenState.kt` | The card as a static lock screen picture: drawn by `CardRenderer`, set with `WallpaperManager.setBitmap(..., FLAG_LOCK)` (`SET_WALLPAPER`), set again in the background when the card is stored (`CardStateController`) or the lock screen style changes (skipped when the drawn content is unchanged). Active while the lock screen wallpaper id is still the one it set; stops updating when the user picks another. No screen events: the lock session works as without the wallpaper. `LockScreenState` is the pure part: which way is in effect (`LIVE`, `PICTURE`, `NONE`), whether the live wallpaper reaches the lock screen (not when the lock screen has its own picture: MagicOS keeps one), whether the picture is still ours. |
| `DeckSelection.kt` | The selected decks in priority order (SharedPreferences `com.ankidroid.companion.deck_selection`). |
| `CardStateController.kt` | Single entry point for the displayed card. `showNextCard()` finds the next card in the selected decks, stores it and updates the notification; with no card left, it removes the notification (no "Bravo" notification after an answer, nor at the next lock: the wallpaper and the app show it). `syncWithAnkiDroid()` compares the displayed card with AnkiDroid's actual next card and only acts when needed (`CardSync`); `syncOnLock()` runs it in the background, at most every 10 minutes. Both do ContentProvider I/O (off the main thread) and are serialized. |
| `CardSync.kt` | Pure decision of the sync: nothing, show the next card (or the first one once a deck is selected), show "Bravo", post the notification again (reboot, swiped away), or stop (no deck selected), plus the lock check throttle. |
| `BootReceiver.kt` | After a reboot, runs the sync so the card notification comes back, and sets the scheduled review alarm again (also after an app update or a clock / time zone change). |
| `AnkiDataSource.kt` | The seam to AnkiDroid: `AnkiDataSource` (deck names and counts, raw due cards, due card keys, record a review, read and change the deck selected in AnkiDroid), `ContentProviderAnkiData` (the real ContentProvider calls) and `AnkiData.source()` (a fake in device tests). |
| `AnkiDroidHelper.java` | Card selection on top of `AnkiDataSource`: deck lookup and due counts, `queryNextCard(deckIds)` (first displayable due card of the first deck that has one), `queryCurrentScheduledCard(deckId, scanLimit)` (via `AnkiDroidContract.ReviewInfo`; `queryNextCard` scans each deck progressively up to its due count, max 500), `isCardDue()` (checked before answering), `reviewCard(noteId, ord, ease, timeTakenMs)` (drops AnkiDroid's study queue first, see `StudyQueue`), and persistence of the current state in SharedPreferences (`com.ichi2.anki.api.state`, JSON under `CURRENT_STATE`, including the question text). |
| `StudyQueue.kt` | Why an answer can be lost: AnkiDroid keeps the study queue of its selected deck once built and then only answers its top card ("not at top of queue", swallowed by its ContentProvider). Changing the selected deck drops the queue, so `AnkiDroidHelper.reviewCard()` selects another deck (`otherDeck()`) and the selected one again right before each answer. |
| `DeckScanner.kt` | Pure logic of the deck order: first deck with a displayable card, each deck scanned progressively (1 card, 10, then up to its due count, max 500: the query cost grows with the scan size), decks with nothing due skipped. Also `isDue()`. |
| `AnswerButtons.kt` | Which answer buttons a card shows and the ease each one sends, from the card's button count (2, 3 or 4). |
| `CardText.kt` | Turns card HTML into displayed text (strips HTML, sound and `[[type:...]]` tags) and detects sound in a question. |
| `Notifications.kt` | Creates the `lockscreen_review` channel (public on the lock screen) and builds the single notification (ID `1`) with custom `RemoteViews` (`notification_collapsed`, `notification_expanded_full`, `notification_expanded_empty`). The expanded view shows the question and **Show answer**; once revealed, the answer and the answer buttons (`ACTION_BUTTON_1..4`; only the buttons the card has). A notification has a maximum height and can't scroll: a long card is read in pages with **Previous** and **Next** (`CardPages`; `ACTION_PREVIOUS_PAGE`, `ACTION_NEXT_PAGE`; the page number between them), and the texts have a layout weight, so if a page is still too tall they give up height and the buttons always stay visible. After the session's answer (one review per unlock), the same notification is updated in place: the answered card with "Next card at your next unlock" instead of the buttons, removed after 5 s (removed right away when no card is left). Pill buttons on a color scale, red → orange → light green → green (`res/values/colors.xml`, accent from `system_accent1_*` on Android 12+). No tap action (`contentIntent`): on the lock screen, tapping expands the notification in place, while opening an activity asks to unlock first. |
| `CardPages.kt` | Pure logic of the notification's pages: everything on one page if it fits, otherwise the question's pages then the answer's (a short question stays above each page of the answer). `Notifications.cardPages()` gives it the laid out lines (`StaticLayout`, at the font size and the screen width, capped at `MAX_PANEL_WIDTH_DP`: tablets show notifications in a narrower panel) and the height left for the text (`TEXT_ROOM_DP`, checked on Android 8, 12 and 14 by a device test). |
| `NotificationReceiver.kt` | Handles the button broadcasts (`ACTION_SHOW_ANSWER`, `ACTION_PREVIOUS_PAGE`, `ACTION_NEXT_PAGE`, `ACTION_BUTTON_1..4`) on a background thread (`goAsync()`) through `CardReview`. |
| `CardReview.kt` | Reviewing the displayed card, from the notification buttons or the review screen: `answer()` reviews it (only if AnkiDroid still has it due, to avoid a double review) then `CardStateController.showNextCard()`; `revealAnswer()` stores which card's answer is shown (prefs `com.ankidroid.companion.card_review`, keyed by card so it clears itself) and updates the notification in place; `showPage()` does the same for the page shown after **Previous** or **Next**. |
| `StandardCardWidget.kt` / `CardWidgetContent.kt` | Home screen widget (`home_screen` only: no lock screen widget, by decision): the displayed card behind **Start review**, then the question, **Show answer**, the answer and the answer buttons (own broadcasts `WIDGET_*`, handled in the provider on a background executor). A card too long for the large text (`CardWidgetContent.needsScroll`) scrolls in a `ListView` (`RemoteViewsCompat`, also below Android 12), on the answer once revealed. Start restarts `ReviewTimer` (again with each new card); an answer goes through `CardReview.answer(countsForSession = false)`: it never ends the lock session, so the widget always moves on to the next card. Back to Start review after 2 min without a tap (inexact alarm) or at screen off (from `CardWallpaperService`). Redrawn by `StandardCardWidget.updateAll()`, called by `CardStateController` (card stored, "Bravo", stop) and `CardReview.revealAnswer()`. `CardWidgetContent` is the pure part: what to show, the timeout, the due total of the selected decks (a selected subdeck of a selected parent counted once), the size of the background bitmap (capped: it goes to the launcher with each update). Its look is the widget's `WallpaperStyle` (target `WIDGET`): the background drawn by `CardRenderer.widgetBackground()` into an `ImageView`, the text color; the system colors until the style is changed. Settings previews it with the widget's own layout (`StandardCardWidget.preview()`). |
| `PeriodicWorker.kt` | WorkManager job (`"WORKER_ANKI"`, hourly, `PeriodicWorker.schedule()`): runs the sync, which also finds new cards after "Bravo". |
| `CardWallpaperService.kt` | Live wallpaper for the lock screen: draws the current card with `CardRenderer` (or "Next card at your next unlock"), redraws when `CURRENT_STATE`, the session or the style changes, and drives `LockSession` from screen events (the only component that receives them; one receiver per service, not per engine). `isActive()` tells whether it is shown on the lock screen (`LockScreenState.isLiveShown`; the session features need it). `cardContent()` is what the lock screen shows, shared with `LockScreenPicture`. With "Open after unlock", opens `ReviewActivity` at unlock. |
| `ReviewActivity.kt` | Review screen of "Open after unlock" (Compose): question, Show answer, answer buttons through `CardReview`; "Next card at your next unlock" after the session's answer, then closes; closes right away when the answer leaves no card. Finished when left; left without an answer, it rotates the card ("Change the card at every unlock"). Started from the wallpaper service, i.e. from the background: Android only allows it with "Display over other apps" (`SYSTEM_ALERT_WINDOW`, asked for in Settings). |
| `CardRenderer.kt` / `CardLayout.kt` | Draws the card (background color or image, question, optional answer under a divider, deck name). `CardLayout` is the pure geometry: text area, text size fitting, height shared between question and answer. |
| `WallpaperStyle.kt` / `SettingsActivity.kt` | The card style, one per `WallpaperStyle.Target` (lock screen, widget; own prefs and picture file): background color or image in app storage, picture filter and intensity, text color and size, question only or question and answer; widget only, "see-through" (the home screen wallpaper shows, only fadeable: the app can't read the wallpaper without "All files access") and the app's Settings screen (gear icon on the main screen), one card per group: behavior ("Cards per unlock"), reviews at set times, lock screen content (with whether the card wallpaper is set, and the steps to set it if not), the style with a live preview (a "Lock screen | Widget" selector, same editor), and help ("Report an issue", "Open-source licenses": `ui/LicensesDialog.kt`, the project's `LICENSE` copied into the assets by the `copyLicense` Gradle task and reflowed by `LicenseText`, plus a hand-written list of libraries to update when a dependency changes). Also opened from the system wallpaper picker. With the answer on the wallpaper, the notification skips "Show answer" (`CardReview.isAnswerOnWallpaper`). |
| `PictureFilter.kt` | Pure logic of the background picture filters (darken, blur, gradient, text panel, none): opacity and blur radius from the intensity, box blur, gradient band. `CardRenderer` applies them and caches the filtered picture. |
| `CardRotation.kt` | Pure logic of "Change the card at every unlock" (off by default, `ReviewSettings`): the rotation set (first N displayable due cards of the selected decks, in order), the card after the displayed one, and whether to rotate at an unlock (no answer in the session, card visible ≥ 1.5 s). `CardStateController.rotateOnUnlock()` stores the next card at unlock; it is posted at the next lock. The sync keeps a displayed card that is in the rotation set. |
| `ReviewTimer.kt` | The review time sent to AnkiDroid with an answer: starts when the card is seen (screen on on the lock screen via `CardWallpaperService`, a new card posted while it runs; without the wallpaper, the notification post; "Show answer" if none runs), cleared at screen off and unlock, keyed by card (prefs `com.ankidroid.companion.review_timer`). 0 when no timer runs for the answered card. |
| `LockSession.kt` | Lock session state and decisions (pure parts unit tested). With the wallpaper set, the notification is only visible while locked (`mayPostNow()`, used by every post in `CardStateController`; a held-back post is marked hidden and posted at the next lock), and removed at every unlock. One review per session by default (`afterAnswer()`, answers counted per session): after the session's last answer the next card is stored but waits for the next lock ("Next card at your next unlock"). Also `ReviewSettings` ("Cards per unlock": 1 to 10 or no limit, replacing the old "several in a row" switch, still read; "Change the card at every unlock" and its rotation size, "How to review": notification or "Open after unlock"). With "Open after unlock" in effect (`opensAfterUnlock()`: chosen, wallpaper set, "Display over other apps" allowed), no card notification is posted. |
| `ReviewSchedule.kt` | Pure logic of "Reviews at set times": the times of day (minutes since midnight) and the next one, plus `ScheduledReviewSettings` (on/off, off by default, and the times). |
| `ScheduledReview.kt` | "Reviews at set times": one inexact `AlarmManager` alarm at a time (each sets the next; set again by `BootReceiver` at boot, app update, clock or time zone change, by `MainActivity` and the hourly worker). At each time, a notification separate from the lock screen one (ID `2`, high-importance channel `scheduled_review`): "Time for a card" + **Start** (a standard action, shown in the pop-up), then the question and "Show answer" (Start restarts `ReviewTimer`), then the answer buttons (`ACTION_SCHEDULED_*`, handled by `NotificationReceiver`). Same card as the lock screen notification: `CardStateController` removes a started one when the displayed card changes. |
| `IssueReport.kt` / `ReportIssue.kt` | "Report an issue" (Settings › Help): opens the GitHub issue form `.github/ISSUE_TEMPLATE/bug_report.yml` prefilled through query parameters named after its field ids (phone, Android version, app and AnkiDroid versions). `IssueReport` is the pure URL building. The repository is not in the sources: Gradle sets the `issues_repository` string from `GITHUB_REPOSITORY` in CI or the `origin` remote locally, and the entry is hidden when it's empty. |
| `CardInfo.java` / `StoredState.java` | Plain data holders. An "empty" state is represented by `noteID == -1 && cardOrd == -1`. |

### Core flow

```
NotificationReceiver: reviewCard(ease) ──► CardStateController.showNextCard ──► AnkiDroidHelper.queryNextCard(selected decks)
                                                     │                             └─ per deck, in order: first due card without sound in the question
                                                     └──► storeState ──► Notifications.showNotification + lock screen wallpaper redraw

CardStateController.syncWithAnkiDroid: app opened, deck selection/order changed, phone locked (max every 10 min), reboot, hourly worker
        └─► queryNextCard ─► CardSync.decide ─► nothing / show next (or first) card / "Bravo" / post the notification again / stop
```

AnkiDroid doesn't tell other apps when a card is reviewed, edited or removed in it: that's why the displayed card is re-checked at these moments, and before each answer.

Cards are never skipped in AnkiDroid's scheduler: fetching due cards is read-only, and only `reviewCard()` records a review. Cards that can't be displayed simply stay due in AnkiDroid.

## Conventions & gotchas

- Card content: only `QUESTION_SIMPLE` / `ANSWER_PURE` are used, cleaned by `CardText`. Media is not rendered; cards with sound in the question are skipped (they stay due in AnkiDroid).
- Ease values depend on the card's button count: with 4 buttons 1 = Again, 2 = Hard, 3 = Good, 4 = Easy; with 3 buttons there is no Hard (Good = 2, Easy = 3). Always go through `AnswerButtons`. AnkiDroid's API has **no 5th ease**.
- Every answer button carries the card it was shown with (`CardReview.forCard()`, in the intent data so each card has its own PendingIntent), and `CardReview.answer()` ignores an answer for any other card and runs one answer at a time (#90): a double tap or a tap queued during the previous answer must not review the next card unseen, or the same card twice.
- AnkiDroid silently refuses to answer a card that isn't at the top of its kept study queue (#62): always answer through `AnkiDroidHelper.reviewCard()`, which drops that queue first, and don't query due cards between that and the answer. `FakeAnkiDataSource` refuses such answers too.
- A failed AnkiDroid query is not "nothing due" (#111): the due-card queries (`AnkiDataSource.dueCards` / `dueCardKeys`) throw `AnkiQueryException` when AnkiDroid can't be read (permission, provider unreachable, collection busy, storage access lost). The sync then keeps the displayed card (and posts it again if its notification disappeared), the next card after an answer stays unknown (no "Bravo"), `isCardDue()` returns null. Don't catch it into an empty list.
- AnkiDroid queries are ContentProvider I/O: keep them off the main thread (coroutines on `Dispatchers.IO` in the activity, `goAsync()` in receivers).
- PendingIntents must be `FLAG_IMMUTABLE` (targetSdk 31+). Distinct actions currently disambiguate the button intents; keep actions unique or use distinct request codes.
- Implicit broadcasts (`SCREEN_OFF`, `SCREEN_ON`, `USER_PRESENT`) **cannot** be registered in the manifest on API 26+. They need a runtime-registered receiver inside a long-lived component (for example a foreground service).
- Put user-facing strings in `res/values/strings.xml`.
- Backup: only the user's choices are backed up (`res/xml/backup_rules.xml` and `data_extraction_rules.xml` list them; the displayed card and the session state are left out). A new SharedPreferences file or picture that holds a setting must be added to both files.
- RemoteViews layouts only accept some views (no plain `View`: use `FrameLayout` for a divider); lint checks it.
- `am instrument` force-stops the app, and Android then resets a live wallpaper of a force-stopped app: after running instrumented tests, the card wallpaper must be selected again.
- Logging uses `Log.i` with the tags `"Notifications"` and `"BackgroundService"`.
- Match the existing style: Kotlin for new Android components. The Java classes may stay Java unless they're being refactored anyway.

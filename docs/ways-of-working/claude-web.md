# Claude on the web or mobile

Read this file when the session runs in Claude on the web or the phone (a cloud session that the owner reads in the
chat), not in Claude Code on the owner's laptop. It replaces the steps of the process that need a laptop: a visual
page, the Diffity review, a local play test.

2026-11-25, owner (session of `078h`, from the phone): the brief as an HTML page and the Diffity review work only in
Claude Code on a laptop or PC. On the web and mobile, surface simple docs or artifacts here in the chat, and do the
review on GitHub in a pull request.

How to tell: the session is a cloud session with `add_repo` and no `localhost` browser, and the
owner reads in the Claude app. When in doubt, ask once.

## Rules

1. **Briefs.** The brief goes in the chat, the same as on the laptop (`planning.md`; owner, 2026-12-02, #441): short
   text with the parts of `planning.md` (goal, before and after, code sketch, decisions, risks, play checks). Do not
   use `visual-explainer`. When a part needs a picture, send an image to the chat or put it in a simple Docs artifact.
   Use a simple Docs artifact also when the brief is too long for the chat or the owner should keep or share it; give
   its link.
2. **Questions.** Ask in the chat with the options and a recommendation (`AskUserQuestion` when it exists, else plain
   text), as in `reports.md`.
3. **Where to look.** A pull request link, an Artifact or Docs link, or an image sent to the chat. Never a
   `localhost` URL.
4. **Tickets and pull requests** are the same as on the laptop (`tickets.md`; GitHub GraphQL is blocked here, which
   is why every command there is REST). One difference: do not merge a pull request unless the owner says so or
   approves it.
5. **No play test in the cloud.** The session has no window. Give the play checks as text. The PR stays open until
   the owner reports that the play test passed or says otherwise.
6. **Automated checks.** The Gradle checks may not run in the cloud: on 2026-11-25 the proxy blocked
   `services.gradle.org`, so the wrapper could not download Gradle. Say so in the PR, and
   treat the CI run of the PR (`.github/workflows/ci.yml`, on a push to any branch) as the automated check. Read the
   result with `gh api repos/<owner>/<repo>/commits/<sha>/check-runs`; do not write a polling loop (`git.md`). A check that did not run is listed as not
   run, never as passed.
7. **Repo setup.** `add_repo` with `access: "push"`, then a shallow clone (`git clone --depth 1`) into
   `/home/claude/megaman-maverick`, then `register_repo_root`. The rules of the root `CLAUDE.md` hold: the main
   checkout stays on `master` and each branch gets a worktree in `.worktrees/`. A shallow clone needs a bounded fetch
   (`git fetch --depth=50 origin master`) before a push to `master`, and a rebase of local commits onto it when
   `master` moved. A docs change on `master` is committed and pushed after the owner asked for the change.
8. **Tools that are missing in the cloud.** TexturePacker is not installed, so an atlas is made by a script in
   `temp/` that follows the libGDX atlas format (same region names, `Nearest` filter, 2 px between regions) and the
   `.tps` project is added by hand. Say it in the PR, so that the owner can repack on a laptop with `Basic`. Replacing
   a region with a same-size image in place needs no repack. Do not run art tools that need a display.
9. **Everything else is the same**: `art.md` (art goes to an art agent; the Fable confirmation), `git.md`, `reports.md`
   (3 parts only), `assets.md`, `temp-files.md`.

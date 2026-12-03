# Remote agent sessions

Read this file when the agent session runs remotely (in the cloud, for example Claude on the web or on a phone), and
not on the owner's computer. A remote session has no local browser, no game window and maybe no Gradle. This file
replaces the steps of the process that need a local computer: a visual page, the local diff review, a local play
test.

How to tell: the repo was cloned into a cloud machine, no `localhost` browser exists, and the owner reads the session
in a chat app. When in doubt, ask once.

## Rules

1. **Briefs.** The brief goes in the chat, the same as in a local session (`planning.md`): short text with the parts
   of `planning.md` (goal, before and after, code sketch, decisions, risks, play checks). Do not make a visual page
   (`visual-explainer`). When a part needs a picture, send an image to the chat or put it in a simple shared document.
   Use a simple shared document also when the brief is too long for the chat or the owner should keep or share it;
   give its link.
2. **Questions.** Ask in the chat with the options and a recommendation (with a question tool when it exists, else
   plain text), as in `reports.md`.
3. **Where to look.** A pull request link, a document link, or an image sent to the chat. Never a `localhost` URL.
4. **Tickets and pull requests** are the same as in a local session (`tickets.md`). A remote session may not reach the
   GitHub GraphQL API, so every command in `tickets.md` uses REST. One difference: do not merge a pull request
   unless the owner says so or approves it.
5. **No play test in a remote session.** The session has no window. Give the play checks as text. The pull request
   stays open until the owner reports that the play test passed or says otherwise.
6. **Automated checks.** The Gradle checks may not run remotely: a network proxy can block `services.gradle.org`, so
   the wrapper cannot download Gradle. Say so in the pull request, and use the CI run of the pull request
   (`.github/workflows/ci.yml`, on a push to any branch) as the automated check. Read the result with
   `gh api repos/<owner>/<repo>/commits/<sha>/check-runs`; do not write a polling loop (`git.md`). A check that did
   not run is listed as not run, never as passed.
7. **Repo setup.** Get push access to the repo, make a shallow clone (`git clone --depth 1`), and register the clone
   as the repo root of the session (for example, in Claude on the web: `add_repo` with `access: "push"`, clone into
   `/home/claude/megaman-maverick`, then `register_repo_root`). The rules of the root `AGENTS.md` hold: the main checkout stays on `master` and
   each branch gets a worktree in `.worktrees/`. A shallow clone needs a bounded fetch
   (`git fetch --depth=50 origin master`) before a push to `master`, and a merge of it into the local commits when
   `master` moved. Never rebase: commits stay as they are. A docs change on `master` is committed and pushed after the owner asked for the change.
8. **Tools that are missing remotely.** TexturePacker is not installed, so an atlas is made by a script in `temp/`
   that follows the libGDX atlas format (same region names, `Nearest` filter, 2 px between regions), and the `.tps`
   project is added by hand. Say it in the pull request, so that the owner can repack locally with `Basic`. To
   replace a region with an image of the same size in place, no repack is necessary. Do not run art tools that need
   a display.
9. **All other rules are the same**: `art.md` (art goes to an art agent; the art model confirmation), `git.md`,
   `reports.md` (3 parts only), `assets.md`, `temp-files.md`.

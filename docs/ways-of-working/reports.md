# Reports to the owner

Read this before every message that reports work to the owner (every task, every `mega-refactor` step).

2026-11-18, owner (session of `078`, Wily Stage 1 art): the owner skims reports. Long result summaries are noise.

A report holds only these 3 parts, and each part only when it has content:

1. **Questions.** Each one with options and a recommendation (`AskUserQuestion`).
2. **Decisions made without the owner.** One line each: the choice and the reason. A failure, a blocked step or a
   skipped step counts as a decision and stays in the report.
3. **Where to look.** The pull request link, a ticket link, an Artifact or Docs link, or an image: its absolute path
   on the laptop, or the image sent to the chat in Claude on the web or mobile (`claude-web.md`).

Leave out:

- summaries of the result, counts of checks that passed, lists of files written
- the next steps of the process (the process docs hold them)
- owner decisions said again, and facts from an earlier message said again

Detail that someone can need later goes in `temp/<task>/` (`temp-files.md`), not in the message.

## Questions that need a play test

2026-11-29, owner (PR of branch `078h`, Moon Man art): the owner cannot judge a change in feel or look (a parallax
speed, a timing, a scroll, an animation rate) before they play it.

- Do not ask such a question before the play test. Hand over the play checks, and put the question in a play check:
  what to watch, and the old and new values.
- Ask the question after the owner reports the play test, with the options and a recommendation.
- A question that a play test cannot answer (scope, naming, process) can still come before the play test.

## Answers to "why" questions

2026-11-18, owner (branch `079a`): a long answer about why code exists was "word vomit".

When the owner asks why code exists, or whether another mechanism covers it, answer with:

1. one summary sentence;
2. the updated logic, in a few short lines;
3. the code.

This also applies to `/read-only` questions. The full reasoning (history, edge cases, evidence) goes in
`temp/<task>/notes.md` (`temp-files.md`), not in the message.

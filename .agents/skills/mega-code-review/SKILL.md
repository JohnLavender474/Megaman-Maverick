---
name: mega-code-review
description: Use when asked to review code in this repo - a pull request, a branch, a commit, a path or the uncommitted changes. Checks every rule of docs/CODE_STYLE.md, plus optional lenses such as gameplay and design. Not for designing, building or analysing a level.
---

# Mega Code Review

Reviews a diff against **every** rule of `docs/CODE_STYLE.md`, and then through the lenses that the user names.

It is read-only: it changes no code, posts no comment on a pull request and creates no ticket, unless the user asks.
It never launches the game. Notes go in the output folder of step 1.

## Arguments

`/mega-code-review [target] [lens ...]`

- **Target:** a pull request (`614`, `#614` or its URL), a branch, a commit, or a path. With no target: the current
  branch against `master`, plus the uncommitted changes. A path limits that default diff to the path; if nothing
  changed there, review the whole file and put its style findings under "Older code".
- **Lenses:** names from the table, separated by spaces or commas, or `all`. With none, only the style review runs.
- A word that is a lens name is a lens (write `./design` for a path with that name). When a word is neither a lens
  nor a target that exists, stop and list the lenses; do not guess.

```text
/mega-code-review                          the current branch, style only
/mega-code-review 614                      pull request #614, style only
/mega-code-review 541 gameplay design      style plus two lenses
/mega-code-review fix/met-side-shot all    a branch, style plus every lens
```

## Lenses

The questions of each lens are in [`lenses.md`](lenses.md). Read only the lenses that you run.

| Lens | Asks |
|---|---|
| `gameplay` | Is it fair, readable and fun? What does it change for the player? |
| `design` | Is the structure clean: right owner, right size, no needless parts? |
| `correctness` | Does it do what the ticket says in every state, also on the second spawn? |
| `gravity` | Does it hold in all 4 gravity directions and both facings? |
| `performance` | What does it cost per frame and per physics step on weak hardware? |
| `players` | Does it hold in co-op and PvP, and for each character? |
| `tests` | Does each new rule have a test that fails when the rule breaks? |
| `handover` | Are the maps, the assets, the play checks and the pull request body right? |

With no lens given, end the report with one line that names the lenses that fit this diff, each with its reason in a
few words. Do not run them.

## 1. Collect the diff

Run `utils/review_diff/run.sh [target]` (at most one target; it changes nothing in git but fetches). It prints `BASE`,
`REV` and the output folder `OUT` (`temp/code-review/<target>/`), and writes there:

| File | Holds |
|---|---|
| `full.diff` | the whole diff, with uncommitted and untracked files when the target is the checkout |
| `added.txt` | `path:line:text` of each added or changed Kotlin line |
| `calls.txt` | each Kotlin call with 2 or more arguments that are not all named or not one per line: changed calls first, then the older calls of the same files |

- Read the code at `REV`, not in the checkout: `git show <REV>:<path>`, `git grep <pattern> <REV>`.
- Read what the owner approved; it is not a finding. The pull request is in the commit subject (`(#<n>)`) or found with
  `gh api 'repos/{owner}/{repo}/pulls?head=<owner>:<branch>'`. Read its body, `.../issues/<n>/comments` and
  `.../pulls/<n>/comments`, the ticket that it closes, and `temp/<branch>/` if it exists.

## 2. Style review (always)

`docs/CODE_STYLE.md` is the only source of the rules. Read all of it now, also when you know it. If the diff has no
Kotlin, say so in the report and skip this step.

1. **Make the checklist** with `grep -nE '^## |^- \*\*' docs/CODE_STYLE.md`: one entry per rule. Give each entry a
   result in `$OUT/checklist.md`: the lines that break it, `none`, `question` or `n/a`. The review is done when no
   entry is open.
2. **Sweep the mechanical rules** in all changed files, test code too: `calls.txt` for the calls, the searches below
   for the others, and one more search for any other rule that a search can find. Look at **every** hit. A hit is a
   candidate: open the code and the rule to decide.
3. **Read `full.diff`**, one file at a time, for the rules that no search finds: design, names, blank lines, the order
   of members, trap KDocs that are still true.

```bash
OUT=<the folder that run.sh printed>
s() { echo "== $1"; grep -P "$2" $OUT/added.txt | grep -vP "${3:-^$}" | sed -E 's#^[^:]*/##'; }
{ s 'Types: Kotlin collections' '\b(Mutable)?(List|Map|Set|Collection)<|(?i:\w*(listOf|mapOf|setOf)\b)|\.(map|filter|toList|toSet|sortedBy)\b' 'gdx|objectMapOf|objectSetOf|orderedMapOf|orderedSetOf'
s 'Types: addAll and loops' '\baddAll\(|\bfor \(|orEach|\.entries\b|\.(any|all|none|count|first\w*)\b'
s 'Session state, hooks' 'getDifficultyMode|hardMode|DifficultyMode\.|: \(\) ->'
s 'Errors and guards' '\bas\?|!!|\?: *(return|continue|break|null)'
s 'Layout: properties (are they above the functions?)' '^[^:]+:\d+:    (\w+ )*va[lr] '
s 'Names: booleans' '\bva[lr] \w+(: Boolean| = (true|false)\b| = .*(==|<|>|&&|\|\|))'
s 'Comments' '//|/\*|^[^:]+:\d+:\s*\*'
s 'Allocation: constructors, pool fetches' '\b(Vector[23]|Game(Rectangle|Circle|Line|Polygon)|Matrix|IntPair|Rectangle|Circle|Timer|Array|\w+Map|\w+Set|Properties)(<.*>)?\(|\.fetch\('
s 'Tests: private state' 'getDeclared|isAccessible|declaredMember|java\.lang\.reflect'
} > $OUT/sweep.txt; awk '/^==/{h=$0;c[h]=0;next}{c[h]++}END{for(h in c)print h": "c[h]}' $OUT/sweep.txt
```

Rules for the result:

- **A broken rule in an added or changed line is a must-fix.** It is never "optional" or "consistent with the code
  around it". A call counts as changed when its own line or the first line of one of its arguments is changed.
- **List every occurrence**, as `file: line, line, line`. Never write "and others" or "for example". When you
  suggest a fix, it covers all of them.
- **A call can take names when its target is a Kotlin declaration.** `calls.txt` sorts by the name of the target only,
  so check each one: `set`, `put` or `contains` can be a Java method. A Java method, a lambda and a `vararg` cannot
  take names.
- **When the doc itself does not settle a case** (its own example uses the form, or the target is a function of the
  Kotlin library such as `maxOf(a, b)`), make it one question for the owner, with every place. Do not drop it, and do
  not decide it.
- **Unchanged lines** of the changed files go under "Older code", never under must-fix. Give the calls from the last
  part of `calls.txt` that you confirmed, and what you saw while you read; make no extra search for old lines.

## 3. Lenses (only the named ones)

Run each lens with its questions in `lenses.md`. Read the package `README.md` next to each changed file, if one exists:
its rules count as rules of this repo. A finding of a lens is:

- **must-fix:** a bug, or a broken rule of a repo doc, with a concrete case;
- **optional:** a real improvement with a cost that is worth it;
- **a question:** taste, feel, or a choice that only the owner can make. Give options and a recommendation.

## 4. Check each finding

Before you report a finding, open the code at `REV` again and confirm the `file:line`, the concrete case (input or
state, then the wrong result) and the smallest fix. Follow the callers when the case depends on them. Drop what you
cannot show; if it matters, say what you could not check. Do not count a rule that you did not read as covered.

## 5. Report

Short, in this order. Leave out an empty part, except the verdict and the coverage.

```text
Must fix: behavior
1. <what is wrong, about 8 words>: <the case and the smallest fix, one line>
   Foo.kt: 12
Must fix: style
2. <the rule>: <the smallest fix>
   Foo.kt: 12, 40; Bar.kt: 7
Optional
3. ...
Questions for the owner
4. <question>. Options: A, B. Recommendation: A, because ...
Watch in the play test
- <what to look at, with the old and new values>
Older code (not from this diff)
- <rule>: <count>; Foo.kt: 88, 91
Verdict: <ready | fix N first | needs a decision on N>
Covered: style, all <N> rules (n/a: ...); lenses: gameplay, design. Not run: ... Not checked: ...
Lenses that fit: correctness (new states), tests (new planner)
```

One number per rule or cause, not per line. When the line lists are long, keep them complete: put them in
`$OUT/report.md`, give its absolute path, and keep one line per finding in the message.

## Subagents

- **One reviewer** for style with up to about 2 lenses on a diff that fits in its context. Most fix branches do.
- **Split** when the diff has more than about 1500 added Kotlin lines, or with 3 or more lenses: one reviewer for style
  (or one per group of files, each with every rule), and one per lens or pair of lenses.
- Run step 1 once. Give each one `REV` and `BASE`, the files in `$OUT`, its lenses, the paths of this skill and
  `docs/CODE_STYLE.md`, the owner decisions, and the rules "read only" and "do not launch the game".
- The coordinator merges the results, checks each finding again (step 4), removes doubles and writes one report.
- If you cannot start subagents, do the passes one after the other: style first, to its end.

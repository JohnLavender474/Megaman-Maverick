"""Collects a diff for a code review. `run.sh` gives the usage; the `mega-code-review` skill reads the files."""
import argparse
import re
import subprocess
import sys
from collections import defaultdict
from pathlib import Path

from kotlin_calls import declared_names, find_calls

REPO_ROOT = Path(__file__).resolve().parents[2]
DIFF = ["diff", "--no-ext-diff", "--no-color", "--src-prefix=a/", "--dst-prefix=b/"]
PULL_REQUEST = re.compile(r"^(?:#?|https://github\.com/[^/]+/[^/]+/pull/)(\d{1,6})/?$")


def run(*command, ok=(0,)):
    result = subprocess.run(command, cwd=REPO_ROOT, capture_output=True, text=True, errors="replace")
    if result.returncode not in ok:
        sys.exit(f"{' '.join(command)} failed:\n{result.stderr.strip()}")
    return result.stdout


def git(*arguments, ok=(0,)):
    return run("git", *arguments, ok=ok)


def commit_of(name):
    return git("rev-parse", "--verify", "--quiet", f"{name}^{{commit}}", ok=(0, 1, 128)).strip()


def merge_base(base, head):
    found = git("merge-base", base, head, ok=(0, 1)).strip()
    return found or sys.exit("No merge base (a shallow clone?): run `git fetch --deepen=500 origin master`, try again.")


def resolve(target):
    """(base, head, path) of the target. A head of None is the checkout with its uncommitted changes."""
    git("fetch", "-q", "origin", "master")
    if target and (pull := PULL_REQUEST.match(target)):
        number = pull.group(1)
        fields = ".merged, .merge_commit_sha, .base.ref"
        merged, sha, base_ref = run("gh", "api", f"repos/{{owner}}/{{repo}}/pulls/{number}", "--jq", fields).split()
        if merged == "true":
            if not commit_of(f"{sha}^"):
                git("fetch", "-q", "--depth=2", "origin", sha)
            return commit_of(f"{sha}^"), sha, "."
        git("fetch", "-q", "origin", base_ref)
        base = commit_of("FETCH_HEAD")
        git("fetch", "-q", "origin", f"pull/{number}/head")
        head = commit_of("FETCH_HEAD")
        return merge_base(base, head), head, "."
    if target:
        for ref in (f"refs/heads/{target}", f"refs/remotes/origin/{target}"):
            if target != "HEAD" and (head := commit_of(ref)):  # origin/HEAD is the default branch
                return merge_base("origin/master", head), head, "."
        if (REPO_ROOT / target).exists():
            return merge_base("origin/master", "HEAD"), None, target
        if head := commit_of(target):
            return commit_of(f"{head}^"), head, "."
        sys.exit(f"'{target}' is no pull request, branch, path or commit.")
    return merge_base("origin/master", "HEAD"), None, "."


def read_diff(base, head, path, *options):
    parts = [git(*DIFF, *options, base, *([head] if head else []), "--", path)]
    if not head:
        for file in git("ls-files", "-o", "--exclude-standard", "--", path).splitlines():
            if (REPO_ROOT / file).is_file():
                parts.append(git(*DIFF, *options, "--no-index", "/dev/null", file, ok=(0, 1)))
    return "".join(parts)


def added_lines(diff):
    """{path: {line number: text}} of the added and changed lines of a diff."""
    added, path, number, left = defaultdict(dict), None, 0, 0
    for line in diff.split("\n"):
        if left and line.startswith("+"):
            added[path][number] = line[1:]
            number, left = number + 1, left - 1
        elif left and line.startswith(" "):
            number, left = number + 1, left - 1
        elif line.startswith("+++ "):
            path = line[6:].rstrip("\t")
        elif hunk := re.match(r"@@ -\S+ \+(\d+)(?:,(\d+))? @@", line):
            number, left = int(hunk.group(1)), int(hunk.group(2) or 1)
    return added


def group_calls(calls_by_file, added, names, varargs):
    """{(is_new, is_declared_here): {callee: {path: [lines]}}}. A call is new when one of its own lines is."""
    groups = defaultdict(lambda: defaultdict(lambda: defaultdict(list)))
    for path, calls in calls_by_file.items():
        for call in calls:
            if call.callee in varargs and call.callee not in names:
                continue
            is_new = any(line in added[path] for line in call.lines)
            groups[is_new, call.callee in names][call.callee][path].append(call.line)
    return groups


def format_calls(groups):
    titles = {
        (True, True): "CHANGED, callee declared in this repo",
        (True, False): "CHANGED, callee not declared in this repo (Java, LibGDX, Kotlin library)",
        (False, True): "OLDER, callee declared in this repo",
    }
    out = []
    for key, title in titles.items():
        count = sum(len(lines) for files in groups[key].values() for lines in files.values())
        out.append(f"== {title}: {count}")
        for callee, files in sorted(groups[key].items()):
            places = "; ".join(f"{Path(path).name}: {', '.join(map(str, lines))}" for path, lines in files.items())
            out.append(f"{callee}: {places}")
    return "\n".join(out) + "\n"


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", nargs="?", help="pull request, branch, commit or path")
    target = parser.parse_args(argv).target
    base, head, path = resolve(target)

    name = re.sub(r"[^\w.-]+", "-", target or "current").strip("-.") or "current"
    out = REPO_ROOT / "temp" / "code-review" / name
    out.mkdir(parents=True, exist_ok=True)
    (out / "full.diff").write_text(read_diff(base, head, path))
    added = added_lines(read_diff(base, head, path, "-U0"))
    kotlin = [file for file in added if file.endswith(".kt")]
    (out / "added.txt").write_text(
        "".join(f"{file}:{number}:{text}\n" for file in kotlin for number, text in added[file].items())
    )

    calls = {}
    for file in kotlin:
        calls[file] = find_calls(git("show", f"{head}:{file}") if head else (REPO_ROOT / file).read_text())
    names, varargs = set(), set()
    for file in git("ls-files", "engine/src", "core/src", "lwjgl3/src").splitlines() + kotlin:
        source = REPO_ROOT / file
        if file.endswith(".kt") and source.is_file():
            declared = declared_names(source.read_text())
            names |= declared[0]
            varargs |= declared[1]
        elif file in calls and head:
            names |= declared_names(git("show", f"{head}:{file}"))[0]
    report = format_calls(group_calls(calls, added, names, varargs))
    (out / "calls.txt").write_text(report)

    print(f"BASE={base}\nREV={head or '(the checkout)'}\nOUT={out}")
    print(f"Kotlin: {len(kotlin)} files, {sum(len(added[file]) for file in kotlin)} added or changed lines")
    print("calls.txt:\n" + "\n".join(line for line in report.splitlines() if line.startswith("==")))
    print(git("diff", "--stat", base, *([head] if head else []), "--", path), end="")


if __name__ == "__main__":
    main()

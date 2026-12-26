import subprocess

import pytest

import review_diff
from kotlin_calls import find_calls
from review_diff import added_lines, format_calls, group_calls


@pytest.fixture
def repo(tmp_path, monkeypatch):
    """A clone with a commit on `master`, a branch with one more commit, and that branch checked out."""
    def git(*arguments, cwd=tmp_path / "clone"):
        subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@t", *arguments], cwd=cwd, check=True)

    (tmp_path / "origin").mkdir()
    git("init", "-q", "-b", "master", cwd=tmp_path / "origin")
    git("commit", "-q", "--allow-empty", "-m", "first", cwd=tmp_path / "origin")
    git("clone", "-q", "origin", "clone", cwd=tmp_path)
    folder = tmp_path / "clone"
    (folder / "A.kt").write_text("spawn(a, b)\n")
    (folder / ".gitignore").write_text("temp/\n")
    git("switch", "-q", "-c", "fix/shot")
    git("add", "A.kt", ".gitignore")
    git("commit", "-q", "-m", "second")
    monkeypatch.setattr(review_diff, "REPO_ROOT", folder)
    return folder


def output(repo, name, file):
    return (repo / "temp" / "code-review" / name / file).read_text()


def test_added_lines_gives_the_new_line_numbers():
    diff = "--- a/A.kt\n+++ b/A.kt\n@@ -3 +3,2 @@ fun x()\n-old\n+new\n+++ plus\n@@ -9,2 +10,0 @@\n-gone\n-gone\n"
    assert added_lines(diff) == {"A.kt": {3: "new", 4: "++ plus"}}


def test_a_call_is_changed_when_one_of_its_lines_is():
    source = "spawn(\n    a,\n    b\n)\nspawn(a, b)\nmaxOf(a, b)\nmany(a, b)\n"
    groups = group_calls({"A.kt": find_calls(source)}, {"A.kt": {3: "    b", 6: "maxOf(a, b)"}}, {"spawn"}, {"many"})
    assert format_calls(groups).splitlines() == [
        "== CHANGED, callee declared in this repo: 1",
        "spawn: A.kt: 1",
        "== CHANGED, callee not declared in this repo (Java, LibGDX, Kotlin library): 1",
        "maxOf: A.kt: 6",
        "== OLDER, callee declared in this repo: 1",
        "spawn: A.kt: 5",
    ]


def test_the_default_target_holds_the_commits_and_the_uncommitted_changes(repo):
    (repo / "A.kt").write_text("spawn(a, b)\nspawn(c, d)\n")
    (repo / "New.kt").write_text("spawn(e, f)\n")
    review_diff.main([])
    assert output(repo, "current", "added.txt") == "A.kt:1:spawn(a, b)\nA.kt:2:spawn(c, d)\nNew.kt:1:spawn(e, f)\n"


def test_a_branch_leaves_the_uncommitted_changes_out(repo):
    (repo / "A.kt").write_text("")
    review_diff.main(["fix/shot"])
    assert output(repo, "fix-shot", "added.txt") == "A.kt:1:spawn(a, b)\n"


def test_a_path_and_a_commit_are_targets(repo):
    (repo / "New.kt").write_text("spawn(e, f)\n")
    review_diff.main(["New.kt"])
    assert output(repo, "New.kt", "added.txt") == "New.kt:1:spawn(e, f)\n"
    review_diff.main(["HEAD"])
    assert output(repo, "HEAD", "added.txt") == "A.kt:1:spawn(a, b)\n"


def test_an_unknown_target_stops(repo):
    with pytest.raises(SystemExit, match="no pull request, branch, path or commit"):
        review_diff.main(["nope"])

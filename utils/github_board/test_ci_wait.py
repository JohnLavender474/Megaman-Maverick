import pytest

from ci_wait import ApiError, EXIT_FAIL, EXIT_PASS, EXIT_TIMEOUT, EXIT_USAGE, REPO, main, wait

SHA = "a" * 40
RUNS = f"repos/{REPO}/actions/runs?head_sha={SHA}&per_page=100"


def run(run_id, status="completed", conclusion="success", name="CI"):
    return dict(id=run_id, name=name, status=status, conclusion=conclusion if status == "completed" else None,
                html_url=f"https://github.com/{REPO}/actions/runs/{run_id}")


class Fake:
    def __init__(self, polls, routes=None):
        self.polls = list(polls)
        self.routes = routes or {}
        self.t = 0.0
        self.lines = []

    def api(self, path):
        if path == RUNS:
            runs = self.polls.pop(0) if len(self.polls) > 1 else self.polls[0]
            return dict(workflow_runs=runs)
        if path in self.routes:
            return self.routes[path]
        raise ApiError(f"404 {path}")

    def sleep(self, s):
        self.t += s

    def wait(self, target=SHA, **kw):
        return wait(target, api=self.api, now=lambda: self.t, sleep=self.sleep, out=self.lines.append, **kw)


def test_pr_number_resolves_to_its_head_sha():
    fake = Fake([[run(1)]], {f"repos/{REPO}/pulls/42": dict(head=dict(sha=SHA))})
    assert fake.wait("42") == EXIT_PASS
    assert fake.lines[0] == f"commit {SHA}"


def test_full_sha_is_used_as_is():
    fake = Fake([[run(1)]])
    assert fake.wait(SHA) == EXIT_PASS
    assert fake.lines[0] == f"commit {SHA}"


def test_short_sha_resolves_through_the_commits_route():
    fake = Fake([[run(1)]], {f"repos/{REPO}/commits/abc1234": dict(sha=SHA)})
    assert fake.wait("abc1234") == EXIT_PASS


def test_runs_not_yet_present_then_present():
    fake = Fake([[], [], [run(1, status="in_progress")], [run(1)]])
    assert fake.wait(interval=10) == EXIT_PASS
    assert any("0 runs" in s for s in fake.lines)
    assert any(s.startswith("CI  1  success") for s in fake.lines)


def test_a_second_run_that_appears_late_is_also_waited_for():
    fake = Fake([[run(1)], [run(1), run(2, status="queued", name="CI PR")], [run(1), run(2, name="CI PR")]])
    assert fake.wait() == EXIT_PASS
    assert any(s.startswith("CI PR  2  success") for s in fake.lines)


def test_one_success_and_one_failure_exits_1_and_names_the_failed_job():
    jobs = dict(jobs=[dict(name="gradle", conclusion="failure"), dict(name="utils-pytest", conclusion="success")])
    fake = Fake([[run(1), run(2, conclusion="failure")]], {f"repos/{REPO}/actions/runs/2/jobs?per_page=100": jobs})
    assert fake.wait() == EXIT_FAIL
    assert "  failed job: gradle" in fake.lines
    assert not any("utils-pytest" in s for s in fake.lines)


def test_a_cancelled_run_exits_1():
    fake = Fake([[run(1, conclusion="cancelled")]], {f"repos/{REPO}/actions/runs/1/jobs?per_page=100": dict(jobs=[])})
    assert fake.wait() == EXIT_FAIL


def test_all_success_exits_0():
    fake = Fake([[run(1), run(2, name="Board status")]])
    assert fake.wait() == EXIT_PASS


def test_no_runs_appear_exits_3():
    fake = Fake([[]])
    assert fake.wait(appear_timeout=60, interval=10) == EXIT_TIMEOUT
    assert fake.t <= 70
    assert fake.lines[-1].startswith("timeout: no workflow runs")


def test_runs_still_running_at_the_timeout_exit_3():
    fake = Fake([[run(1, status="in_progress")]])
    assert fake.wait(timeout=100, interval=20) == EXIT_TIMEOUT
    assert fake.lines[-1].startswith("CI  1  in_progress")


def test_an_api_error_while_waiting_is_retried():
    calls = []

    def flaky(path):
        calls.append(path)
        if len(calls) == 1:
            raise ApiError("502")
        return dict(workflow_runs=[run(1)])

    lines = []
    assert wait(SHA, api=flaky, now=lambda: 0, sleep=lambda s: None, out=lines.append) == EXIT_PASS
    assert any(s.startswith("warning:") for s in lines)


def test_unknown_pr_exits_2():
    assert Fake([[]]).wait("999") == EXIT_USAGE


@pytest.mark.parametrize("target", ["main", "12x", "-1", "ABCDEF1"])
def test_bad_target_exits_2(target):
    assert Fake([[]]).wait(target) == EXIT_USAGE


@pytest.mark.parametrize("argv", [[], ["42", "--timeout", "abc"], ["42", "--timeout", "0"]])
def test_bad_arguments_exit_2(argv):
    with pytest.raises(SystemExit) as e:
        main(argv)
    assert e.value.code == EXIT_USAGE

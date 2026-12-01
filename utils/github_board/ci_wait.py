#!/usr/bin/env python3
"""Wait for the GitHub Actions runs of a pull request or a commit, and report their result.

A session runs this tool (in the background) in place of a hand-written wait loop. It uses only REST through
`gh api`, so it works with an old `gh` and in Claude on the web.

Steps: resolve the head SHA (from the pull request, or the SHA itself), wait a bounded time for the first workflow
run of that SHA to appear, then poll until every run is completed and the set of runs stays the same for one more
poll (one push can start 2 runs: the push run and the pull request run, and the second can appear later).

Usage:
  ci_wait.py <pr-number | commit-sha> [--timeout <seconds>] [--interval <seconds>] [--appear-timeout <seconds>]

Exit codes: 0 all runs pass, 1 a run failed or was cancelled, 2 usage error, 3 timeout.
"""
import argparse
import json
import re
import subprocess
import sys
import time

REPO = "JohnLavender474/Megaman-Maverick"
PASS = ("success", "skipped", "neutral")
EXIT_PASS, EXIT_FAIL, EXIT_USAGE, EXIT_TIMEOUT = 0, 1, 2, 3


class ApiError(Exception):
    pass


class UsageError(Exception):
    pass


def gh_api(path):
    p = subprocess.run(["gh", "api", path], capture_output=True, text=True)
    if p.returncode != 0:
        raise ApiError(f"gh api {path}: {p.stderr.strip()}")
    return json.loads(p.stdout) if p.stdout.strip() else None


def resolve_sha(target, api):
    if re.fullmatch(r"\d{1,6}", target):
        try:
            return api(f"repos/{REPO}/pulls/{target}")["head"]["sha"]
        except ApiError as e:
            raise UsageError(f"no pull request #{target}: {e}")
    if re.fullmatch(r"[0-9a-f]{40}", target):
        return target
    if re.fullmatch(r"[0-9a-f]{7,39}", target):
        try:
            return api(f"repos/{REPO}/commits/{target}")["sha"]
        except ApiError as e:
            raise UsageError(f"no commit {target}: {e}")
    raise UsageError(f"not a pull request number or a commit SHA: {target}")


def list_runs(sha, api):
    return api(f"repos/{REPO}/actions/runs?head_sha={sha}&per_page=100")["workflow_runs"]


def failed_jobs(run_id, api):
    jobs = api(f"repos/{REPO}/actions/runs/{run_id}/jobs?per_page=100")["jobs"]
    return [j["name"] for j in jobs if j.get("conclusion") not in PASS + (None,)]


def run_line(run):
    state = run["conclusion"] if run["status"] == "completed" else run["status"]
    return f"{run['name']}  {run['id']}  {state}  {run['html_url']}"


def report(runs, api, out):
    code = EXIT_PASS
    for run in sorted(runs, key=lambda r: r["id"]):
        out(run_line(run))
        if run["conclusion"] not in PASS:
            code = EXIT_FAIL
            try:
                for name in failed_jobs(run["id"], api):
                    out(f"  failed job: {name}")
            except ApiError as e:
                out(f"  failed jobs not read: {e}")
    return code


def wait(target, api=gh_api, now=time.monotonic, sleep=time.sleep, out=print,
         timeout=3600, interval=20, appear_timeout=180):
    try:
        sha = resolve_sha(target, api)
    except UsageError as e:
        out(f"error: {e}")
        return EXIT_USAGE
    out(f"commit {sha}")
    start = now()
    last_state, last_done_ids = None, None
    while True:
        try:
            runs = list_runs(sha, api)
        except ApiError as e:
            out(f"warning: {e}")
            runs = None
        elapsed = now() - start
        if runs is not None:
            pending = [r for r in runs if r["status"] != "completed"]
            state = (len(runs), len(pending))
            if state != last_state:
                out(f"{len(runs)} runs, {len(pending)} not completed ({int(elapsed)} s)")
                last_state = state
            ids = sorted(r["id"] for r in runs)
            if runs and not pending:
                if ids == last_done_ids:
                    return report(runs, api, out)
                last_done_ids = ids
            else:
                last_done_ids = None
            if not runs and elapsed >= appear_timeout:
                out(f"timeout: no workflow runs for {sha} after {int(elapsed)} s")
                return EXIT_TIMEOUT
        if elapsed >= timeout:
            out(f"timeout: runs not completed after {int(elapsed)} s")
            for run in sorted(runs or [], key=lambda r: r["id"]):
                out(run_line(run))
            return EXIT_TIMEOUT
        sleep(interval)


def main(argv=None):
    ap = argparse.ArgumentParser(prog="run.sh ci-wait",
                                 description="Wait for the CI runs of a pull request or a commit.")
    ap.add_argument("target", help="a pull request number or a commit SHA")
    ap.add_argument("--timeout", type=int, default=3600, help="overall limit in seconds (default 3600)")
    ap.add_argument("--interval", type=int, default=20, help="seconds between polls (default 20)")
    ap.add_argument("--appear-timeout", type=int, default=180,
                    help="seconds to wait for the first run to appear (default 180)")
    a = ap.parse_args(argv)
    if a.timeout <= 0 or a.interval <= 0 or a.appear_timeout <= 0:
        ap.error("--timeout, --interval and --appear-timeout must be positive")
    return wait(a.target, timeout=a.timeout, interval=a.interval, appear_timeout=a.appear_timeout,
                out=lambda s: print(s, flush=True))


if __name__ == "__main__":
    sys.exit(main())

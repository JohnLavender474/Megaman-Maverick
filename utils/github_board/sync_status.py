#!/usr/bin/env python3
"""Set the Status field of the GitHub project board from the status labels of its issues.

The `status:<s>` labels are the source of truth, because every session can write them through the REST API. The
board's Status field needs GraphQL, which works on the laptop (`gh auth refresh -s project` once), not in Claude on the
web. Run this after a session that changed labels, or any time the board looks out of date. It also adds repo issues
that are missing from the board.

Usage: sync_status.py --owner JohnLavender474 --project <number> [--repo Megaman-Maverick] [--dry-run]
       sync_status.py ... --issue <n>       # one ticket only (the workflow .github/workflows/board-status.yml)
       sync_status.py ... --pr-ready <n>    # a PR is ready for review: its linked tickets get status:review
"""
import argparse
import json
import re
import subprocess
import sys
import time

LABEL_TO_STATUS = {
    "status:idea": "Idea",
    "status:planned": "Planned",
    "status:blocked": "Blocked",
    "status:active": "In progress",
    "status:review": "In review",
    "status:tentative": "In review",
    "status:dropped": "Dropped",
}


def desired_status(state, state_reason, labels):
    """The board Status for an issue, or None to leave the card as it is."""
    if "status:dropped" in labels or state_reason == "NOT_PLANNED":
        return "Dropped"
    if state == "CLOSED":
        return "Done"
    for label, status in LABEL_TO_STATUS.items():
        if label in labels:
            return status
    return None


def graphql(query, **variables):
    cmd = ["gh", "api", "graphql", "-f", f"query={query}"]
    for k, v in variables.items():
        cmd += ["-F" if isinstance(v, int) else "-f", f"{k}={v}"]
    for attempt in range(4):
        out = subprocess.run(cmd, capture_output=True, text=True)
        if out.returncode == 0:
            return json.loads(out.stdout)["data"]
        if not re.search(r"HTTP 5\d\d|rate limit|timed out", out.stderr, re.I) or attempt == 3:
            sys.exit(out.stderr.strip())
        time.sleep(5 * (attempt + 1))  # GitHub answers a long run of mutations with an odd 502/504


PROJECT = """
query($owner: String!, $number: Int!, $cursor: String) {
  user(login: $owner) { projectV2(number: $number) {
    id
    field(name: "Status") { ... on ProjectV2SingleSelectField { id options { id name } } }
    items(first: 100, after: $cursor) {
      pageInfo { hasNextPage endCursor }
      nodes {
        id
        fieldValueByName(name: "Status") { ... on ProjectV2ItemFieldSingleSelectValue { name } }
        content { ... on Issue { id number state stateReason labels(first: 30) { nodes { name } } } }
      }
    }
  } }
}"""

REPO_ISSUES = """
query($owner: String!, $repo: String!, $cursor: String) {
  repository(owner: $owner, name: $repo) { issues(first: 100, after: $cursor) {
    pageInfo { hasNextPage endCursor }
    nodes { id number }
  } }
}"""

ADD = "mutation($p: ID!, $c: ID!) { addProjectV2ItemById(input: {projectId: $p, contentId: $c}) { item { id } } }"

SET = """mutation($p: ID!, $i: ID!, $f: ID!, $o: String!) {
  updateProjectV2ItemFieldValue(input: {projectId: $p, itemId: $i, fieldId: $f, value: {singleSelectOptionId: $o}}) {
    projectV2Item { id } } }"""


ONE = """
query($owner: String!, $repo: String!, $number: Int!) {
  repository(owner: $owner, name: $repo) { issue(number: $number) {
    id number state stateReason labels(first: 30) { nodes { name } }
    projectItems(first: 20) { nodes { id project { id number }
      fieldValueByName(name: "Status") { ... on ProjectV2ItemFieldSingleSelectValue { name } } } }
  } }
}"""

FIELD = """
query($owner: String!, $number: Int!) {
  user(login: $owner) { projectV2(number: $number) {
    id field(name: "Status") { ... on ProjectV2SingleSelectField { id options { id name } } }
  } }
}"""

PR_LINKS = """
query($owner: String!, $repo: String!, $number: Int!) {
  repository(owner: $owner, name: $repo) { pullRequest(number: $number) {
    closingIssuesReferences(first: 10) { nodes { number labels(first: 30) { nodes { name } } } }
  } }
}"""


def rest(*args):
    out = subprocess.run(["gh", "api", *args], capture_output=True, text=True)
    if out.returncode != 0:
        sys.exit(out.stderr.strip())


def check_options(project):
    """Status name -> option id. Names match without case, so the board's default "In Progress" counts."""
    have = {o["name"].casefold(): o["id"] for o in project["field"]["options"]}
    wanted = set(LABEL_TO_STATUS.values()) | {"Done"}
    missing = sorted(w for w in wanted if w.casefold() not in have)
    if missing:
        names = ", ".join(o["name"] for o in project["field"]["options"])
        sys.exit(f"Add these Status options to the board first: {', '.join(missing)} (the board has: {names})")
    return {w: have[w.casefold()] for w in wanted}


def sync_one(a):
    project = graphql(FIELD, owner=a.owner, number=a.project)["user"]["projectV2"]
    options = check_options(project)
    issue = graphql(ONE, owner=a.owner, repo=a.repo, number=a.issue)["repository"]["issue"]
    if issue is None:
        print(f"#{a.issue} is a pull request or does not exist; nothing to do")
        return
    item = next((i for i in issue["projectItems"]["nodes"] if i["project"]["number"] == a.project), None)
    if item is None:
        print(f"add #{a.issue}")
        if a.dry_run:
            return
        item = graphql(ADD, p=project["id"], c=issue["id"])["addProjectV2ItemById"]["item"]
        item["fieldValueByName"] = None
    labels = {l["name"] for l in issue["labels"]["nodes"]}
    want = desired_status(issue["state"], issue["stateReason"], labels)
    have = (item.get("fieldValueByName") or {}).get("name")
    if want and want.casefold() != (have or "").casefold():
        print(f"#{a.issue}: {have} -> {want}")
        if not a.dry_run:
            graphql(SET, p=project["id"], i=item["id"], f=project["field"]["id"], o=options[want])
    else:
        print(f"#{a.issue}: {have} (no change)")


def pr_ready(a):
    pr = graphql(PR_LINKS, owner=a.owner, repo=a.repo, number=a.pr_ready)["repository"]["pullRequest"]
    for issue in pr["closingIssuesReferences"]["nodes"]:
        labels = {l["name"] for l in issue["labels"]["nodes"]}
        if "status:review" in labels:
            continue
        print(f"#{issue['number']}: status:review")
        if a.dry_run:
            continue
        for old in labels:
            if old.startswith("status:"):
                rest(f"repos/{a.owner}/{a.repo}/issues/{issue['number']}/labels/{old}", "-X", "DELETE")
        rest(f"repos/{a.owner}/{a.repo}/issues/{issue['number']}/labels", "-X", "POST", "-f", "labels[]=status:review")


def paged(query, path, **variables):
    cursor = None
    while True:
        args = dict(variables)
        if cursor:
            args["cursor"] = cursor
        data = graphql(query, **args)
        node = data
        for key in path:
            node = node[key]
        yield data, node["nodes"]
        if not node["pageInfo"]["hasNextPage"]:
            return
        cursor = node["pageInfo"]["endCursor"]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--owner", required=True)
    ap.add_argument("--project", type=int, required=True)
    ap.add_argument("--repo", default="Megaman-Maverick")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--issue", type=int)
    ap.add_argument("--pr-ready", type=int)
    a = ap.parse_args()
    if a.issue:
        sync_one(a)
        return
    if a.pr_ready:
        pr_ready(a)
        return

    items, project = [], None
    for data, nodes in paged(PROJECT, ["user", "projectV2", "items"], owner=a.owner, number=a.project):
        project = data["user"]["projectV2"]
        items += nodes
    options = check_options(project)

    on_board = {i["content"]["id"] for i in items if i["content"]}
    for _, nodes in paged(REPO_ISSUES, ["repository", "issues"], owner=a.owner, repo=a.repo):
        for issue in nodes:
            if issue["id"] not in on_board:
                print(f"add #{issue['number']}")
                if not a.dry_run:
                    graphql(ADD, p=project["id"], c=issue["id"])

    changed = 0
    for item in items:
        issue = item["content"]
        if not issue:
            continue
        labels = {l["name"] for l in issue["labels"]["nodes"]}
        want = desired_status(issue["state"], issue["stateReason"], labels)
        have = (item["fieldValueByName"] or {}).get("name")
        if want and want.casefold() != (have or "").casefold():
            changed += 1
            print(f"#{issue['number']}: {have} -> {want}")
            if not a.dry_run:
                graphql(SET, p=project["id"], i=item["id"], f=project["field"]["id"], o=options[want])
    print(f"{changed} cards changed" + (" (dry run)" if a.dry_run else ""))
    print("Cards added in this run get their Status on the next run.")


if __name__ == "__main__":
    main()

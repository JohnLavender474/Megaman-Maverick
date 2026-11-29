#!/usr/bin/env python3
"""Create a mega-refactor item ticket and give it the next free item ID, safely across parallel sessions.

The ticket is created first with the placeholder title `Item ???: <name>`. Then the ID is worked out only from the
tickets with a lower number (see `next_item_id`). GitHub never gives two tickets the same number, so two sessions that
run at once get different IDs. The script uses only REST, so it works on the laptop and in Claude on the web.

Usage:
  new_item.py --name "Rush Spring" --type feature --objectives O4,O9 [--status idea] [--depends 190]
              [--goal "One or two sentences."] [--folder <repo root>] [--dry-run]
  new_item.py --resume <ticket number> [--folder <repo root>]     # finish a placeholder that a failed run left
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import sys

REPO = "JohnLavender474/Megaman-Maverick"
PLACEHOLDER = "Item ???: "
ITEM_TITLE = re.compile(r"^Item (\d{3}): ")
TYPES = ("refactor", "feature", "test", "tooling", "research", "bugs")
STATUSES = ("idea", "planned", "active", "blocked")


def next_item_id(tickets, own_number):
    """The item ID of ticket `own_number`.

    `tickets` is a list of (number, title) of the repo's issues in any state. Only tickets with a lower number count:
    the highest `Item NNN:` ID among them, plus one for each placeholder among them, plus one. A placeholder below
    this ticket gets its ID from the same rule, so the two never take the same ID, whether it has been renamed yet or
    not.
    """
    highest, placeholders = -1, 0
    for number, title in tickets:
        if number >= own_number:
            continue
        m = ITEM_TITLE.match(title)
        if m:
            highest = max(highest, int(m.group(1)))
        elif title.startswith(PLACEHOLDER):
            placeholders += 1
    return f"{highest + placeholders + 1:03d}"


def gh(*args, data=None):
    cmd = ["gh", "api", *args]
    if data is not None:
        cmd += ["--input", "-"]
    p = subprocess.run(cmd, input=json.dumps(data) if data is not None else None, capture_output=True, text=True)
    if p.returncode != 0:
        sys.exit(f"gh api {' '.join(args)}: {p.stderr.strip()}")
    return json.loads(p.stdout) if p.stdout.strip() else None


def all_tickets():
    out, page = [], 1
    while True:
        batch = gh(f"repos/{REPO}/issues?state=all&per_page=100&page={page}")
        out += [(i["number"], i["title"]) for i in batch if "pull_request" not in i]
        if len(batch) < 100:
            return out
        page += 1


def slugify(name):
    return re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")[:40].rstrip("-")


def write_folder(root, item_id, name, number, a):
    folder = os.path.join(root, "docs/mega-refactor/items", f"{item_id}-{slugify(name)}")
    if os.path.exists(folder):
        sys.exit(f"{folder} exists already")
    shutil.copytree(os.path.join(root, "docs/mega-refactor/_templates/item"), folder)
    p = os.path.join(folder, "ITEM.md")
    s = open(p).read()
    s = s.replace("# <id>: <title>", f"# {item_id}: {name}")
    s = s.replace("- Ticket: #<n> (the status is on the ticket)", f"- Ticket: #{number}")
    if a and a.type:
        s = re.sub(r"^- Type: .*$", f"- Type: {a.type}", s, flags=re.M)
        objectives = ", ".join(f"`{o}`" for o in a.objectives.split(","))
        s = re.sub(r"^- Objectives: .*$", f"- Objectives: {objectives}", s, flags=re.M)
        if a.depends:
            depends = ", ".join(f"`{d.strip()}`" for d in a.depends.split(","))
            s = re.sub(r"^- Depends on: .*$", f"- Depends on: {depends}", s, flags=re.M)
        if a.goal:
            s = s.replace("What the item gives, and why.", a.goal)
    open(p, "w").write(s)
    return folder


def finish(number, name, root, a):
    item_id = next_item_id(all_tickets(), number)
    gh(f"repos/{REPO}/issues/{number}", "-X", "PATCH", data=dict(title=f"Item {item_id}: {name}"))
    print(f"Item {item_id}: #{number}")
    if root:
        print(write_folder(root, item_id, name, number, a))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--name")
    ap.add_argument("--type", choices=TYPES)
    ap.add_argument("--objectives", help="comma-separated, the main objective first, e.g. O4,O9")
    ap.add_argument("--status", choices=STATUSES, default="idea")
    ap.add_argument("--depends", help="comma-separated item IDs")
    ap.add_argument("--goal", default="")
    ap.add_argument("--folder", metavar="REPO_ROOT", help="also copy the item template into docs/mega-refactor/items/")
    ap.add_argument("--resume", type=int, metavar="TICKET")
    ap.add_argument("--dry-run", action="store_true", help="print the ID the next new ticket would get")
    a = ap.parse_args()

    if a.resume:
        title = gh(f"repos/{REPO}/issues/{a.resume}")["title"]
        if not title.startswith(PLACEHOLDER):
            sys.exit(f"#{a.resume} is not a placeholder: {title}")
        finish(a.resume, title[len(PLACEHOLDER):], a.folder, None)
        return
    if not (a.name and a.type and a.objectives):
        ap.error("--name, --type and --objectives are required")
    objectives = [o.strip() for o in a.objectives.split(",")]
    if any(not re.fullmatch(r"O\d", o) for o in objectives):
        ap.error("objectives look like O1,O4")
    if a.dry_run:
        tickets = all_tickets()
        print(f"next ID (if no other session creates one first): {next_item_id(tickets, 10 ** 9)}")
        return

    depends = ", ".join(f"`{d.strip()}`" for d in a.depends.split(",")) if a.depends else "none"
    body = "\n".join([
        f"Type `{a.type}` · objectives {', '.join('`' + o + '`' for o in objectives)}",
        f"Depends on: {depends}", "", "Docs: `ITEM.md` in this item's folder in `docs/mega-refactor/items/`.",
        "", "## Goal", "", a.goal or "_To write._"])
    labels = ["mega-refactor", "item", f"type:{a.type}", f"status:{a.status}"] + objectives
    ticket = gh(f"repos/{REPO}/issues", "-X", "POST", data=dict(title=PLACEHOLDER + a.name, body=body, labels=labels))
    print(f"created #{ticket['number']} (placeholder; if this run fails, finish it with --resume {ticket['number']})")
    finish(ticket["number"], a.name, a.folder, a)


if __name__ == "__main__":
    main()

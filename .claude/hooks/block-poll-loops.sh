#!/usr/bin/env bash
input=$(cat)
tool=$(printf '%s' "$input" | jq -r '.tool_name // empty')
cmd=$(printf '%s' "$input" | jq -r '.tool_input.command // empty')

flat=$(printf '%s' "$cmd" | tr '\n' ' ')

reason=""
advice='No waiters (`docs/ways-of-working/git.md`). Run a long command itself with `run_in_background` and wait for its completion notification, or run it in the foreground with a timeout. For CI, run `utils/github_board/run.sh ci-wait` in the background. To find a process, list PIDs with `ps` and check `/proc/<pid>/cwd`.'
if [ "$tool" = "Monitor" ]; then
  reason="the \`Monitor\` tool (a waiter can outlive the work it waits for)"
elif [ -z "$cmd" ]; then
  exit 0
elif printf '%s' "$flat" | grep -Eq '(^|[;&|({[:space:]])(until|while)[[:space:]].*[[:space:];]sleep[[:space:]]'; then
  reason="a wait loop with \`sleep\`"
elif printf '%s' "$flat" | grep -Eq '(^|[;&|({[:space:]])pgrep[[:space:]][^;|&]*-[a-zA-Z]*f'; then
  reason="\`pgrep -f\` (it also matches the shell whose command line holds the pattern)"
elif printf '%s' "$flat" | grep -Eq '(^|[;&|({[:space:]/])(gradlew|gradle)[[:space:]]([^;|&]*[[:space:]])?--stop([[:space:]]|$)'; then
  reason='`gradle --stop`'
  advice="It also stops the busy daemons: a play test or another session's build dies (\`docs/ways-of-working/git.md\`). To free memory, stop only the idle daemons: \`utils/gradle_daemons/run.sh stop-idle\`."
elif printf '%s' "$flat" | grep -Eq '(^|[;&|({[:space:]])tail[[:space:]]([^;|&]*[[:space:]])?(-[a-zA-Z0-9+]*[fF]|--follow)([[:space:]=]|$)'; then
  reason="\`tail -f\` or \`tail -F\` (it never exits)"
fi

[ -z "$reason" ] && exit 0

jq -n --arg r "Blocked: $reason. $advice" '{
  hookSpecificOutput: {
    hookEventName: "PreToolUse",
    permissionDecision: "deny",
    permissionDecisionReason: $r
  }
}'

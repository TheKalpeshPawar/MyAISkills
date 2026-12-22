#!/usr/bin/env bash
# Starts an installed app with an empty home folder and waits until it has listed a skill.
# Usage: packaging/check-start.sh <program>
set -euo pipefail
home=$(mktemp -d)
mkdir -p "$home/.claude/skills/tea-maker" "$home/data"
printf -- '---\nname: tea-maker\ndescription: Makes tea.\n---\nBoil the water.\n' >"$home/.claude/skills/tea-maker/SKILL.md"
unset CLAUDE_CONFIG_DIR
java_home_folder=$home
data="$home/data/MyAISkills"
case "$(uname -s)" in
    Darwin) data="$home/Library/Application Support/MyAISkills" ;;
    MINGW* | MSYS*)
        java_home_folder=$(cygpath -w "$home")
        LOCALAPPDATA=$(cygpath -w "$home/data")
        export LOCALAPPDATA ;;
    *) export XDG_DATA_HOME="$home/data" ;;
esac
export JAVA_TOOL_OPTIONS="-Duser.home=$java_home_folder"
"$@" >"$home/log" 2>&1 &
pid=$!
listed=no
for _ in $(seq 60); do
    if grep -q tea-maker "$data/handover/library.json" 2>/dev/null; then listed=yes; break; fi
    sleep 1
done
sleep 5
running=no
if kill -0 "$pid" 2>/dev/null; then running=yes; fi
if [ "${OS:-}" = Windows_NT ]; then taskkill //F //T //IM MyAISkills.exe >/dev/null || true; else pkill -P "$pid" || true; kill "$pid" 2>/dev/null || true; fi
cat "$home/log"
echo "Listed the skill: $listed. Still running after that: $running."
[ "$listed" = yes ] && [ "$running" = yes ]

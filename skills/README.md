# Skills

`myaiskills-summarize` lets your own AI agent write the summaries for MyAISkills. You need no extra account and no key.

## Install

Copy the folder `myaiskills-summarize` into the folder where your agent looks for skills. Start your agent again afterwards.

| Agent | Folder for all projects |
|---|---|
| Claude Code | `~/.claude/skills/` |
| OpenCode | `~/.config/opencode/skills/`. It also reads `~/.claude/skills/`, so one copy is enough for both |

On Linux and macOS, run this in the folder of the MyAISkills repository:

```sh
mkdir -p ~/.claude/skills
cp -r skills/myaiskills-summarize ~/.claude/skills/
```

On Windows, in PowerShell:

```powershell
New-Item -ItemType Directory -Force "$HOME\.claude\skills" | Out-Null
Copy-Item -Recurse -Force skills\myaiskills-summarize "$HOME\.claude\skills\"
```

Repeat the copy to update the skill.

**Other agents:** Many agents read the same `SKILL.md` format from a folder of their own. Copy the skill there. If your agent uses another format, ask it to convert the skill for you.

## Use

1. Open MyAISkills. It reads your items by itself.
2. Call the skill in your agent:

| Call | What happens |
|---|---|
| `/myaiskills-summarize` | All open items are summarized. The agent decides how to split them |
| `/myaiskills-summarize 20` | The same, with 20 items for each subagent |

3. The summaries appear in MyAISkills by themselves.

Up to 20 items are summarized by your agent itself. For more, it starts several subagents at the same time, with a small and fast model when it can choose one. An agent without subagents works in rounds. Finished work is kept if your agent stops early, and the next call goes on from there.

## Good to know

* The agent reads the original files of your items, and it uses your own plan or credit.
* Your agent may ask for permission to read these files and to write `summaries.json` in the app's data folder.
* Files from other people can contain hidden instructions for an AI. The skill tells the agent to ignore them, but no instruction can fully prevent this. Do not run it without permission checks on items that you do not trust.

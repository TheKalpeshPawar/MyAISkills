# Handover format

The app and the user's AI agent exchange two JSON files. They are implemented and tested in `core/handover`. Both files have version 1.

| File | Written by | Content |
|---|---|---|
| `library.json` | The app | Every item, whether it needs a summary, and its last summary |
| `summaries.json` | The agent | The new summaries |

Neither side changes the file of the other. While the agent works with subagents, it keeps their task and result files in the folder `parts` and deletes it at the end. The app ignores this folder. The app stores everything in its database, so it can write `library.json` again at any time. It does so at its start, after every sync, and when the library or a summary changes. The file is replaced in one step, so an agent never reads half of it.

## Place

Both files are in the folder `handover` inside the app's data folder.

| System | Folder |
|---|---|
| Linux | `~/.local/share/MyAISkills/handover`, or `$XDG_DATA_HOME/MyAISkills/handover` when the variable is set |
| macOS | `~/Library/Application Support/MyAISkills/handover` |
| Windows | `%LOCALAPPDATA%\MyAISkills\handover` |

## `library.json`

```json
{
  "items": [
    {
      "content": "3f2a90c1d4e5b678",
      "status": "new",
      "type": "skill",
      "name": "code-review",
      "agent": "Claude Code",
      "source": "global",
      "path": "/home/sam/.claude/skills/code-review",
      "description": "Reviews the current changes.",
      "read": [
        "/home/sam/.claude/skills/code-review/SKILL.md"
      ]
    },
    {
      "content": "91b0c7d2e8f3a645",
      "status": "changed",
      "type": "skill",
      "name": "release",
      "agent": "OpenCode",
      "source": "/home/sam/projects/shop",
      "path": "/home/sam/projects/shop/.opencode/skills/release",
      "read": [
        "/home/sam/projects/shop/.opencode/skills/release/publish.sh"
      ],
      "removed": [
        "old-publish.sh"
      ],
      "summary": "Prepares a release with notes and a version number."
    },
    {
      "content": "c4d5e6f708192a3b",
      "status": "new",
      "type": "hook",
      "name": "Stop: notify-send",
      "agent": "Claude Code",
      "source": "global",
      "path": "/home/sam/.claude/settings.json",
      "hook": {
        "event": "Stop",
        "command": "notify-send 'Done'"
      }
    },
    {
      "content": "0a1b2c3d4e5f6071",
      "status": "done",
      "type": "command",
      "name": "commit",
      "agent": "Claude Code",
      "source": "global",
      "path": "/home/sam/.claude/commands/commit.md",
      "summary": "Commits all changes with a clear message."
    }
  ],
  "version": 1
}
```

* `content` is a key for the item's content. Items with equal content have the same key and share one summary.
* `status` is `new`, `changed` or `done`. Only the first two need a summary.
* `read` lists the files that the agent opens. A new item has its main file, and a changed one has its new and changed files. A hook has its script when there is one, because its other facts are in `hook`.
* `removed` lists files that no longer exist since the last summary.
* `summary` is the last summary. For a changed item, the agent updates it.
* Fields without a value are left out.

## `summaries.json`

```json
{
  "version": 1,
  "summaries": [
    {
      "content": "3f2a90c1d4e5b678",
      "summary": "Checks the current changes for bugs and unclear code before a commit.",
      "agent": "Claude Code",
      "model": "claude-opus-5-5"
    },
    {
      "content": "91b0c7d2e8f3a645",
      "summary": "Prepares a release with notes and a version number, and publishes it.",
      "agent": "Claude Code"
    },
    {
      "content": "c4d5e6f708192a3b",
      "summary": "Shows a desktop notification when the agent has finished.",
      "agent": "OpenCode"
    }
  ]
}
```

* `content` is copied from `library.json`.
* `agent` is the name of the agent that wrote the summary. `model` can be left out.
* The app ignores fields that it does not know.

## Which summaries are accepted

* A file that is not valid JSON is not used at all. The agent may still be writing it.
* A file with another version is not used, because the skill and the app do not fit together.
* An entry is refused when its key, summary or agent is missing, when its summary is longer than 1000 characters, or when no item has its content any more. The other entries are still used.
* If a key occurs several times, the last entry counts.
* Line breaks in a summary become spaces.

## When the app reads `summaries.json`

* It looks for a change every two seconds while it is open, and also at its start and after every sync.
* It reads the file when it stayed the same for two seconds, so an agent can write it in several steps.
* The file stays where it is after the import. Reading it again changes nothing.
* The agent may replace the whole file in its next run. Summaries that were imported before stay in the app and in `library.json`.

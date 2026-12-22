# Domain rules

These rules are implemented and tested in `core/model`, in the package `com.thekalpeshpawar.myaiskills.core.model`.

## Sources and groups

* A source is either the Global group or a directory that the user selected.
* Items are grouped by source, with Global first and then directories by path. A source without items is still shown.
* If a selected directory contains a folder that is also a global location, such as `~/.claude` in the home directory, the folder is shown in the Global group only.

## Selection

* Every source follows the global selection of agents until it gets its own choice.
* "Select All" chooses every agent of a source. The source follows the global selection again when that already contains all of them.
* A source that gets another agent is synced at once. The items of an agent that is switched off are hidden at once.
* An empty choice switches a source off. This also works for the Global group.

## Overrides

The app compares items that have the same agent, type and exact name. Each agent has one policy for each item type, which the agent catalogue provides.

| Rule | Meaning |
|---|---|
| `ALL_APPLY` | Every item stays in use. |
| `GLOBAL_WINS` | The global item replaces the one in a directory. Directories do not replace each other. |
| `NEAREST_WINS` | The item nearest to the working directory replaces those above it and the global one. |
| `GLOBAL_THEN_NEAREST` | The global item replaces every other one. Without it, the nearest item replaces those above it. |

* A selected directory is compared with the selected directories above it. The reach is none, the repository root or the whole filesystem.
* Items inside a plugin never take part, because their names carry the plugin's name.
* Items without a known policy get no mark.

Policies found in the agents' documentation on 2026-12-20. A dash means that the documentation gives no rule, so the app shows no mark.

| Agent | Skills | Agents | Commands | Parent reach |
|---|---|---|---|---|
| Claude Code | `GLOBAL_WINS` | `NEAREST_WINS` | `GLOBAL_WINS` | Repository |
| OpenCode | `NEAREST_WINS` | `NEAREST_WINS` | `NEAREST_WINS` | Filesystem |
| Codex | None | - | None | None |
| Gemini CLI | `NEAREST_WINS` | - | `NEAREST_WINS` | None |
| GitHub Copilot | `NEAREST_WINS` | `GLOBAL_THEN_NEAREST` | None | Repository |
| Cursor | - | `NEAREST_WINS` | None | None |
| Grok | `NEAREST_WINS` | - | `NEAREST_WINS` | Repository |
| Qwen Code | - | `NEAREST_WINS` | `NEAREST_WINS` | None |

Hooks of every agent all run, so they use `ALL_APPLY`. The shared `.agents` folder has no policy, because each agent that reads it has its own rule.

In Claude, a skill also replaces a command with the same name. The app does not compare different item types yet.

## Linked items

A symlinked item is shown in every place that links to it, with the path of its original.

## Summaries

* Every file of an item is hashed. Items with equal content share one summary.
* An item without a summary needs its main file only, for example `SKILL.md`.
* A changed item needs its new and changed files only.
* The user's own AI agent writes the summaries. The app never contacts an AI service.
* The app gives the agent the paths of the files, and the agent opens them itself. The user decides what the agent may read.
* `handover-format.md` describes the files that the app and the agent exchange.
* Each summary records which agent wrote it, and the model when it is known.

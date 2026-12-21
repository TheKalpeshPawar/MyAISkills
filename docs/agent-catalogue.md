# Agent catalogue

The catalogue is in `core/catalogue`. It was checked against each agent's documentation on 2026-12-20. Global folders are inside the user's home directory on Linux, macOS and Windows.

| Agent | Project folder | Global folder | Variable that moves it | Items |
|---|---|---|---|---|
| Claude Code | `.claude` | `~/.claude` | `CLAUDE_CONFIG_DIR` | Skills, agents, commands, hooks, plugins |
| OpenCode | `.opencode` | `~/.config/opencode` | None listed | Skills, agents, commands, plugins |
| Codex | `.codex` | `~/.codex` | `CODEX_HOME` | Agents, prompts (global only), hooks |
| Gemini CLI | `.gemini` | `~/.gemini` | None listed | Skills, agents, commands, hooks, extensions |
| GitHub Copilot | `.github` | `~/.copilot` | `COPILOT_HOME` | Skills, agents, hooks, plugins |
| Cursor | `.cursor` | `~/.cursor` | None listed | Skills, agents, hooks, local plugins |
| Grok | `.grok` | `~/.grok` | `GROK_HOME` | Skills, agents, commands, hooks, plugins |
| Qwen Code | `.qwen` | `~/.qwen` | None listed | Skills, agents, commands, hooks, extensions |
| Shared (`.agents`) | `.agents` | `~/.agents` | None listed | Skills |

## Notes

* A folder counts as found only when it holds at least one of its listed locations. Most repositories have a `.github` folder that has nothing to do with Copilot.
* Codex keeps its skills in the shared `.agents` folder.
* Plugins that Codex installs are not listed, because the documentation does not say where they are stored.
* Cursor commands are not listed, because their documentation page no longer exists.
* Windsurf and Kiro are not in the catalogue, because their documentation could not be read reliably.
* The override policies are in `domain-rules.md`.

## Sources

* Claude Code: <https://code.claude.com/docs/en/skills>, `/sub-agents`, `/hooks` and `/plugins-reference`
* OpenCode: <https://opencode.ai/docs/skills/>, `/agents/`, `/commands/` and `/plugins/`
* Codex: <https://developers.openai.com/codex/skills>, `/subagents`, `/custom-prompts` and `/hooks`
* Gemini CLI: <https://github.com/google-gemini/gemini-cli/tree/main/docs>
* GitHub Copilot: <https://docs.github.com/en/copilot/reference/copilot-cli-reference/cli-command-reference> and `/cli-config-dir-reference`
* Cursor: <https://cursor.com/docs/skills>, `/subagents`, `/hooks` and `/plugins`
* Grok: the user guide that is installed in `~/.grok/docs/user-guide`
* Qwen Code: <https://github.com/QwenLM/qwen-code/tree/main/docs/users>

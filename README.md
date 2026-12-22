# MyAISkills

MyAISkills is a desktop app for Linux, macOS and Windows that shows which AI skills, agents, commands, plugins and hooks are installed on your computer. It is for people who install many of them and then forget what they have.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/library-dark.png">
  <img alt="The Library lists the items of each folder with a short summary" src="docs/screenshots/library.png">
</picture>

* **Everything in one list:** the global folders of your AI agents and the project folders that you choose.
* **Search and filters:** by name, summary, type, agent and folder.
* **Collapsible folders:** click the header of a folder to hide or show its items. The app remembers it.
* **Overrides:** you see which item replaces another one with the same name.
* **Optional AI summaries:** your own AI agent writes them through a skill. The app needs no account and no key.
* **Any size:** Ctrl with plus and minus makes everything bigger or smaller, or Cmd on macOS. Ctrl with 0 goes back.
* **Read only:** the app never changes the folders of your agents, and it sends nothing over the network.

Click an item to see its summary, its location and the content of its file:

![The details of a skill beside the list](docs/screenshots/details.png)

It knows Claude Code, OpenCode, Codex, Gemini CLI, GitHub Copilot, Cursor, Grok, Qwen Code and the shared `.agents` folder.

## Install

Download the file for your system from the [latest release](https://github.com/TheKalpeshPawar/MyAISkills/releases/latest). You do not need Java for these files.

| System | File | How to install |
|---|---|---|
| Ubuntu | `ubuntu-x64.deb` | `sudo apt install ./MyAISkills-*.deb` |
| Fedora | `fedora-x64.rpm` | `sudo dnf install ./MyAISkills-*.rpm` |
| Arch Linux | `arch-x64.pkg.tar.zst` | `sudo pacman -U MyAISkills-*.pkg.tar.zst` |
| Any Linux system | `linux-x64.AppImage` | Nothing to install: make the file executable and open it |
| Windows | `windows-x64.exe` | Open the file |
| macOS with an Apple chip | `macos-arm64.dmg` | Open the file and drag the app to Applications |
| macOS with an Intel chip | `macos-x64.dmg` | Open the file and drag the app to Applications |

The files are not signed, so Windows and macOS warn you at the first start:

* **Windows:** choose "More info", then "Run anyway".
* **macOS:** try to open the app once, then choose "Open Anyway" in System Settings under Privacy & Security.

To update the app, install the file of the newer release.

> Every version is built, installed and started automatically on Linux, Windows and macOS. Only the Linux version has been used by a person so far.

### Build from source

A script builds the app and installs it for your user only. You need Git and a full JDK, version 17 or newer.

Linux and macOS:

```sh
curl -fsSL https://raw.githubusercontent.com/TheKalpeshPawar/MyAISkills/main/install.sh | sh
```

Windows, in PowerShell:

```powershell
irm https://raw.githubusercontent.com/TheKalpeshPawar/MyAISkills/main/install.ps1 | iex
```

You can also clone the repository and run `./install.sh` or `powershell -ExecutionPolicy Bypass -File .\install.ps1` in its folder.

The first build downloads its tools and libraries, so it takes longer than later ones. Run the same command again to update the app.

| System | The script installs to |
|---|---|
| Linux | `~/.local/lib/myaiskills`, with a menu entry and the command `~/.local/bin/myaiskills` |
| macOS | `~/Applications/MyAISkills.app` |
| Windows | `%LOCALAPPDATA%\Programs\MyAISkills`, with a Start menu entry |

### Remove the app

Uninstall the package in the usual way of your system. If you used the script, delete the installed files instead. The app's saved data is in `~/.local/share/MyAISkills` on Linux, `~/Library/Application Support/MyAISkills` on macOS and `%LOCALAPPDATA%\MyAISkills` on Windows.

## Use

1. Open the app. If you want to see projects too, add their folders in Sources.
2. The app reads everything at its start and when you add a folder. Click "Sync" after you changed something while it is open.

### AI summaries

The app lists your items in a file, and the skill `myaiskills-summarize` makes your AI agent read them and write a short summary of each.

1. Install the skill for Claude Code or OpenCode, as described in [skills/README.md](skills/README.md). Other agents can use it too.
2. Open MyAISkills, so that it lists your items for the agent.
3. Call `/myaiskills-summarize` in your agent. For large libraries it uses subagents, and `/myaiskills-summarize 20` gives each of them 20 items.

The summaries appear in the app by themselves. The agent reads the full files of your items and uses your own plan or credit.

## Develop

| Task | Command |
|---|---|
| Run the app | `./gradlew :app:run` |
| Run all tests | `./gradlew allTests` |
| Draw the screenshots to `app/build/screenshots` | `./gradlew :app:jvmTest --tests "*ScreenshotTest" --rerun` |

The app is written in Kotlin with Compose Multiplatform.

* `docs/domain-rules.md` describes how the app groups items and marks overrides.
* `docs/agent-catalogue.md` lists the supported agents and their folders.
* `docs/handover-format.md` describes the files that the app and an AI agent exchange.

## License

[MIT](LICENSE). The fonts and icons have their own licenses, which are in `core/designsystem/src/commonMain/composeResources/files/licenses/`.

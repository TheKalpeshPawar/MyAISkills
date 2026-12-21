package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlin.test.Test

class HookEntriesTest {
    private fun hook(key: String, command: String, matcher: String? = null, name: String? = null, text: String? = null) =
        HookEntry(key, key.substringBefore('/'), matcher, name, text, command)

    @Test
    fun `nested hooks share the matcher of their group`() {
        val json = """
            {
              // comment
              "env": {"API_KEY": "secret"},
              "hooks": {
                "PreToolUse": [
                  {"matcher": "Bash", "hooks": [
                    {"type": "command", "command": "a.sh", "statusMessage": "Checking"},
                    {"type": "http", "url": "https://example.com"},
                  ]},
                  {"matcher": "", "hooks": [{"type": "prompt", "prompt": "Is it safe?"}]}
                ],
                "Stop": [{"hooks": [{"command": "b.sh", "name": "done"}]}]
              }
            }
        """.trimIndent()

        assertThat(parseJsonHooks(json)).isEqualTo(
            listOf(
                hook("PreToolUse/0/0", "a.sh", "Bash", text = "Checking"),
                hook("PreToolUse/0/1", "https://example.com", "Bash").copy(isCommand = false),
                hook("PreToolUse/1/0", "Is it safe?").copy(isCommand = false),
                hook("Stop/0/0", "b.sh", name = "done"),
            ),
        )
    }

    @Test
    fun `flat hooks are read too`() {
        val json = """{"version": 1, "hooks": {
            "afterFileEdit": [{"command": "./format.sh"}, {"command": "./lint.sh", "matcher": "*.ts"}],
            "preToolUse": [{"type": "command", "bash": "check.sh", "powershell": "check.ps1"}]}}"""

        assertThat(parseJsonHooks(json)).isEqualTo(
            listOf(
                hook("afterFileEdit/0", "./format.sh"),
                hook("afterFileEdit/1", "./lint.sh", "*.ts"),
                hook("preToolUse/0", "check.sh"),
            ),
        )
    }

    @Test
    fun `unexpected content gives no hooks and broken files are told apart`() {
        listOf("", "{}", """{"hooks": []}""", """{"hooks": {"Stop": "x"}}""", """{"hooks": {"Stop": [1, {"hooks": [2, {}]}]}}""")
            .forEach { json -> assertThat(parseJsonHooks(json).orEmpty(), name = json).isEmpty() }
        listOf("{", "[]", "text").forEach { json -> assertThat(parseJsonHooks(json), name = json).isNull() }
    }

    @Test
    fun `a hook without a name is named after its event and program`() {
        mapOf(
            "notify-send done" to "Stop: notify-send",
            "LANG=C /usr/bin/jq ." to "Stop: jq",
            "\$TOOL run" to "Stop",
            "[ -f x ] && y" to "Stop",
        ).forEach { (command, name) -> assertThat(hook("Stop/0", command).defaultName(), name = command).isEqualTo(name) }
        assertThat(hook("Stop/0", "Is it safe?").copy(isCommand = false).defaultName()).isEqualTo("Stop")
    }

    @Test
    fun `hooks in TOML tables are read and other tables are not`() {
        val toml = """
            model = "x"
            [mcp_servers.private]
            command = "secret-server"

            [[hooks.PreToolUse]]
            matcher = "^Bash$" # comment
            [[hooks.PreToolUse.hooks]]
            type = "command"
            command = '''
            run "a.py"
            [[hooks.Fake]]
            '''
            timeout = 30
            [[hooks.PreToolUse.hooks]]
            command = "b.sh"
            statusMessage = "Checking"

            [[hooks.PreToolUse]]
            [[hooks.PreToolUse.hooks]]
            command = "c.sh"

            [[hooks.Stop]]
            [[hooks.Stop.hooks]]
            type = "command"
            [features]
            command = "not a hook"
        """.trimIndent()

        assertThat(parseTomlHooks(toml)).containsExactly(
            hook("PreToolUse/0/0", "run \"a.py\"\n[[hooks.Fake]]", "^Bash$"),
            hook("PreToolUse/0/1", "b.sh", "^Bash$", text = "Checking"),
            hook("PreToolUse/1/0", "c.sh"),
        )
        assertThat(parseTomlHooks("")).isEmpty()
    }
}

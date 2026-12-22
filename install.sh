#!/bin/sh
# Builds MyAISkills from source and installs it for the current user on Linux or macOS.
set -eu

fail() {
    echo "Error: $1" >&2
    exit 1
}

check_java() {
    if [ -n "${JAVA_HOME:-}" ]; then
        java_bin="$JAVA_HOME/bin"
    else
        command -v java >/dev/null 2>&1 || fail "Java was not found. Install a JDK, version 17 or newer."
        java_home=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java\.home = //p')
        java_bin="$java_home/bin"
    fi
    [ -x "$java_bin/java" ] || fail "JAVA_HOME does not point to a JDK: $JAVA_HOME"
    version=$("$java_bin/java" -XshowSettings:properties -version 2>&1 |
        sed -n 's/^ *java\.specification\.version = //p')
    case "$version" in
        '' | *[!0-9]*) fail "Java $version is too old. Install a JDK, version 17 or newer." ;;
    esac
    [ "$version" -ge 17 ] || fail "Java $version is too old. Install a JDK, version 17 or newer."
    [ -x "$java_bin/jpackage" ] || fail "This Java has no jpackage tool. Install a full JDK, not only a JRE."
}

check_not_running() {
    if [ "$system" = Darwin ]; then
        programs="$HOME/Applications/MyAISkills.app/Contents/MacOS/MyAISkills"
    else
        programs="$HOME/.local/lib/myaiskills/bin/MyAISkills|$HOME/.local/bin/myaiskills"
    fi
    if pgrep -u "$(id -u)" -f "^($programs)" >/dev/null 2>&1; then
        fail "MyAISkills is open. Close it, then run this script again."
    fi
}

find_source() {
    script_folder=$(CDPATH='' cd -- "$(dirname -- "$0")" 2>/dev/null && pwd) || script_folder=""
    if [ -f "$script_folder/install.sh" ] && [ -f "$script_folder/gradlew" ]; then
        source_folder="$script_folder"
        return
    fi
    command -v git >/dev/null 2>&1 || fail "Git was not found."
    clone_folder=$(mktemp -d)
    trap 'rm -rf "$clone_folder"' EXIT
    git clone --depth 1 "${MYAISKILLS_REPO:-https://github.com/TheKalpeshPawar/MyAISkills.git}" "$clone_folder/source"
    source_folder="$clone_folder/source"
}

install_linux() {
    target="$HOME/.local/lib/myaiskills"
    mkdir -p "$HOME/.local/lib" "$HOME/.local/bin" "$HOME/.local/share/applications"
    rm -rf "$target"
    cp -R "$built/MyAISkills" "$target"
    ln -sf "$target/bin/MyAISkills" "$HOME/.local/bin/myaiskills"
    cp "$source_folder/app/src/commonMain/composeResources/drawable/app_icon.png" "$target/lib/app-icon.png"
    cat >"$HOME/.local/share/applications/myaiskills.desktop" <<DESKTOP
[Desktop Entry]
Type=Application
Name=MyAISkills
Comment=See the AI skills, agents, commands, plugins and hooks on your computer
Exec="$target/bin/MyAISkills"
Icon=$target/lib/app-icon.png
Categories=Development;
StartupWMClass=com-thekalpeshpawar-myaiskills-MainKt
DESKTOP
    echo "Installed. Open MyAISkills from your application menu, or run $HOME/.local/bin/myaiskills"
}

install_macos() {
    target="$HOME/Applications/MyAISkills.app"
    mkdir -p "$HOME/Applications"
    rm -rf "$target"
    cp -R "$built/MyAISkills.app" "$target"
    echo "Installed. Open $target"
}

main() {
    system=$(uname -s)
    case "$system" in
        Linux | Darwin) ;;
        *) fail "This script supports Linux and macOS. Use install.ps1 on Windows." ;;
    esac
    check_not_running
    check_java
    find_source
    (cd "$source_folder" && ./gradlew --console=plain :app:createDistributable </dev/null)
    built="$source_folder/app/build/compose/binaries/main/app"
    check_not_running
    if [ "$system" = Darwin ]; then install_macos; else install_linux; fi
}

main

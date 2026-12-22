#!/bin/sh
# Lays out an already built app as it is installed on Linux.
# Usage: packaging/linux/stage.sh <app folder> <root folder>
set -eu
source_folder=$(CDPATH='' cd -- "$(dirname -- "$0")/../.." && pwd)
install -d "$2/opt" "$2/usr/bin"
cp -R "$1" "$2/opt/myaiskills"
ln -s /opt/myaiskills/bin/MyAISkills "$2/usr/bin/myaiskills"
install -Dm644 "$source_folder/packaging/linux/myaiskills.desktop" "$2/usr/share/applications/myaiskills.desktop"
install -Dm644 "$source_folder/app/icons/app-icon.svg" "$2/usr/share/icons/hicolor/scalable/apps/myaiskills.svg"
install -Dm644 "$source_folder/LICENSE" "$2/usr/share/licenses/myaiskills/LICENSE"

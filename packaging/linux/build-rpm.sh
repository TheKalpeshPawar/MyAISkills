#!/bin/sh
# Packs an already built app for Fedora. Needs jpackage and rpmbuild.
# Usage: packaging/linux/build-rpm.sh <app folder> <version> <target file>
set -eu
source_folder=$(CDPATH='' cd -- "$(dirname -- "$0")/../.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
"${JAVA_HOME:+$JAVA_HOME/bin/}jpackage" --type rpm --app-image "$1" --name MyAISkills --app-version "$2" \
    --description 'See the AI skills, agents, commands, plugins and hooks on your computer' \
    --vendor 'Kalpesh Pawar' --license-file "$source_folder/LICENSE" --linux-rpm-license-type MIT \
    --linux-shortcut --linux-menu-group Development --dest "$work"
mv "$work"/*.rpm "$3"

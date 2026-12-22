#!/bin/sh
# Packs an already built app for Ubuntu and Debian. Needs dpkg-deb.
# Usage: packaging/linux/build-deb.sh <app folder> <version> <target file>
set -eu
scripts=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
"$scripts/stage.sh" "$1" "$work/root"
mkdir -p "$work/root/usr/share/doc/myaiskills" "$work/root/DEBIAN"
mv "$work/root/usr/share/licenses/myaiskills/LICENSE" "$work/root/usr/share/doc/myaiskills/copyright"
rm -r "$work/root/usr/share/licenses"
cat >"$work/root/DEBIAN/control" <<CONTROL
Package: myaiskills
Version: $2
Architecture: amd64
Maintainer: Kalpesh Pawar <172620839+TheKalpeshPawar@users.noreply.github.com>
Homepage: https://github.com/TheKalpeshPawar/MyAISkills
Section: devel
Priority: optional
Installed-Size: $(du -sk "$work/root" | cut -f1)
Depends: libasound2 | libasound2t64, libc6, libfontconfig1, libfreetype6, libgl1, libstdc++6, libx11-6, libxext6, libxi6, libxrender1, libxtst6, xdg-utils
Description: See the AI skills, agents, commands, plugins and hooks on your computer
CONTROL
chmod 755 "$work/root"
dpkg-deb --root-owner-group -Zxz --build "$work/root" "$3"

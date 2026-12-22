#!/bin/sh
# Packs an already built app for Arch Linux.
# Usage: packaging/linux/build-arch.sh <app folder> <version> <target file>
set -eu
source_folder=$(CDPATH='' cd -- "$(dirname -- "$0")/../.." && pwd)
app=$(realpath "$1")
target=$(realpath -m "$3")
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cp "$source_folder/packaging/linux/PKGBUILD" "$work"
cd "$work"
MYAISKILLS_APP="$app" MYAISKILLS_VERSION="$2" MYAISKILLS_SOURCE="$source_folder" \
    PKGDEST="$work" PKGEXT=.pkg.tar.zst makepkg --nodeps
mv "$work"/myaiskills-*.pkg.tar.zst "$target"

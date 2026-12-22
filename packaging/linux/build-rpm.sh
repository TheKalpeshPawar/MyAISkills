#!/bin/sh
# Packs an already built app for Fedora. Needs rpmbuild.
# Usage: packaging/linux/build-rpm.sh <app folder> <version> <target file>
set -eu
scripts=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
app=$(realpath "$1")
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
rpmbuild -bb --target x86_64 --define "_topdir $work" --define "app_version $2" \
    --define "app_folder $app" --define "scripts $scripts" "$scripts/myaiskills.spec"
mv "$work"/RPMS/x86_64/*.rpm "$3"

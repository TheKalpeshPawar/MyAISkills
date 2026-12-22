#!/bin/sh
# Packs an already built app as an AppImage.
# Usage: packaging/linux/build-appimage.sh <app folder> <version> <target file>
set -eu
source_folder=$(CDPATH='' cd -- "$(dirname -- "$0")/../.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
tool="$work/appimagetool"
curl -fsSL -o "$tool" https://github.com/AppImage/appimagetool/releases/download/1.9.1/appimagetool-x86_64.AppImage
echo "ed4ce84f0d9caff66f50bcca6ff6f35aae54ce8135408b3fa33abfc3cb384eb0  $tool" | sha256sum -c -
chmod +x "$tool"
folder="$work/MyAISkills.AppDir"
mkdir -p "$folder/opt"
cp -R "$1" "$folder/opt/myaiskills"
cp "$source_folder/packaging/linux/myaiskills.desktop" "$folder"
cp "$source_folder/app/icons/app-icon.svg" "$folder/myaiskills.svg"
cat >"$folder/AppRun" <<'RUN'
#!/bin/sh
exec "$(dirname -- "$(readlink -f -- "$0")")/opt/myaiskills/bin/MyAISkills" "$@"
RUN
chmod +x "$folder/AppRun"
APPIMAGE_EXTRACT_AND_RUN=1 ARCH=x86_64 VERSION="$2" "$tool" --no-appstream "$folder" "$3"
chmod +x "$3"

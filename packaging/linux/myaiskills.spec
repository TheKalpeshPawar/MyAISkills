# Packs an already built app for Fedora. Use build-rpm.sh.
%global debug_package %{nil}
%global _build_id_links none
%global __os_install_post %{nil}

Name: myaiskills
Version: %{app_version}
Release: 1
Summary: See the AI skills, agents, commands, plugins and hooks on your computer
License: MIT
URL: https://github.com/TheKalpeshPawar/MyAISkills
AutoReqProv: no
Requires: alsa-lib fontconfig freetype glibc hicolor-icon-theme libglvnd-glx libstdc++ libX11 libXext libXi libXrender libXtst xdg-utils

%description
A desktop app that lists the AI skills, agents, commands, plugins and hooks that are installed on a computer.

%install
%{scripts}/stage.sh %{app_folder} %{buildroot}

%files
/opt/myaiskills
/usr/bin/myaiskills
/usr/share/applications/myaiskills.desktop
/usr/share/icons/hicolor/scalable/apps/myaiskills.svg
%license /usr/share/licenses/myaiskills/LICENSE

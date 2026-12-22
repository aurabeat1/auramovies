#!/usr/bin/env bash

readonly AURAMOVIES_LINUX_SHORTCUT_RELATIVE_PATH="usr/share/applications/auramovies.desktop"
readonly AURAMOVIES_LINUX_SHORTCUT_NAME="Auramovies"
readonly AURAMOVIES_LINUX_SHORTCUT_COMMENT="Auramovies Media Player"
readonly AURAMOVIES_LINUX_SHORTCUT_CATEGORIES="AudioVideo;"
readonly AURAMOVIES_LINUX_SHORTCUT_STARTUP_NOTIFY="true"
readonly AURAMOVIES_LINUX_SHORTCUT_STARTUP_WM_CLASS="com-auramovies-app-MainKt"
readonly AURAMOVIES_LINUX_SHORTCUT_MIME_TYPES="x-scheme-handler/auramovies;x-scheme-handler/stremio;"

auramovies_linux_desktop_entry_exists() {
    if [[ $# -ne 1 ]]; then
        return 2
    fi

    local root_dir="$1"
    find "$root_dir" -type f -path "*/${AURAMOVIES_LINUX_SHORTCUT_RELATIVE_PATH}" | grep -q .
}

auramovies_linux_ensure_startup_wm_class() {
    if [[ $# -ne 1 ]]; then
        return 2
    fi

    local desktop_file="$1/$AURAMOVIES_LINUX_SHORTCUT_RELATIVE_PATH"
    [[ -f "$desktop_file" ]] || return 1

    if grep -q '^StartupWMClass=' "$desktop_file"; then
        sed -i "s|^StartupWMClass=.*$|StartupWMClass=${AURAMOVIES_LINUX_SHORTCUT_STARTUP_WM_CLASS}|" "$desktop_file"
    else
        printf 'StartupWMClass=%s\n' "$AURAMOVIES_LINUX_SHORTCUT_STARTUP_WM_CLASS" >> "$desktop_file"
    fi
}

# This apparently gets stripped during repackaging (that's done to patch the deps for deb/rpm) so we need to add the shortcut again.
auramovies_linux_write_desktop_entry() {
    if [[ $# -ne 1 ]]; then
        return 2
    fi

    local root_dir="$1"
    local desktop_file="$root_dir/$AURAMOVIES_LINUX_SHORTCUT_RELATIVE_PATH"
    mkdir -p "$(dirname "$desktop_file")"
    auramovies_linux_write_desktop_entry_file "$desktop_file" "/opt/auramovies/bin/Auramovies %u" "/opt/auramovies/lib/Auramovies.png"
}

auramovies_linux_ensure_uri_handler() {
    if [[ $# -ne 1 ]]; then
        return 2
    fi

    local desktop_file="$1/$AURAMOVIES_LINUX_SHORTCUT_RELATIVE_PATH"
    [[ -f "$desktop_file" ]] || return 1

    local mime_types
    mime_types="$(sed -n 's/^MimeType=//p' "$desktop_file" | head -n 1)"
    if [[ -n "$mime_types" && "$mime_types" != *';' ]]; then
        mime_types+=';'
    fi
    local handler
    local -a handlers
    IFS=';' read -r -a handlers <<< "$AURAMOVIES_LINUX_SHORTCUT_MIME_TYPES"
    for handler in "${handlers[@]}"; do
        [[ -z "$handler" ]] && continue
        if [[ ";$mime_types" != *";$handler;"* ]]; then
            mime_types+="$handler;"
        fi
    done

    if grep -q '^MimeType=' "$desktop_file"; then
        sed -i "s|^MimeType=.*$|MimeType=${mime_types}|" "$desktop_file"
    else
        printf 'MimeType=%s\n' "$mime_types" >> "$desktop_file"
    fi

    if grep -Eq '^Exec=.*%[fF]' "$desktop_file"; then
        sed -i -E 's|^(Exec=.*)%[fF](.*)$|\1%u\2|' "$desktop_file"
    elif ! grep -Eq '^Exec=.*%[uU]' "$desktop_file"; then
        sed -i -E 's|^(Exec=.*)$|\1 %u|' "$desktop_file"
    fi
}

# jpackage drops its own generated entry (/opt/auramovies/lib/<pkg>-<name>.desktop)
# and registers it from the maintainer scripts with xdg-desktop-menu. We ship a
# better one in usr/share/applications, so keeping both meant two icons after
# every install/upgrade. Remove the hook and the file it points at.
auramovies_linux_strip_generated_desktop_integration() {
    if [[ $# -ne 1 ]]; then
        return 2
    fi

    local root_dir="$1"
    local shortcut_path="/${AURAMOVIES_LINUX_SHORTCUT_RELATIVE_PATH}"
    local script script_path entry

    for script in preinst postinst prerm postrm; do
        script_path="$root_dir/DEBIAN/$script"
        [[ -f "$script_path" ]] || continue

        # drop the entries it would install (ours ships in the payload, so it
        # never shows up here) and then the xdg-desktop-menu calls themselves
        while IFS= read -r entry; do
            [[ -z "$entry" || "$entry" == "$shortcut_path" ]] && continue
            rm -f "$root_dir$entry"
        done < <(sed -nE 's/^[[:space:]]*xdg-desktop-menu[[:space:]]+(install|uninstall)[[:space:]]+([^[:space:]]+).*/\2/p' "$script_path")

        sed -i -E '/^[[:space:]]*xdg-desktop-menu[[:space:]]+(install|uninstall)[[:space:]]/d' "$script_path"
    done
}

auramovies_linux_write_desktop_entry_file() {
    if [[ $# -ne 3 ]]; then
        return 2
    fi

    local desktop_file="$1"
    local exec_path="$2"
    local icon_path="$3"

    cat > "$desktop_file" <<'EOF'
[Desktop Entry]
Type=Application
Name=__AURAMOVIES_NAME__
Comment=__AURAMOVIES_COMMENT__
Exec=__AURAMOVIES_EXEC__
Icon=__AURAMOVIES_ICON__
Terminal=false
Categories=__AURAMOVIES_CATEGORIES__
StartupNotify=__AURAMOVIES_STARTUP_NOTIFY__
StartupWMClass=__AURAMOVIES_STARTUP_WM_CLASS__
MimeType=__AURAMOVIES_MIME_TYPES__
EOF

    sed -i \
        -e "s|__AURAMOVIES_NAME__|${AURAMOVIES_LINUX_SHORTCUT_NAME}|g" \
        -e "s|__AURAMOVIES_COMMENT__|${AURAMOVIES_LINUX_SHORTCUT_COMMENT}|g" \
        -e "s|__AURAMOVIES_EXEC__|${exec_path}|g" \
        -e "s|__AURAMOVIES_ICON__|${icon_path}|g" \
        -e "s|__AURAMOVIES_CATEGORIES__|${AURAMOVIES_LINUX_SHORTCUT_CATEGORIES}|g" \
        -e "s|__AURAMOVIES_STARTUP_NOTIFY__|${AURAMOVIES_LINUX_SHORTCUT_STARTUP_NOTIFY}|g" \
        -e "s|__AURAMOVIES_STARTUP_WM_CLASS__|${AURAMOVIES_LINUX_SHORTCUT_STARTUP_WM_CLASS}|g" \
        -e "s|__AURAMOVIES_MIME_TYPES__|${AURAMOVIES_LINUX_SHORTCUT_MIME_TYPES}|g" \
        "$desktop_file"
}

#!/usr/bin/env bash
# The Wikipedia of the monthly publication (decision 0022): the essential Wikipedia, generated with the
# official container of mwoffliner and checked with the reader of the app, and the last version, whose
# Wikipedia a month uses again when it cannot prepare its own.
# Sourced, not run: it only defines constants and functions. Each function checks the result of every
# step, because they run inside an if, where set -e stops nothing.

# mwoffliner 2.1.1, fixed by the digest of its image for every platform (investigation 15).
readonly MWOFFLINER_IMAGE="ghcr.io/openzim/mwoffliner@sha256:22a3de6ad5bf5bb8f5f806d469fce7d1f4f7d5f04d02fe350641438c4b3745bb"
# The contact Wikimedia asks of the tools that download from it, approved by the owner (decision 0022).
readonly WIKIPEDIA_CONTACT="kitapagon.app@gmail.com"
# An article as the main page: without one, mwoffliner makes a gallery that pulled a GIF of 19 MB.
readonly ESSENTIAL_MAIN_PAGE="Primeros auxilios"
readonly ESSENTIAL_TITLE="Wikipedia esencial"
readonly ESSENTIAL_DESCRIPTION="Artículos de la Wikipedia en español útiles en un apagón o una emergencia"
# The trial took 3.5 minutes. A generation that hangs must not use up the time the job has for the maps.
essential_time_limit_seconds="${ESSENTIAL_TIME_LIMIT_SECONDS:-1800}"

# Generates the essential Wikipedia of the day as <directory>/wikipedia-esencial-<data version>.zim and checks
# it with the reader of the app. Prints what the check prints, such as "articles: 199".
generate_essential_wikipedia() {
    local generator="$1"
    local list_file="$2"
    local data_version="$3"
    local directory="$4"
    local container="kit-apagon-esencial-${data_version}"
    local generated_files status=0
    command -v docker > /dev/null || { echo "docker is not installed." >&2; return 1; }
    mkdir -p "${directory}/mwoffliner" || return 1
    "$generator" essential-titles --list "$list_file" --output "${directory}/titulos.txt" >&2 || return 1
    # A container a stopped run left on the same computer would keep the name taken.
    docker rm --force "$container" > /dev/null 2>&1
    create_mwoffliner_container "$container" || return 1
    # Copied in and out instead of a shared folder, whose files the container would leave owned by root.
    # What docker prints goes to the log of the job: this function prints only the result of the check.
    docker cp "${directory}/titulos.txt" "${container}:/tmp/titulos.txt" >&2 \
        && run_with_time_limit "$container" "${directory}/mwoffliner.log" \
        && docker cp "${container}:/output/." "${directory}/mwoffliner" >&2 \
        || status=1
    docker rm --force "$container" > /dev/null 2>&1
    if [[ "$status" -ne 0 ]]; then
        echo "mwoffliner did not finish; the end of its log:" >&2
        tail -n 20 "${directory}/mwoffliner.log" >&2 2> /dev/null
        return 1
    fi
    generated_files="$(find "${directory}/mwoffliner" -name '*.zim')"
    [[ -n "$generated_files" && "$(wc -l <<< "$generated_files")" -eq 1 ]] \
        || { echo "mwoffliner did not write exactly one ZIM file." >&2; return 1; }
    mv "$generated_files" "${directory}/wikipedia-esencial-${data_version}.zim" || return 1
    "$generator" check-essential --zim "${directory}/wikipedia-esencial-${data_version}.zim" \
        --titles "${directory}/titulos.txt"
}

create_mwoffliner_container() {
    docker create --name "$1" "$MWOFFLINER_IMAGE" mwoffliner \
        --mwUrl=https://es.wikipedia.org --adminEmail="$WIKIPEDIA_CONTACT" \
        --pageList=/tmp/titulos.txt --format=nopic --withoutZimFullTextIndex --minifyHtml \
        --customMainPage="$ESSENTIAL_MAIN_PAGE" --customZimTitle="$ESSENTIAL_TITLE" \
        --customZimDescription="$ESSENTIAL_DESCRIPTION" --customZimLanguage=spa --publisher="Kit Apagón" \
        --outputDirectory=/output > /dev/null
}

# Runs the container and stops it when it takes longer than the limit. macOS has no timeout(1).
run_with_time_limit() {
    local container="$1"
    local log_file="$2"
    local watchdog status=0
    stop_container_after "$essential_time_limit_seconds" "$container" > /dev/null 2>&1 &
    watchdog=$!
    docker start --attach "$container" > "$log_file" 2>&1 || status=$?
    kill "$watchdog" 2> /dev/null || true
    wait "$watchdog" 2> /dev/null || true
    return "$status"
}

stop_container_after() {
    local seconds="$1"
    local container="$2"
    local timer=""
    # When the generation ends in time, the sleep ends with the watchdog instead of lingering.
    trap 'kill "$timer" 2> /dev/null; exit 0' TERM
    sleep "$seconds" &
    timer=$!
    wait "$timer"
    docker stop "$container"
}

# Downloads, into the directory, the signed list of the latest published version and its essential Wikipedia.
# Prints the tag of that version.
download_last_version() {
    local repository="$1"
    local directory="$2"
    local tag
    tag="$(gh release view --repo "$repository" --json tagName --jq .tagName)" || return 1
    mkdir -p "$directory" || return 1
    gh release download "$tag" --repo "$repository" --dir "$directory" \
        --pattern municipios.json.gz --pattern municipios.json.gz.sig || return 1
    # The versions before decision 0022 have none, and gh fails when no file matches.
    gh release download "$tag" --repo "$repository" --dir "$directory" --pattern 'wikipedia-esencial-*.zim' \
        > /dev/null 2>&1 || echo "Version ${tag} has no essential Wikipedia." >&2
    echo "$tag"
}

#!/usr/bin/env bash
# The monthly publication of the packages of all of Spain (decision 0014). It is run by the workflow
# of the data repository kit-apagon-datos on a GitHub runner, from a fixed commit of this repository.
#
#   1. Deletes what a failed run of the same day left, and stops if the day is already published.
#   2. Exports boundaries and places from the Geofabrik extracts of Spain and of the Canary Islands.
#   3. Asks Overpass for the few official municipalities whose boundary the extract could not give,
#      and compares the municipalities with the official list of the INE.
#   4. Province by province: cuts the map from the Protomaps build of the day, builds the tar and
#      publishes it as a prerelease, then deletes it from the disk.
#   5. Prepares the Wikipedia of the index (decision 0022): generates the essential Wikipedia with
#      mwoffliner and checks it with the reader of the app, and lists the optional packages of Kiwix.
#      What cannot be prepared is taken from the last published version.
#   6. Signs the index, checking it with the public key of the app.
#   7. Publishes the index: a commit in the data repository, a draft release with the signed list of
#      municipalities, its signature, the details of each province (decision 0017) and the essential
#      Wikipedia, and only at the end the switch that makes it the latest release. Then keeps a new
#      essential Wikipedia in a release of its own and deletes the releases older than the last two versions.
#
# A failure at any step but the Wikipedia ends the script before the index is published, so phones keep
# the version they had. With PUBLISH_INDEX=false the index stays in a draft release, which is how a trial
# run of a few provinces is checked without phones ever seeing it.
#
# Environment:
#   DATA_REPOSITORY                owner/name of the data repository, such as LifeOfAitor/kit-apagon-datos
#   PUBLISH_INDEX                  true to publish the index as the new version, false for a trial run
#   PROVINCES                      optional, such as 20 or 01,20,48; only allowed in trial runs
#   DATA_CHECKOUT                  working copy of the data repository, needed to publish the index
#   KIT_APAGON_INDEX_SIGNING_KEY   private key of the index, read by the generator
#   GH_TOKEN                       token gh uses; in the workflow, the automatic token of the run
#
# Requires: gh, osmium, pmtiles, curl, python3, git and the package generator built with
#   ./gradlew :tools:package-generator:installDist
# The essential Wikipedia also needs docker; without it, the month uses the last one again.

set -euo pipefail

readonly SPAIN_EXTRACT="europe/spain"
readonly CANARY_ISLANDS_EXTRACT="africa/canary-islands"
readonly KEPT_VERSIONS=2
readonly UPLOAD_ATTEMPTS=3
readonly COMMIT_AUTHOR_NAME="github-actions[bot]"
readonly COMMIT_AUTHOR_EMAIL="41898282+github-actions[bot]@users.noreply.github.com"
readonly DATA_ATTRIBUTION="Datos © OpenStreetMap (ODbL) y Protomaps."

repository_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# shellcheck source=lib/data-sources.sh
source "${repository_directory}/scripts/lib/data-sources.sh"
# shellcheck source=lib/wikipedia.sh
source "${repository_directory}/scripts/lib/wikipedia.sh"

# Overridable so that the tests can replace the generator and fix the date.
generator="${GENERATOR:-${repository_directory}/tools/package-generator/build/install/package-generator/bin/package-generator}"
public_key_file="${INDEX_PUBLIC_KEY_FILE:-${repository_directory}/tools/package-generator/data/clave-publica-del-indice.txt}"
official_municipalities="${repository_directory}/tools/package-generator/data/municipios-ine-2026.csv"
essential_list="${repository_directory}/docs/wikipedia-esencial.md"
data_version="${DATA_VERSION:-$(date -u +%Y-%m-%d)}"
retry_wait_seconds="${RETRY_WAIT_SECONDS:-30}"

step() {
    echo "[$(date -u +%H:%M:%S)] $*"
}

fail() {
    echo "$*" >&2
    exit 1
}

check_configuration() {
    [[ -n "${DATA_REPOSITORY:-}" ]] || fail "DATA_REPOSITORY must name the data repository."
    [[ "${PUBLISH_INDEX:-}" == "true" || "${PUBLISH_INDEX:-}" == "false" ]] || fail "PUBLISH_INDEX must be true or false."
    # An index with only some provinces would hide every other municipality from the app.
    if [[ "$PUBLISH_INDEX" == "true" && -n "${PROVINCES:-}" ]]; then
        fail "A run limited to some provinces is a trial: it cannot publish the index."
    fi
    if [[ -n "${PROVINCES:-}" && ! "$PROVINCES" =~ ^[0-9]{2}(,[0-9]{2})*$ ]]; then
        fail "PROVINCES must be two digit codes separated by commas, such as 01,20,48."
    fi
    if [[ "$PUBLISH_INDEX" == "true" && ! -d "${DATA_CHECKOUT:-}/.git" ]]; then
        fail "DATA_CHECKOUT must be a working copy of the data repository to publish the index."
    fi
    [[ -x "$generator" ]] || fail "The package generator is not built: ${generator}"
    [[ -f "$public_key_file" ]] || fail "The public key of the app is missing: ${public_key_file}"
    local tool
    for tool in gh osmium pmtiles curl python3 git; do
        command -v "$tool" > /dev/null || fail "${tool} is not installed."
    done
}

list_releases() {
    gh release list --repo "$DATA_REPOSITORY" --limit 1000 --json tagName,isDraft,isPrerelease > "$1"
}

# Reads one tag per line and deletes each release, and its tag when it has one: GitHub creates the tag
# of a draft only when it is published, and refuses to delete a tag that does not exist.
delete_releases() {
    local tag
    while IFS= read -r tag; do
        [[ -n "$tag" ]] || continue
        step "Deleting release ${tag}"
        gh release delete "$tag" --repo "$DATA_REPOSITORY" --yes
        if gh api "repos/${DATA_REPOSITORY}/git/ref/tags/${tag}" > /dev/null 2>&1; then
            gh api --method DELETE "repos/${DATA_REPOSITORY}/git/refs/tags/${tag}" > /dev/null
        fi
    done
}

clean_leftovers() {
    step "Looking for what a failed run of ${data_version} left"
    list_releases "${work_directory}/releases-before.json"
    "$generator" release-leftovers --releases "${work_directory}/releases-before.json" --data-version "$data_version" \
        > "${work_directory}/leftovers.txt"
    delete_releases < "${work_directory}/leftovers.txt"
}

prepare_inputs() {
    local region region_directory extract_file
    for region in "$SPAIN_EXTRACT" "$CANARY_ISLANDS_EXTRACT"; do
        region_directory="${work_directory}/$(basename "$region")"
        # Assigned on its own line so that a failed download stops the script here.
        extract_file="$(geofabrik_extract "$region")"
        step "Exporting boundaries and places of ${region}"
        export_generator_inputs "$extract_file" "$region_directory"
    done
    cat "${work_directory}/spain/boundaries.geojsonseq" "${work_directory}/canary-islands/boundaries.geojsonseq" \
        > "${work_directory}/boundaries.geojsonseq"
    cat "${work_directory}/spain/places.geojsonseq" "${work_directory}/canary-islands/places.geojsonseq" \
        > "${work_directory}/places.geojsonseq"
}

check_municipalities() {
    "$generator" check-municipalities \
        --boundaries "${work_directory}/boundaries.geojsonseq" \
        --official "$official_municipalities" \
        --report "${work_directory}/informe.txt" \
        ${PROVINCES:+--provinces "$PROVINCES"}
}

provinces_to_build() {
    if [[ -n "${PROVINCES:-}" ]]; then
        tr ',' '\n' <<< "$PROVINCES"
    else
        "$generator" provinces --boundaries "${work_directory}/boundaries.geojsonseq" --official "$official_municipalities"
    fi
}

# Repeats a command that can be repeated safely, waiting longer each time.
with_retries() {
    local attempt
    for ((attempt = 1; attempt <= UPLOAD_ATTEMPTS; attempt++)); do
        if "$@"; then
            return 0
        fi
        echo "Attempt ${attempt} of ${UPLOAD_ATTEMPTS} failed: $*" >&2
        [[ "$attempt" -lt "$UPLOAD_ATTEMPTS" ]] && sleep $((retry_wait_seconds * attempt))
    done
    return 1
}

# The map of a province reaches the margins of its border municipalities (investigation 09).
extract_province_map() {
    local build_url="$1"
    local province_area="$2"
    rm -f "${work_directory}/source.pmtiles"
    pmtiles extract "$build_url" "${work_directory}/source.pmtiles" --bbox="$province_area" --maxzoom="$MAXIMUM_ZOOM"
}

publish_province() {
    local province="$1"
    local build_url="$2"
    local tag="${data_version}-ES-${province}"
    local output_directory="${work_directory}/provinces/${province}"
    local province_area
    province_area="$("$generator" region-area --boundaries "${work_directory}/boundaries.geojsonseq" \
        --official "$official_municipalities" --provinces "$province")"
    step "Province ${province}: map of ${province_area}"
    with_retries extract_province_map "$build_url" "$province_area"
    step "Province ${province}: packages"
    "$generator" build-packages \
        --boundaries "${work_directory}/boundaries.geojsonseq" \
        --official "$official_municipalities" \
        --places "${work_directory}/places.geojsonseq" \
        --map "${work_directory}/source.pmtiles" \
        --provinces "$province" \
        --data-version "$data_version" \
        --output "$output_directory"
    step "Province ${province}: publishing ${tag}"
    gh release create "$tag" --repo "$DATA_REPOSITORY" --prerelease --title "Provincia ${province}, ${data_version}" \
        --notes "Paquetes de la provincia ${province}, versión ${data_version}. Se marca como preliminar a propósito: la versión vigente es la publicación que contiene municipios.json.gz. ${DATA_ATTRIBUTION}"
    with_retries gh release upload "$tag" "$output_directory"/*.tar --repo "$DATA_REPOSITORY" --clobber
    mv "${output_directory}/provincia-ES-${province}.json" "${work_directory}/parts/"
    rm -rf "$output_directory" "${work_directory}/source.pmtiles"
}

# The Wikipedia of the index never stops the maps (decision 0022). Sets essential_file, essential_date,
# essential_articles and collections_file, empty for what there is none of, and writes the lines of the
# notes to wikipedia.md.
prepare_wikipedia() {
    local directory="${work_directory}/wikipedia"
    local check_output kiwix_output
    mkdir -p "$directory"
    if check_output="$(generate_essential_wikipedia "$generator" "$essential_list" "$data_version" "$directory")"; then
        essential_file="${directory}/wikipedia-esencial-${data_version}.zim"
        essential_date="$data_version"
        essential_articles="$(value_of articles "$check_output")"
        note "- Wikipedia esencial: generada el ${essential_date}, con ${essential_articles} artículos."
    else
        echo "The essential Wikipedia could not be generated: using the one of the last version." >&2
        use_last_essential
    fi
    if kiwix_output="$("$generator" kiwix-collections --output "${directory}/colecciones.json")"; then
        echo "$kiwix_output"
        collections_file="${directory}/colecciones.json"
        note "- Paquetes de Kiwix: $(value_of collections "$kiwix_output") colecciones, revisadas el ${data_version}."
    else
        echo "The catalogue of Kiwix could not be read: using the packages of the last version." >&2
        use_last_collections
    fi
    [[ -z "$essential_file" ]] \
        || note "- Los artículos son de la Wikipedia en español y de sus autores, con licencia CC BY-SA 4.0."
}

note() {
    echo "$1" >> "${work_directory}/wikipedia.md"
}

# What the last published version had, downloaded once and only when needed.
last_wikipedia() {
    local directory="${work_directory}/wikipedia/anterior"
    if [[ ! -f "${directory}.txt" ]]; then
        download_last_version "$DATA_REPOSITORY" "$directory" > /dev/null \
            && "$generator" previous-wikipedia --release "$directory" --public-key "$public_key_file" \
                --collections "${directory}-colecciones.json" > "${directory}.txt" \
            || { rm -f "${directory}.txt"; return 1; }
    fi
    cat "${directory}.txt"
}

use_last_essential() {
    local last
    if last="$(last_wikipedia)" && [[ "$(value_of essential "$last")" != "none" ]]; then
        essential_file="$(value_of essential "$last")"
        essential_date="$(value_of "essential date" "$last")"
        essential_articles="$(value_of "essential articles" "$last")"
        note "- Wikipedia esencial: este mes no se pudo generar; se mantiene la del ${essential_date}."
    else
        note "- Wikipedia esencial: no se pudo generar ni recuperar la anterior; la app usa la que trae dentro."
    fi
}

use_last_collections() {
    if last_wikipedia > /dev/null; then
        collections_file="${work_directory}/wikipedia/anterior-colecciones.json"
        note "- Paquetes de Kiwix: no se pudo leer su catálogo; se mantienen los de la versión anterior."
    else
        note "- Paquetes de Kiwix: no se pudo leer su catálogo ni recuperar los anteriores; este mes no hay."
    fi
}

sign_index() {
    "$generator" sign-index --parts "${work_directory}/parts" --public-key "$public_key_file" \
        --output "${work_directory}/published" \
        --details-address "https://github.com/${DATA_REPOSITORY}/releases/download/{data_version}/{file}" \
        --bundle-address "https://github.com/${DATA_REPOSITORY}/releases/download/{data_version}-ES-{province}/{file}" \
        ${essential_file:+--essential "$essential_file"} \
        ${essential_file:+--essential-date "$essential_date"} \
        ${essential_file:+--essential-articles "$essential_articles"} \
        ${collections_file:+--collections "$collections_file"}
}

# The commit gives the release its own date, so that GitHub orders the versions, and keeps the
# repository active so that GitHub does not disable the scheduled workflow (investigation 10).
record_version() {
    local package_count="$1"
    local missing_count="$2"
    local versions_file="${DATA_CHECKOUT}/VERSIONES.md"
    [[ -f "$versions_file" ]] || printf '# Versiones publicadas\n\n' > "$versions_file"
    echo "- ${data_version}: ${package_count} paquetes; ${missing_count} municipios sin límite en OpenStreetMap." >> "$versions_file"
    git -C "$DATA_CHECKOUT" add VERSIONES.md
    git -C "$DATA_CHECKOUT" -c user.name="$COMMIT_AUTHOR_NAME" -c user.email="$COMMIT_AUTHOR_EMAIL" \
        commit --quiet -m "datos: publicar la versión ${data_version}"
    git -C "$DATA_CHECKOUT" push --quiet origin HEAD
}

write_index_notes() {
    local package_count="$1"
    {
        echo "Índice de los paquetes municipales de Kit Apagón del ${data_version}."
        echo
        echo "- Paquetes: ${package_count}. Los de cada provincia están en la publicación ${data_version}-ES-NN."
        echo "- municipios.json.gz está firmado con la clave del proyecto (municipios.json.gz.sig), y lleva la huella de cada provincia-ES-NN.json.gz."
        echo "- ${DATA_ATTRIBUTION}"
        cat "${work_directory}/wikipedia.md"
        echo
        cat "${work_directory}/informe.txt"
    } > "${work_directory}/notas.md"
}

create_index_draft() {
    local title="$1"
    shift
    gh release create "$data_version" --repo "$DATA_REPOSITORY" --draft --title "$title" \
        --notes-file "${work_directory}/notas.md" "$@" \
        "${work_directory}/published/"*.gz "${work_directory}/published/municipios.json.gz.sig" "${work_directory}/informe.txt" \
        ${essential_file:+"$essential_file"}
}

publish_index() {
    local package_count="$1"
    local missing_count="$2"
    write_index_notes "$package_count"
    if [[ "$PUBLISH_INDEX" == "false" ]]; then
        step "Trial run: the index stays in a draft release that phones never see"
        create_index_draft "Prueba del ${data_version}, sin publicar"
        return
    fi
    step "Recording version ${data_version} in the data repository"
    record_version "$package_count" "$missing_count"
    local version_commit
    version_commit="$(git -C "$DATA_CHECKOUT" rev-parse HEAD)"
    create_index_draft "Datos del ${data_version}" --target "$version_commit"
    step "Publishing ${data_version} as the latest version"
    gh release edit "$data_version" --repo "$DATA_REPOSITORY" --draft=false --latest
    keep_essential_wikipedia
    list_releases "${work_directory}/releases-after.json"
    "$generator" obsolete-releases --releases "${work_directory}/releases-after.json" --keep "$KEPT_VERSIONS" \
        > "${work_directory}/obsolete.txt"
    delete_releases < "${work_directory}/obsolete.txt"
}

# The app carries an essential Wikipedia whose address is fixed in its repository, and the monthly releases are
# deleted after two versions, so each new one is also kept in a release that is never deleted (decision 0022).
# It is a prerelease, so that the app never takes it for the latest version. A failure is only reported: the
# version is already published, and its release holds the essential for two months.
keep_essential_wikipedia() {
    [[ -n "$essential_file" && "$essential_date" == "$data_version" ]] || return 0
    local tag="wikipedia-esencial-${data_version}"
    step "Keeping the essential Wikipedia in ${tag}"
    if gh release create "$tag" --repo "$DATA_REPOSITORY" --prerelease --title "Wikipedia esencial del ${data_version}" \
        --notes "${essential_articles} artículos de la Wikipedia en español para una emergencia, sin imágenes, de sus autores y con licencia CC BY-SA 4.0. Es la copia que puede llevar dentro la app y se conserva siempre. Se marca como preliminar a propósito: la versión vigente de los datos es la publicación que contiene municipios.json.gz." \
        && with_retries gh release upload "$tag" "$essential_file" --repo "$DATA_REPOSITORY" --clobber; then
        note "- La Wikipedia esencial queda guardada para siempre en la publicación ${tag}."
    else
        echo "The essential Wikipedia could not be kept in ${tag}." >&2
        note "- No se pudo guardar la Wikipedia esencial en ${tag}: hay que guardarla a mano antes de dos meses."
    fi
}

value_of() {
    sed -n "s/^$1: //p" <<< "$2"
}

write_job_summary() {
    [[ -n "${GITHUB_STEP_SUMMARY:-}" ]] || return 0
    {
        echo "## Versión ${data_version}"
        echo
        cat "${work_directory}/wikipedia.md"
        echo
        cat "${work_directory}/informe.txt"
    } >> "$GITHUB_STEP_SUMMARY"
}

main() {
    check_configuration
    # Global on purpose: the EXIT trap runs after main returns, when local variables no longer exist.
    work_directory="$(mktemp -d)"
    trap 'rm -rf "$work_directory"' EXIT
    essential_file=""
    essential_date=""
    essential_articles=""
    collections_file=""
    mkdir -p "${work_directory}/parts" "${work_directory}/published"
    step "Version ${data_version} of ${DATA_REPOSITORY}"
    clean_leftovers
    prepare_inputs
    step "Completing from Overpass the boundaries the extract could not give"
    complete_missing_boundaries "$generator" "${work_directory}/boundaries.geojsonseq" "$official_municipalities" \
        "${work_directory}/overpass" "${PROVINCES:-}"
    step "Comparing the municipalities with the official list of the INE"
    local check_output build_url provinces province sign_output
    check_output="$(check_municipalities)"
    echo "$check_output"
    build_url="$(latest_protomaps_build_url)"
    provinces="$(provinces_to_build)"
    step "Map from ${build_url}"
    for province in $provinces; do
        publish_province "$province" "$build_url"
    done
    step "Preparing the Wikipedia of the index"
    prepare_wikipedia
    cat "${work_directory}/wikipedia.md"
    step "Signing the index"
    sign_output="$(sign_index)"
    echo "$sign_output"
    publish_index "$(value_of packages "$sign_output")" "$(value_of missing "$check_output")"
    write_job_summary
    step "Done"
}

main

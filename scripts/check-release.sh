#!/usr/bin/env bash
# Checks that a tag can become a version of the app, before anything is compiled or signed (decision 0028):
#   - it is written as vX.Y.Z, the versionName of the app, and is on main;
#   - the number of the release (versionCode) is higher than in every earlier tag, or phones would not update;
#   - the version has its notes in docs/versiones/X.Y.Z.md;
#   - the owner must approve the use of the signing key. GitHub creates an environment that does not exist
#     without any protection, so nobody would be asked.
#
# Usage, from the root of a clone with all its tags and origin/main:
#   GITHUB_REPOSITORY=owner/name scripts/check-release.sh vX.Y.Z
# Requires: git and gh.

set -euo pipefail

readonly BUILD_FILE="app/build.gradle.kts"
readonly SIGNING_ENVIRONMENT="publicacion"

refuse() {
    echo "$*" >&2
    exit 1
}

version_name_in() {
    git show "$1:${BUILD_FILE}" | sed -nE 's/^ *versionName = "([^"]+)"$/\1/p'
}

release_number_in() {
    git show "$1:${BUILD_FILE}" | sed -nE 's/^ *versionCode = ([0-9]+)$/\1/p'
}

check_version_name() {
    local version_name
    [[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]] || refuse "The tag must be written as vX.Y.Z: ${tag}"
    version_name="$(version_name_in "$tag")"
    [[ "$tag" == "v${version_name}" ]] || refuse "The tag is ${tag}, but the versionName is ${version_name}."
}

check_is_on_main() {
    git merge-base --is-ancestor "${tag}^{commit}" origin/main || refuse "${tag} is not on main."
}

check_release_number() {
    local release_number earlier_tag earlier_number
    release_number="$(release_number_in "$tag")"
    [[ -n "$release_number" ]] || refuse "There is no versionCode in ${BUILD_FILE}."
    while read -r earlier_tag; do
        [[ -n "$earlier_tag" && "$earlier_tag" != "$tag" ]] || continue
        earlier_number="$(release_number_in "$earlier_tag")"
        [[ "$release_number" -gt "$earlier_number" ]] \
            || refuse "The versionCode must be higher than the ${earlier_number} of ${earlier_tag}: ${release_number}"
    done <<< "$(git tag --list 'v*')"
}

check_notes() {
    local notes="docs/versiones/${tag#v}.md"
    git cat-file -e "${tag}:${notes}" 2> /dev/null || refuse "The notes of the version are missing: ${notes}"
}

check_owner_approval() {
    local reviewers
    reviewers="$(gh api "repos/${GITHUB_REPOSITORY}/environments/${SIGNING_ENVIRONMENT}" \
        --jq '[.protection_rules[] | select(.type == "required_reviewers") | .reviewers[]] | length')" \
        || refuse "The environment ${SIGNING_ENVIRONMENT} cannot be read; without it nobody approves the signature."
    [[ "$reviewers" -gt 0 ]] || refuse "The environment ${SIGNING_ENVIRONMENT} does not ask anybody for approval."
}

tag="${1:-}"
[[ -n "${GITHUB_REPOSITORY:-}" ]] || refuse "GITHUB_REPOSITORY must name the repository."
check_version_name
check_is_on_main
check_release_number
check_notes
check_owner_approval
echo "${tag} can become a version."

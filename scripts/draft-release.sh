#!/usr/bin/env bash
# Signs the APKs of a version and leaves them in a draft of a GitHub release, which the owner reviews and publishes
# by hand (decision 0028). It refuses to go on if the certificate is not the one in app/certificado-de-firma.sha256:
# phones reject an update signed with another key.
#
# Usage, from the root of the repository:
#   scripts/draft-release.sh vX.Y.Z DIRECTORY_OF_THE_UNSIGNED_APKS
# Environment:
#   RELEASE_KEYSTORE_BASE64     the PKCS12 file with the signing key, in base64
#   RELEASE_KEYSTORE_PASSWORD   its password
#   GITHUB_REPOSITORY, GH_TOKEN and ANDROID_HOME
# Requires: gh, java, shasum and the build tools of Android named below.

set -euo pipefail

# F-Droid cannot check what newer versions of apksigner sign:
# https://f-droid.org/en/docs/Reproducible_Builds/
readonly BUILD_TOOLS_VERSION="34.0.0"
# The APK of x86_64 is only for the emulator (decision 0010).
readonly PUBLISHED_ARCHITECTURES=(arm64-v8a armeabi-v7a)
readonly FINGERPRINT_FILE="app/certificado-de-firma.sha256"

refuse() {
    echo "$*" >&2
    exit 1
}

require_signing_key() {
    [[ -n "${RELEASE_KEYSTORE_BASE64:-}" && -n "${RELEASE_KEYSTORE_PASSWORD:-}" ]] \
        || refuse "The signing key is missing: RELEASE_KEYSTORE_BASE64 and RELEASE_KEYSTORE_PASSWORD."
    [[ -f "$FINGERPRINT_FILE" ]] || refuse "The fingerprint of the certificate is missing: ${FINGERPRINT_FILE}"
    [[ -x "$apksigner" ]] || refuse "The build tools ${BUILD_TOOLS_VERSION} are not installed: ${apksigner}"
}

require_new_release() {
    local tags
    tags="$(gh release list --repo "$GITHUB_REPOSITORY" --limit 1000 --json tagName --jq '.[].tagName')"
    ! grep -Fxq "$tag" <<< "$tags" || refuse "There is already a release or a draft of ${tag}: delete it first."
}

sign() {
    local unsigned="$1"
    local signed="$2"
    [[ -f "$unsigned" ]] || refuse "The APK to sign is missing: ${unsigned}"
    # Android 8 does not need the v1 scheme, and v4 is only for installing from a computer.
    "$apksigner" sign \
        --ks "$keystore" --ks-type PKCS12 --ks-pass env:RELEASE_KEYSTORE_PASSWORD \
        --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false \
        --out "$signed" "$unsigned"
}

check_certificate() {
    local signed="$1"
    local actual
    actual="$("$apksigner" verify --print-certs "$signed" \
        | sed -nE 's/^Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-f]{64})$/\1/p')"
    [[ -n "$actual" && "$actual" == "$(cat "$FINGERPRINT_FILE")" ]] \
        || refuse "$(basename "$signed") is signed with another certificate: ${actual:-none}"
}

tag="${1:-}"
unsigned_directory="${2:-}"
[[ -n "$tag" && -d "$unsigned_directory" ]] || refuse "Usage: scripts/draft-release.sh vX.Y.Z DIRECTORY"
version="${tag#v}"
apksigner="${ANDROID_HOME:-}/build-tools/${BUILD_TOOLS_VERSION}/apksigner"
require_signing_key
require_new_release

# The key is only readable by this user and disappears with the directory, also when something fails.
umask 077
working_directory="$(mktemp -d)"
trap 'rm -rf "$working_directory"' EXIT
keystore="${working_directory}/key.p12"
base64 --decode <<< "$RELEASE_KEYSTORE_BASE64" > "$keystore"

mkdir "${working_directory}/files"
for architecture in "${PUBLISHED_ARCHITECTURES[@]}"; do
    signed="${working_directory}/files/kit-apagon-${version}-${architecture}.apk"
    sign "${unsigned_directory}/app-${architecture}-release-unsigned.apk" "$signed"
    check_certificate "$signed"
done
(cd "${working_directory}/files" && shasum -a 256 ./*.apk | sed 's|\./||' > SHA256SUMS)

gh release create "$tag" --repo "$GITHUB_REPOSITORY" --draft --verify-tag \
    --title "Kit Apagón ${version}" --notes-file "docs/versiones/${version}.md" \
    "${working_directory}/files/"*

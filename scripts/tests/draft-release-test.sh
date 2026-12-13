#!/usr/bin/env bash
# Tests for scripts/draft-release.sh with a fake gh and a fake apksigner that records how it is called. No real key is
# used. Run by ./gradlew verifyAll.

set -uo pipefail

script_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly SCRIPT_UNDER_TEST="${script_directory}/../draft-release.sh"
readonly CERTIFICATE="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
readonly OTHER_CERTIFICATE="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"

failures=0
working_directory="$(mktemp -d)"
trap 'rm -rf "$working_directory"' EXIT

write_fakes() {
    local android_home="$1"
    mkdir -p "${android_home}/build-tools/34.0.0" "${working_directory}/fakes"

    # apksigner: signing copies the APK and keeps a note of the key file; verifying prints FAKE_CERTIFICATE.
    cat > "${android_home}/build-tools/34.0.0/apksigner" <<'FAKE'
#!/usr/bin/env bash
echo "apksigner $*" >> "$FAKE_LOG"
if [[ "$1" == "verify" ]]; then
    echo "Signer #1 certificate DN: CN=Kit Apagon"
    [[ "$FAKE_CERTIFICATE" == "none" ]] || echo "Signer #1 certificate SHA-256 digest: ${FAKE_CERTIFICATE}"
    exit 0
fi
while [[ $# -gt 1 ]]; do
    [[ "$1" == "--ks" ]] && { echo "key $2 contains $(cat "$2")" >> "$FAKE_LOG"; }
    [[ "$1" == "--out" ]] && signed="$2"
    shift
done
echo "signed $(cat "$1")" > "$signed"
FAKE
    # gh: lists the tags in FAKE_RELEASES and records what would be uploaded.
    cat > "${working_directory}/fakes/gh" <<'FAKE'
#!/usr/bin/env bash
echo "gh $*" >> "$FAKE_LOG"
if [[ "$1 $2" == "release list" ]]; then
    [[ "${FAKE_RELEASES:-}" != "fails" ]] || { echo "HTTP 502" >&2; exit 1; }
    echo "${FAKE_RELEASES:-}"
else
    for argument in "$@"; do
        [[ "$argument" != */SHA256SUMS ]] || cp "$argument" "$FAKE_CHECKSUMS"
    done
fi
FAKE
    chmod +x "${android_home}/build-tools/34.0.0/apksigner" "${working_directory}/fakes/gh"
}

# The folder of the repository, with the fingerprint of the certificate and the unsigned APKs.
new_project() {
    project="$(mktemp -d "${working_directory}/project.XXXXXX")"
    mkdir -p "${project}/app" "${project}/unsigned"
    echo "$CERTIFICATE" > "${project}/app/certificado-de-firma.sha256"
    for architecture in arm64-v8a armeabi-v7a x86_64; do
        echo "$architecture" > "${project}/unsigned/app-${architecture}-release-unsigned.apk"
    done
    log="${project}/calls.log"
    checksums="${project}/checksums"
    touch "$log"
}

run_script() {
    output="$(cd "$project" && PATH="${working_directory}/fakes:${PATH}" ANDROID_HOME="${working_directory}/android" \
        FAKE_LOG="$log" FAKE_CHECKSUMS="$checksums" FAKE_CERTIFICATE="${certificate:-$CERTIFICATE}" \
        FAKE_RELEASES="${releases:-}" RELEASE_KEYSTORE_BASE64="${key-$(base64 <<< "the key")}" \
        RELEASE_KEYSTORE_PASSWORD="${password-secret}" GITHUB_REPOSITORY="LifeOfAitor/kit-apagon" \
        "$SCRIPT_UNDER_TEST" v0.2.0 unsigned 2>&1)"
    exit_code=$?
}

report() {
    local description="$1"
    local passed="$2"
    if [[ "$passed" == "true" ]]; then
        echo "ok: ${description}"
    else
        echo "FAILED: ${description} (exit ${exit_code}; got: ${output//$'\n'/ | }; calls: $(tr '\n' '|' < "$log"))"
        failures=$((failures + 1))
    fi
}

expect_call() {
    report "$1" "$(grep -Eq -- "$2" "$log" && echo true)"
}

expect_no_draft() {
    local description="$1"
    local message="$2"
    run_script
    report "$description" \
        "$([[ "$exit_code" -ne 0 && "$output" == *"$message"* ]] && ! grep -q "release create" "$log" && echo true)"
}

write_fakes "${working_directory}/android"

new_project
run_script
report "a version ends well" "$([[ "$exit_code" -eq 0 ]] && echo true)"
expect_call "it is left as a draft of an existing tag" "^gh release create v0\.2\.0 .*--draft --verify-tag"
expect_call "it carries the notes of the version" "--notes-file docs/versiones/0\.2\.0\.md"
expect_call "it carries the APK of both architectures" \
    "kit-apagon-0\.2\.0-arm64-v8a\.apk .*kit-apagon-0\.2\.0-armeabi-v7a\.apk"
report "the APK of the emulator is not published" "$(! grep -q "x86_64" "$log" && echo true)"
expect_call "the key is the one of the secret" "^key .* contains the key$"
expect_call "the schemes are v2 and v3" "--v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true"
report "the password is never in the arguments" "$(! grep -q "secret" "$log" && echo true)"
signed_checksum="$(shasum -a 256 <<< "signed arm64-v8a" | cut -d' ' -f1)"
report "the checksums are those of the signed files" \
    "$(grep -Fxq "${signed_checksum}  kit-apagon-0.2.0-arm64-v8a.apk" "$checksums" && echo true)"
key_file="$(sed -nE 's/^key (.*) contains the key$/\1/p' "$log" | head -1)"
report "the key does not stay on the disk" "$([[ -n "$key_file" && ! -e "$key_file" ]] && echo true)"

new_project
certificate="$OTHER_CERTIFICATE" expect_no_draft "another certificate is refused" "signed with another certificate"
key_file="$(sed -nE 's/^key (.*) contains the key$/\1/p' "$log" | head -1)"
report "the key does not stay on the disk after a failure" "$([[ -n "$key_file" && ! -e "$key_file" ]] && echo true)"

new_project
certificate="none" expect_no_draft "an APK without a certificate is refused" "another certificate: none"

new_project
key="" expect_no_draft "without the key nothing is signed" "The signing key is missing"
password="" expect_no_draft "without the password nothing is signed" "The signing key is missing"

new_project
rm "${project}/app/certificado-de-firma.sha256"
expect_no_draft "without the fingerprint nothing is signed" "The fingerprint of the certificate is missing"

new_project
rm "${project}/unsigned/app-armeabi-v7a-release-unsigned.apk"
expect_no_draft "without one of the APKs there is no draft" "The APK to sign is missing"

new_project
releases=$'v0.1.0\nv0.2.0' expect_no_draft "a version that already exists is not repeated" "There is already a release"

new_project
releases="fails" expect_no_draft "a failure of gh is not taken for a new version" "HTTP 502"

if [[ "$failures" -gt 0 ]]; then
    echo "${failures} test(s) failed"
    exit 1
fi
echo "All tests passed"

#!/usr/bin/env bash
# Tests for scripts/check-release.sh, with a real git repository made for each case and a fake gh that tells how
# many people must approve the signature. Run by ./gradlew verifyAll.

set -uo pipefail

script_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly SCRIPT_UNDER_TEST="${script_directory}/../check-release.sh"

failures=0
working_directory="$(mktemp -d)"
trap 'rm -rf "$working_directory"' EXIT

mkdir "${working_directory}/fakes"
cat > "${working_directory}/fakes/gh" <<'FAKE'
#!/usr/bin/env bash
[[ "${FAKE_REVIEWERS}" != "no environment" ]] || { echo "HTTP 404: Not Found" >&2; exit 1; }
echo "${FAKE_REVIEWERS}"
FAKE
chmod +x "${working_directory}/fakes/gh"

git_in() {
    git -C "$repository" -c user.name=Test -c user.email=test@example.com -c commit.gpgsign=false \
        -c tag.gpgsign=false "$@"
}

# Commits the app with a versionName and a versionCode, and the notes of that version.
commit_version() {
    local version_name="$1"
    local release_number="$2"
    mkdir -p "${repository}/app" "${repository}/docs/versiones"
    printf '    defaultConfig {\n        versionCode = %s\n        versionName = "%s"\n    }\n' \
        "$release_number" "$version_name" > "${repository}/app/build.gradle.kts"
    echo "Notas" > "${repository}/docs/versiones/${version_name}.md"
    git_in add .
    git_in commit --quiet --message "version ${version_name}"
}

mark_main() {
    git_in update-ref refs/remotes/origin/main HEAD
}

# A repository with the version 0.1.0 published and the 0.2.0 ready on main, with its tag.
new_repository() {
    repository="$(mktemp -d "${working_directory}/repository.XXXXXX")"
    git_in init --quiet
    commit_version 0.1.0 1
    git_in tag v0.1.0
    commit_version 0.2.0 2
    git_in tag v0.2.0
    mark_main
}

expect() {
    local description="$1"
    local expected_output="$2"
    local tag="$3"
    local reviewers="${4:-1}"
    local output
    output="$(cd "$repository" && PATH="${working_directory}/fakes:${PATH}" FAKE_REVIEWERS="$reviewers" \
        GITHUB_REPOSITORY="LifeOfAitor/kit-apagon" "$SCRIPT_UNDER_TEST" "$tag" 2>&1)"
    local exit_code=$?
    local expected_code=1
    [[ "$expected_output" != *"can become a version"* ]] || expected_code=0
    if [[ "$output" == *"$expected_output"* && "$exit_code" -eq "$expected_code" ]]; then
        echo "ok: ${description}"
    else
        echo "FAILED: ${description} (exit ${exit_code}; got: ${output//$'\n'/ | })"
        failures=$((failures + 1))
    fi
}

new_repository
expect "a version ready on main is accepted" "v0.2.0 can become a version" v0.2.0
expect "a tag without the v is refused" "written as vX.Y.Z" 0.2.0
expect "a tag with something else after the version is refused" "written as vX.Y.Z" "v0.2.0-beta"
expect "no tag is refused" "written as vX.Y.Z" ""
expect "a signature that nobody approves is refused" "does not ask anybody" v0.2.0 0
expect "a missing environment is refused" "cannot be read" v0.2.0 "no environment"

new_repository
git_in tag v0.3.0
expect "a tag that is not the versionName is refused" "the versionName is 0.2.0" v0.3.0

new_repository
commit_version 0.3.0 3
git_in tag v0.3.0
expect "a tag outside main is refused" "is not on main" v0.3.0

new_repository
commit_version 0.3.0 2
git_in tag v0.3.0
mark_main
expect "a versionCode already used is refused" "higher than the 2 of v0.2.0" v0.3.0

new_repository
commit_version 0.3.0 3
git_in rm --quiet docs/versiones/0.3.0.md
git_in commit --quiet --message "without notes"
git_in tag v0.3.0
mark_main
expect "a version without notes is refused" "docs/versiones/0.3.0.md" v0.3.0

if [[ "$failures" -gt 0 ]]; then
    echo "${failures} test(s) failed"
    exit 1
fi
echo "All tests passed"

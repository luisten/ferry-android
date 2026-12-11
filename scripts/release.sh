#!/bin/sh
# Makes the release vX.Y from MacBot, the Mac mini (A91, the iOS repo's D25): run once the user has merged rc (or a
# hotfix/… branch) into main on GitHub. It builds and signs the APK with the release key (A55), checks it, signs and
# pushes the tag with MacBot's own key, and publishes the GitHub release with `ferry-messenger-X.Y.apk` (A83: the
# in-app update downloads that name from that tag).
#   scripts/release.sh [--dry-run]
# --dry-run: every check and the signed build, and a signature on a scratch file, but no tag and no release.
#
# It refuses unless main is checked out, clean and at origin/main; its newest commit is a merged pull request from rc
# or hotfix/…; versionName is above the last release with no tag yet; CHANGELOG.md has its "## [X.Y] - YYYY-MM-DD"
# section; and the APK has one signer, the certificate docs/INSTALL.md gives. The tag key is MacBot's own
# (~/.ssh/ferry_release_macbot, as in the iOS repo); its passphrase is the login Keychain's "ferry-release-signing"
# item, and the key is in the SSH agent only while this runs. A tag already pushed for this commit without its release
# (a failed publish) is reused.
set -eu
cd "$(dirname "$0")/.."

dry=0
case "${1-}" in
  --dry-run) dry=1 ;;
  '') ;;
  *) echo "usage: scripts/release.sh [--dry-run]" >&2; exit 2 ;;
esac
key=$HOME/.ssh/ferry_release_macbot
item=ferry-release-signing
fail() { echo "release: $*" >&2; exit 1; }

# The toolchain (JDK, SDK, Go): the gitignored env of CLAUDE.md's Commands.
# shellcheck disable=SC1091
[ -f docs/local/env.sh ] && . docs/local/env.sh
[ -n "${ANDROID_HOME-}" ] || fail "ANDROID_HOME isn't set (docs/local/env.sh)"
tools=$ANDROID_HOME/build-tools/36.0.0
[ -f "$key" ] && [ -f "$key.pub" ] || fail "no tag signing key at $key"
/usr/bin/security find-generic-password -s "$item" >/dev/null 2>&1 || fail "no '$item' item in the login Keychain (the key's passphrase)"
grep -q '^FERRY_RELEASE_STORE_FILE=' "$HOME/.gradle/gradle.properties" 2>/dev/null ||
  fail "no release key in ~/.gradle/gradle.properties (A55): the APK would be unsigned"

git fetch -q origin main --tags
[ "$(git rev-parse --abbrev-ref HEAD)" = main ] || fail "check out main first: git switch main && git pull --ff-only"
[ -z "$(git status --porcelain --untracked-files=no)" ] || fail "the checkout has changes"
[ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || fail "main isn't at origin/main: git pull --ff-only"

# The release is the user's merge on GitHub: never anything else.
[ "$(git rev-list --parents -n1 HEAD | wc -w)" -eq 3 ] || fail "main's newest commit isn't a merge"
subject=$(git log -1 --format=%s)
printf '%s\n' "$subject" | grep -qE '^Merge pull request #[0-9]+ from [^ /]+/(rc|hotfix/[^ ]+)$' ||
  fail "main's newest commit isn't a merged pull request from rc or hotfix/…: $subject"

version=$(sed -n 's/^[[:space:]]*versionName = "\([0-9.]*\)".*/\1/p' app/build.gradle.kts)
[ -n "$version" ] && [ "$(printf '%s\n' "$version" | wc -l)" -eq 1 ] || fail "versionName isn't one value: $version"
tag=v$version
retag=0
if git rev-parse -q --verify "refs/tags/$tag" >/dev/null; then
  [ "$(git rev-parse "$tag^{commit}")" = "$(git rev-parse HEAD)" ] || fail "$tag exists already, on another commit"
  gh release view "$tag" >/dev/null 2>&1 && fail "$tag is released already"
  retag=1 # pushed last time, its release not published
fi
last=$(git tag -l 'v*' | grep -v -- - | grep -vx "$tag" | sed 's/^v//' | sort -V | tail -1)
[ "$(printf '%s\n%s\n' "$last" "$version" | sort -V | tail -1)" = "$version" ] && [ "$version" != "$last" ] ||
  fail "$version isn't above the last release, $last"
grep -qE "^## \[$version\] - [0-9]{4}-[0-9]{2}-[0-9]{2}$" CHANGELOG.md || fail "CHANGELOG.md has no '## [$version] - YYYY-MM-DD'"
cert=$(grep -oE '`([0-9A-F]{2}:){31}[0-9A-F]{2}`' docs/INSTALL.md | tr -d '`' | tr -d : | tr 'A-F' 'a-f')
[ "$(printf '%s\n' "$cert" | wc -l)" -eq 1 ] && [ -n "$cert" ] || fail "docs/INSTALL.md doesn't give one certificate fingerprint"

scratch=$(mktemp -d "${TMPDIR:-/tmp}/release.XXXXXX")
trap 'rm -rf "$scratch"; ssh-add -d "$key.pub" >/dev/null 2>&1 || true' EXIT

# The APK, from a clean build of this commit, signed with the release key (Gradle reads it, A55).
./gradlew -q --no-daemon clean assembleRelease
built=app/build/outputs/apk/release/app-release.apk
"$tools/apksigner" verify --print-certs "$built" >"$scratch/certs" || fail "the APK doesn't verify"
signers=$(grep -c 'certificate SHA-256 digest' "$scratch/certs")
signer=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$scratch/certs")
[ "$signers" -eq 1 ] && [ "$signer" = "$cert" ] || fail "the APK isn't signed by the release key alone (docs/INSTALL.md's certificate)"
"$tools/zipalign" -c -P 16 4 "$built" >/dev/null || fail "the APK isn't 16 KB-aligned"
badging=$("$tools/aapt2" dump badging "$built")
printf '%s\n' "$badging" | grep -q "versionName='$version'" || fail "the APK's versionName isn't $version"
printf '%s\n' "$badging" | grep -q 'application-debuggable' && fail "the APK is debuggable"

ask=$scratch/askpass
apk=$scratch/ferry-messenger-$version.apk
cp "$built" "$apk"
(cd "$scratch" && shasum -a 256 "ferry-messenger-$version.apk" >"ferry-messenger-$version.apk.sha256")

# The tag key, from the Keychain's passphrase, for as long as this runs.
printf '#!/bin/sh\nexec /usr/bin/security find-generic-password -s %s -w\n' "$item" >"$ask"
chmod 700 "$ask"
SSH_ASKPASS="$ask" SSH_ASKPASS_REQUIRE=force DISPLAY=:0 ssh-add "$key" </dev/null >/dev/null 2>&1 ||
  fail "couldn't load the key (is the login Keychain unlocked?)"
printf 'ferry-release-macbot namespaces="git" %s\n' "$(cut -d' ' -f1,2 "$key.pub")" >"$scratch/allowed_signers"

if [ "$dry" = 1 ]; then
  echo "probe" >"$scratch/probe"
  ssh-keygen -Y sign -n git -f "$key.pub" "$scratch/probe" >/dev/null 2>&1 || fail "the key doesn't sign"
  ssh-keygen -Y verify -n git -f "$scratch/allowed_signers" -I ferry-release-macbot -s "$scratch/probe.sig" \
    <"$scratch/probe" >/dev/null 2>&1 || fail "the scratch signature doesn't verify"
  echo "Dry run: would tag and release $tag on $(git rev-parse --short HEAD) ($subject); the APK and the key check out:"
  cat "$apk.sha256"
  exit 0
fi

if [ "$retag" = 0 ]; then
  git -c gpg.format=ssh -c user.signingkey="$key.pub" tag -s "$tag" -m "Ferry Messenger $tag"
  git -c gpg.ssh.allowedSignersFile="$scratch/allowed_signers" tag -v "$tag" >/dev/null 2>&1 ||
    { git tag -d "$tag" >/dev/null; fail "$tag didn't verify, so it was deleted"; }
  git push -q origin "$tag"
fi

# The release's page: how to install, what's new (the version's CHANGELOG section), and how to check the file.
sha=$(cut -d' ' -f1 "$apk.sha256")
fingerprint=$(printf '%s\n' "$cert" | tr 'a-f' 'A-F' | sed 's/../&:/g; s/:$//')
# shellcheck disable=SC2016 # the backticks are Markdown's
{
  printf 'Download `ferry-messenger-%s.apk` on your Android phone and open it. ' "$version"
  printf '[docs/INSTALL.md](https://github.com/luisten/ferry-android/blob/main/docs/INSTALL.md) walks you through it. '
  printf 'It needs Android 8.0 or newer on a 64-bit ARM phone. If you have 1.8 or later, Ferry offers you this update itself.\n\n'
  printf '## New in %s\n' "$version"
  awk -v v="$version" 'index($0, "## [" v "] ") == 1 { on = 1; next } on && /^## \[/ { exit } on' CHANGELOG.md
  printf '\nBuilt from the source of the signed tag %s and signed with the developer'"'"'s key. SHA-256:\n\n' "$tag"
  printf '```\n%s  ferry-messenger-%s.apk\n```\n\n' "$sha" "$version"
  printf 'The signing certificate'"'"'s SHA-256 fingerprint (`apksigner verify --print-certs` shows it):\n\n'
  printf '```\n%s\n```\n' "$fingerprint"
} >"$scratch/notes.md"
gh release create "$tag" --verify-tag --title "Ferry Messenger $tag" --notes-file "$scratch/notes.md" --latest \
  "$apk" "$apk.sha256" >/dev/null || fail "$tag is pushed but its release isn't: run this again to publish it"
echo "Released $tag ($(git rev-parse --short HEAD)): https://github.com/luisten/ferry-android/releases/tag/$tag"

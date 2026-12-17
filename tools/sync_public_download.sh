#!/usr/bin/env bash
set -euo pipefail

private_repo=Ambivalenton/allgorithmus-app
public_repo=Ambivalenton/allgorithmus

if [[ -z "${ALLGORITHMUS_DOWNLOAD_TOKEN:-}" ]]; then
  echo "::error::Im privaten Repository fehlt das Actions-Secret ALLGORITHMUS_DOWNLOAD_TOKEN."
  exit 1
fi

public_gh() {
  GH_TOKEN="$ALLGORITHMUS_DOWNLOAD_TOKEN" gh "$@"
}

verify_downloads() {
  jq -e --arg apk "$apk_digest" --arg sum "$sum_digest" '
    any(.assets[]; .name == "Allgorithmus.apk" and .state == "uploaded" and .digest == $apk)
    and any(.assets[]; .name == "Allgorithmus.apk.sha256" and .state == "uploaded" and .digest == $sum)
  ' >/dev/null
}

prune_old_downloads() {
  local repo="$1" cli="$2" candidates="$work/old-downloads"
  local asset_id current
  "$cli" api --paginate "repos/$repo/releases?per_page=100" | jq -r --arg tag "$tag" '
    .[]
    | select((.draft or .prerelease) | not)
    | select(.tag_name != $tag and (.tag_name | test("^allgorithmus-[0-9]+\\.[0-9]+\\.[0-9]+$")))
    | .assets[]
    | select(.name == "Allgorithmus.apk" or .name == "Allgorithmus.apk.sha256")
    | .id
  ' > "$candidates"
  while IFS= read -r asset_id; do
    current=$("$cli" api "repos/$repo/releases/latest" --jq .tag_name)
    if [[ "$current" == "$tag" ]]; then
      "$cli" api --method DELETE "repos/$repo/releases/assets/$asset_id"
    fi
  done < "$candidates"
}

work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT

tag=$(gh api "repos/$private_repo/releases/latest" --jq .tag_name)
if [[ ! "$tag" =~ ^allgorithmus-[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "::error::Das aktuelle private Release hat keinen gültigen Allgorithmus-Versions-Tag."
  exit 1
fi

gh release download "$tag" --repo "$private_repo" --dir "$work" \
  --pattern Allgorithmus.apk --pattern Allgorithmus.apk.sha256
cd "$work"
apk_digest="sha256:$(sha256sum Allgorithmus.apk | cut -d ' ' -f 1)"
sum_digest="sha256:$(sha256sum Allgorithmus.apk.sha256 | cut -d ' ' -f 1)"
sha256sum Allgorithmus.apk | cmp - Allgorithmus.apk.sha256
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs Allgorithmus.apk > signature.txt
grep -Fxq 'Signer #1 certificate SHA-256 digest: f7fb119b101c3cbe0775f35c68d84c083ccd86d855f2e6d9c0821781038cbdc3' signature.txt

public_gh api --paginate "repos/$public_repo/releases?per_page=100" > public-releases.json
release=$(jq -sc --arg tag "$tag" 'add[] | select(.tag_name == $tag)' public-releases.json)
if [[ -z "$release" ]]; then
  public_gh release create "$tag" Allgorithmus.apk Allgorithmus.apk.sha256 --repo "$public_repo" \
    --draft --target main --title "Allgorithmus ${tag#allgorithmus-}" \
    --notes "Signierte Android-APK für Android 8 oder neuer. Die SHA-256-Prüfsumme steht bei den Downloads bereit."
elif jq -e '.draft' <<< "$release" >/dev/null && ! verify_downloads <<< "$release"; then
  public_gh release upload "$tag" Allgorithmus.apk Allgorithmus.apk.sha256 --repo "$public_repo" --clobber
fi

public_gh api --paginate "repos/$public_repo/releases?per_page=100" |
  jq -sec --arg tag "$tag" '[add[] | select(.tag_name == $tag)] | select(length == 1) | .[0]' |
  verify_downloads

if [[ "$(gh api "repos/$private_repo/releases/latest" --jq .tag_name)" != "$tag" ]]; then
  echo "Ein neueres privates Release ist verfügbar. Der nächste Lauf übernimmt den Abgleich."
  exit 0
fi

public_gh release edit "$tag" --repo "$public_repo" --draft=false --prerelease=false --latest
latest=$(public_gh api "repos/$public_repo/releases/latest")
jq -e --arg tag "$tag" '.tag_name == $tag and ((.draft or .prerelease) | not)' <<< "$latest" >/dev/null
verify_downloads <<< "$latest"

# Release-Notizen und Tags bleiben bestehen. Alte APKs und Prüfsummen folgen erst nach der Prüfung.
prune_old_downloads "$public_repo" public_gh
prune_old_downloads "$private_repo" gh

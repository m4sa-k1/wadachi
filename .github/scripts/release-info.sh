#!/usr/bin/env bash
# リリースの情報を決めて確かめる。CI と Release の両方で使う。
#   版:          gradle.properties の appVersionName（引数1で上書きできる）
#   プレリリース: gradle.properties の appPrerelease（引数2で上書きできる。既定は true）
#   リリース文:   docs/releases/v<版>.md（必ず要る）
# 結果は GITHUB_OUTPUT に version, prerelease, notes, released（タグがもうあるか）を書く。
set -euo pipefail

prop() { grep "^$1=" gradle.properties | head -n1 | cut -d= -f2- | tr -d '[:space:]'; }

VERSION="${1:-}"
[ -n "$VERSION" ] || VERSION="$(prop appVersionName)"
PRE="${2:-}"
[ -n "$PRE" ] || PRE="$(prop appPrerelease)"
[ -n "$PRE" ] || PRE=true

if [ -z "$VERSION" ]; then
  echo "::error::gradle.properties に appVersionName がありません"; exit 1
fi
if [ "$PRE" != "true" ] && [ "$PRE" != "false" ]; then
  echo "::error::appPrerelease は true か false にしてください（今: $PRE）"; exit 1
fi

if git ls-remote --exit-code --tags origin "refs/tags/v$VERSION" > /dev/null 2>&1; then
  RELEASED=true
else
  RELEASED=false
fi

NOTES="docs/releases/v$VERSION.md"
if [ "$RELEASED" = "false" ]; then
  # 見出しと空行のほかに、中身が1行以上あること
  if [ ! -f "$NOTES" ] || [ "$(grep -v '^\s*#' "$NOTES" | grep -c '[^[:space:]]' || true)" -eq 0 ]; then
    echo "::error file=$NOTES::v$VERSION のリリース文がありません。$NOTES に、変わったことを書いてください（docs/releases/README.md）"
    exit 1
  fi
fi

echo "版 v$VERSION / プレリリース $PRE / リリース済み $RELEASED / リリース文 $NOTES"
if [ -n "${GITHUB_OUTPUT:-}" ]; then
  {
    echo "version=$VERSION"
    echo "prerelease=$PRE"
    echo "notes=$NOTES"
    echo "released=$RELEASED"
  } >> "$GITHUB_OUTPUT"
fi

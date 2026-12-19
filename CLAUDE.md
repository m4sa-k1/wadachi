# wadachi — 作業の引き継ぎメモ

勉強時間を記録する Android アプリ。毎日の勉強を「轍（わだち）」として残す。
このファイルは、どのセッション（Claude Code、Claude Duet など）から続けても同じように進められるようにするためのもの。

## 重要（必ず守る）

- ふだんの作業は `dev` ブランチで行う。ユーザーがはっきり指示したときだけ、ほかのブランチを使う。大きな改善は `dev` から専用のブランチを作る。
- `main` は配布用で保護されている。直接 push しない。`dev` からのプルリクエストを、CI が通ってから、ユーザーの許可を得てマージする。マージするとリリースが出ることがある。
- リリースのたびに `docs/releases/v<版>.md`（リリース文）を必ず書く。リリースはふだんプレリリース（`gradle.properties` の `appPrerelease=true`）。 版の付け方は `docs/versioning.md`（正式版は v1.0.0 から。試験版は `1.1.0-1` のようにハイフン付き。v0.1.0〜v0.1.11 は正式版前の試験版）。
- くわしくは `docs/branches.md`。

## まず読むもの

1. `docs/spec.md` — 仕様書 v1.0。すべて **[確定]**。迷ったらここに従う。
2. `docs/progress.md` — 実装の進み具合と次にやること。作業のたびに更新する。
3. `docs/branches.md` — ブランチとリリースの出し方。

## 進め方の決まり

- ユーザーとのやりとりは、わかりやすく短い日本語で行う。
- 頼まれたことだけを変える。迷ったら今の形・今の文言を残して、ユーザーに聞く（ユーザーは変更の取り消しをよく頼む）。
- ブランチとリリースは `docs/branches.md` の決まりに必ず従う（下の「重要」）。
- プルリクエストは、頼まれたときだけ作る。
- ひとまとまり終えるごとに commit して push する。仕様を変えたら `docs/spec.md` を更新し、§11 に決まったことを足す。
- ユーザーのメールアドレスなどの個人情報は、外部に出さない。

## 画面デザイン

- 正本は Claude Design のキャンバス: https://claude.ai/artifact/BofnU98RBugTJd1E47J8q8 （slug `577f8060-11e3-46b8-9300-f0ab1002220b`）
- 2026-12-20 にリポジトリの中のデザインの HTML（`design/canvas/*.dc.html`、`design/tools/sub/*.html`）は消した（ユーザーの指示）。デザインはキャンバスで見る。`design/canvas/canvas.json` と `design/tools/` のスクリプトは残っている。コードのコメントにある「設計書 〇〇.dc.html」は、キャンバスの同じ名前のボードのこと。
- キャンバスへの反映: 最新の `canvas.json` を読み直してから、変えたファイルだけを patch で送る（ページ側が `canvas.json` を書き換えていることがある）。
- `design/tools/` は、一部の画面を作ったスクリプト（ダーク版の色の置き換え、設定の下の画面、通知、Trail の週・年、タブレット）。HTML は消したので、スクリプトは参考。再実行すると、手で直した分が消えることがあるので注意。
- 色・形・文言の決まりは `docs/spec.md` の §5（とくに §5.3）にまとめてある。

## 技術の要点（詳しくは spec §7〜§9）

- Kotlin、Jetpack Compose、material3 Expressive。参考キット: https://github.com/dinoy-raj/material-3-expressive-skill （MIT）
- 単一 Activity、MVVM、Hilt、Room、DataStore、Glance（ウィジェット）、フォアグラウンドサービス（計測）、Haze（ぼかし）
- minSdk 31。パッケージ名 `me.m4sak1.wadachi`。ライセンス Apache-2.0
- 配布は GitHub Releases の APK のみ。GitHub Actions でビルドと署名（鍵は Secrets）
- 言語は日本語のみ。Material You は載せない

## ビルドとテスト

```
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

- Android SDK が必要（`local.properties` の `sdk.dir`）。入れ方は `docs/progress.md` のメモを見る。
- 実装の前に `docs/progress.md` で次にやることを選び、終えたらチェックを付けて commit・push する。

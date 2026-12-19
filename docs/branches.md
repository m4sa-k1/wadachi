# ブランチとリリースの決まり（重要・必ず守る）

2026-12-19 にユーザーが決めた形。どのセッション（Claude Code、Claude Duet など）でも、これに従う。

## 必ず守ること

1. **ふだんの作業は `dev` で行う。** ユーザーがはっきり別のブランチを指示したときだけ、ほかのブランチを使う。
2. **大きな改善は、専用のブランチを `dev` から作って行う**（例: `feature/trail-redesign`）。終わったら `dev` へのプルリクエストで入れる。
3. **`main` は配布用。直接 push しない。** `main` は保護されていて、`dev` からのプルリクエストを、Actions の CI（`build`）が通ってからマージする。
4. **`main` にマージすると、リリースが出ることがある**（下の「リリースの出し方」）。`main` へのマージは、ユーザーの許可を得てから。
5. **リリースのたびに、リリース文 `docs/releases/v<版>.md` を必ず書く。** 無いと CI が失敗し、`main` にマージできない。書き方は `docs/releases/README.md`。
6. **リリースは、ふだんはプレリリースにする。** 正式なリリースにするのは、ユーザーが指示したときだけ。

## main の保護（2026-12-20 に設定済み）

ユーザーが GitHub の Rulesets で「main保護」を作った（Active、対象はデフォルトブランチ = `main`）。
- プルリクエストでだけ変えられる（承認の数は 0）
- `build` のチェックが通らないとマージできない
- 削除と強制 push は禁止

確かめるときは `gh api repos/m4sa-k1/wadachi/rules/branches/main`。Claude からは Ruleset の変更はできない（プロキシで断られる）。

## ブランチ

| ブランチ | 使い方 |
|---|---|
| `dev` | ふだんの作業と開発のまとめ。実機で確かめるのはここ |
| 専用（`feature/…` など） | 大きな改善のときだけ。`dev` から作り、`dev` へ戻す |
| `main` | 配布する版だけ。保護あり。`dev` からのプルリクエストでだけ変える |

- 以前の作業ブランチ `claude/zen-heisenberg-5vpa8n` は、もう使わない（中身は `dev` と `main` に入っている）。
- push すると、どのブランチでも CI（リリース文の確認・テスト・lint・debug ビルド）が動く。Gradle のキャッシュを書くのは `main` と `dev` だけ。

## リリースの出し方

1. `dev` で、`gradle.properties` の `appVersionName` を上げる（例: 試験版 `1.1.0-1` → `1.1.0-2`、正式版 `1.1.0`。`docs/versioning.md`）。
2. 同じ版のリリース文 `docs/releases/v<版>.md` を書く。
3. プレリリースにするかは `gradle.properties` の `appPrerelease`。既定は `true`（プレリリース）。正式にするときだけ `false` にし、出したあと `true` に戻す。
4. `dev` から `main` へのプルリクエストを作り、CI が通ったらマージする。
5. Release ワークフローが、`v<版>` のタグがまだ無ければ、署名した APK を付けてリリースを出す。本文はリリース文。
   - タグがもうあれば何もしない。版を上げずに `main` へマージしても、リリースは出ない。
   - README や `docs/` だけの変更を `main` に入れたときは、Release ワークフロー自体が動かない（`release.yml` の `paths`。アプリ・Gradle・`gradle.properties`・リリースの仕組みが変わったときだけ動く）。
6. 手で出したいときは、Actions の Release から Run workflow を押す（版を空にすると `gradle.properties` の版。プレリリースは「gradle.properties のとおり」「true」「false」から選べる）。

- 版の付け方と `versionCode` は `docs/versioning.md`（必ず読む）。v0.1.0〜v0.1.11 は正式版の前の試験版で、最初の正式版は v1.0.0。
- Claude（Duet のクラウドの作業環境）からは、Run workflow、タグの push・作成、リリースの作成・編集・削除はできない（403。2026-12-20 に確かめた）。ブランチの push とプルリクエストはできるので、`main` へのマージでリリースが出るこの形にした。

## Release を速くするためにしたこと

- Release ではテストと lint をしない（同じコミットで CI がする）。`assembleRelease` だけを作る。
- Gradle の configuration cache を有効にした（`gradle.properties`）。
- Release は Gradle のキャッシュを読むだけにした（終わりのキャッシュ保存の時間を省く）。

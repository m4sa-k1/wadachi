# ブランチとリリースの決まり

2026-12-19 に決めた形。開発は `dev` と作業用のブランチ、正式な配布は `main`。

## ブランチ

| ブランチ | 使い方 |
|---|---|
| 作業用（`claude/…`、`feature/…` など） | 1つの直しや機能ごとに作る。終わったら `dev` へ入れる |
| `dev` | 開発のまとめ。実機で確かめるのはここ |
| `main` | 配布する版だけ。`main` に push すると、リリースが出ることがある（下） |

- Claude Code の作業ブランチ `claude/zen-heisenberg-5vpa8n` も「作業用」の1つ。
- `dev` と `main` への反映（マージ）は、ユーザーの許可を得てから行う。
- push すると、どのブランチでも CI（テスト・lint・debug ビルド）が動く。Gradle のキャッシュを書くのは `main` と `dev` だけ。

## リリースの出し方

1. `dev` で `gradle.properties` の `appVersionName` を上げる（例: `0.1.1` → `0.1.2`）。
2. `dev` を `main` に入れて push する。
3. Release ワークフローが、`v<版>` のタグがまだ無ければ、署名した APK を付けてリリースを出す。
   - タグがもうあれば何もしない。版を上げずに `main` へ push しても、リリースは出ない。
   - `0.x` の版と、`-` の付いた版（`1.0.0-beta` など）はプレリリースになる。`1.0.0` からは正式なリリース。
4. 手で出したいときは、Actions の Release から Run workflow を押す（版を空にすると `gradle.properties` の版。プレリリースのチェックはここで選ぶ）。

- `versionCode` は版から作る（`1.2.3` → `10203`）。手で書かなくてよい。v0.1.1 までの APK は `versionCode` が 1 だった。
- Claude（Duet のクラウドの作業環境）からは、Run workflow とタグの push はできない（403）。ブランチの push はできるので、`main` への push でリリースが出るこの形にした。

## Release を速くするためにしたこと

- Release ではテストと lint をしない（同じコミットで CI がする）。`assembleRelease` だけを作る。
- Gradle の configuration cache を有効にした（`gradle.properties`）。
- Release は Gradle のキャッシュを読むだけにした（終わりのキャッシュ保存の時間を省く）。

# ブランチとリリースの決まり（重要・必ず守る）

2026-12-19 にユーザーが決めた形。どのセッション（Claude Code、Claude Duet など）でも、これに従う。

## 必ず守ること

1. **ふだんの作業は `dev` で行う。** ユーザーがはっきり別のブランチを指示したときだけ、ほかのブランチを使う。
2. **大きな改善は、専用のブランチを `dev` から作って行う**（例: `feature/trail-redesign`）。終わったら `dev` へのプルリクエストで入れる。
3. **`main` は配布用。直接 push しない。** `main` は保護されていて、`dev` からのプルリクエストを、Actions の CI（`build`）が通ってからマージする。
4. **`main` にマージすると、リリースが出ることがある**（下の「リリースの出し方」）。`main` へのマージは、ユーザーの許可を得てから。
5. **リリースのたびに、リリース文 `docs/releases/v<版>.md` を必ず書く。** 無いと CI が失敗し、`main` にマージできない。書き方は `docs/releases/README.md`。
6. **リリースは、ふだんはプレリリースにする。** 正式なリリースにするのは、ユーザーが指示したときだけ。

## main の保護（2026-12-19 時点で未設定）

Claude からは保護の設定ができなかった（API がプロキシで断られる）。ユーザーが GitHub の Settings → Branches（または Rules → Rulesets）で、`main` に次を設定する。
- Require a pull request before merging（承認の数は 0 でよい）
- Require status checks to pass → `build`
- 強制 push と削除を禁止
設定されるまでも、上の「必ず守ること」のとおり、`main` には `dev` からのプルリクエストでだけ入れる。

## ブランチ

| ブランチ | 使い方 |
|---|---|
| `dev` | ふだんの作業と開発のまとめ。実機で確かめるのはここ |
| 専用（`feature/…` など） | 大きな改善のときだけ。`dev` から作り、`dev` へ戻す |
| `main` | 配布する版だけ。保護あり。`dev` からのプルリクエストでだけ変える |

- 以前の作業ブランチ `claude/zen-heisenberg-5vpa8n` は、もう使わない（中身は `dev` と `main` に入っている）。
- push すると、どのブランチでも CI（リリース文の確認・テスト・lint・debug ビルド）が動く。Gradle のキャッシュを書くのは `main` と `dev` だけ。

## リリースの出し方

1. `dev` で、`gradle.properties` の `appVersionName` を上げる（例: `0.1.2` → `0.1.3`）。
2. 同じ版のリリース文 `docs/releases/v<版>.md` を書く。
3. プレリリースにするかは `gradle.properties` の `appPrerelease`。既定は `true`（プレリリース）。正式にするときだけ `false` にし、出したあと `true` に戻す。
4. `dev` から `main` へのプルリクエストを作り、CI が通ったらマージする。
5. Release ワークフローが、`v<版>` のタグがまだ無ければ、署名した APK を付けてリリースを出す。本文はリリース文。
   - タグがもうあれば何もしない。版を上げずに `main` へマージしても、リリースは出ない。
6. 手で出したいときは、Actions の Release から Run workflow を押す（版を空にすると `gradle.properties` の版。プレリリースは「gradle.properties のとおり」「true」「false」から選べる）。

- `versionCode` は版から作る（`1.2.3` → `10203`）。手で書かなくてよい。v0.1.1 までの APK は `versionCode` が 1 だった。
- Claude（Duet のクラウドの作業環境）からは、Run workflow とタグの push はできない（403）。ブランチの push とプルリクエストはできるので、`main` へのマージでリリースが出るこの形にした。

## Release を速くするためにしたこと

- Release ではテストと lint をしない（同じコミットで CI がする）。`assembleRelease` だけを作る。
- Gradle の configuration cache を有効にした（`gradle.properties`）。
- Release は Gradle のキャッシュを読むだけにした（終わりのキャッシュ保存の時間を省く）。

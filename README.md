<p align="center">
  <img src="docs/images/banner.png" alt="wadachi — 毎日の勉強を、轍として残す。" width="100%">
</p>

<h1 align="center">wadachi</h1>

<p align="center">
  <b>毎日の勉強を、轍（わだち）として残す。</b><br>
  勉強時間を記録する Android アプリ。無料・広告なし・アカウント不要。
</p>

<p align="center">
  <a href="https://m4sak1.me/app/wadachi/">紹介ページ</a> ・
  <a href="https://github.com/m4sa-k1/wadachi/releases/latest">ダウンロード</a> ・
  <a href="https://m4sak1.me/app/wadachi/privacy/">プライバシーポリシー</a>
</p>

---

## wadachi とは

勉強した日が 1 日ずつ積み重なって、道のあとのように残っていく。wadachi は、その「続けてきた跡」を見返せるようにするための、勉強時間の記録アプリです。

記録することが目的にならないように、次の 3 つを大事に作っています。

- **始めるまでが短い。** ホームからワンタップ、ウィジェットからもワンタップで計測を始められます。
- **続けやすい。** 1 日休んだだけで連続記録が 0 に戻らないように、休息日と「おまもり」を用意しています。途切れても、最長記録は残ります。責める言い方はしません。
- **記録は自分の端末の中だけ。** アカウントも広告も解析ツールもありません。

## 画面

<table>
  <tr>
    <td width="33%"><img src="docs/images/screen-home.png" alt="ホーム"></td>
    <td width="33%"><img src="docs/images/screen-log.png" alt="記録"></td>
    <td width="33%"><img src="docs/images/screen-trail.png" alt="統計"></td>
  </tr>
  <tr>
    <td align="center"><b>ホーム</b><br>今日の時間と目標、今週の轍、すぐに始める</td>
    <td align="center"><b>記録</b><br>日ごとの記録。科目の色とアイコンつき</td>
    <td align="center"><b>統計（Trail）</b><br>勉強した日を、濃淡のカレンダーで</td>
  </tr>
</table>

実際のアプリを動かして撮影した画面です（記録は動作確認用の見本データです）。

## 主な機能

### 計測

- **ストップウォッチ**と**ポモドーロ**。ポモドーロは、初期設定で集中 25 分・休憩 5 分、4 セットごとに 15 分の長い休憩です。すべて設定で変えられます。
- 記録されるのは集中した時間だけです。途中で終えた場合は、そこまでの時間を記録します。
- アプリを閉じても計測は続きます。止め忘れたときは、通知で確認します（初期設定は 3 時間）。
- 夜遅くまで勉強する人のために、**日付が変わる時刻**を設定できます（初期設定は午前 4 時）。

### 轍（Trail）

- 1 日 1 マスのカレンダーで、勉強した時間が長いほど色が濃くなります。週・月・年の単位で見られます。
- 科目ごとの内訳、よく勉強する時間帯、曜日ごとの平均、1 回の平均の長さなど、振り返りのための分析も用意しています。
- **連続記録**は、週に 1 日の休息日と、7 日続けるともらえる「おまもり」（最大 3 つ）で守られます。

### 目標とお祝い

- 1 日の目標（5 分単位）と、1 週間の目標（1 時間単位）を決められます。
- 達成した日は、お祝いの画面を表示します。達成は画像にして、Instagram ストーリーや X に共有できます（画像のコピー・保存もできます）。画像は端末の中で作られます。

### 通知・ウィジェット

- 計測中の通知から、一時停止と終了ができます（ロック画面からも）。Android 16 以上では、ステータスバーに残り時間のチップを出します。
- リマインダーは曜日と時刻で決められます。目標に届いた日は知らせません。
- ホーム画面ウィジェットは、小・中・大の 3 種類。今日の時間と目標の進み具合を確認でき、ワンタップで計測を始められます。

### バックアップ

- 記録は JSON / CSV で書き出し・読み込みができます。機種を変えるときも、これで引き継げます。

## インストール

1. [GitHub Releases](https://github.com/m4sa-k1/wadachi/releases/latest) の最新版から APK をダウンロードします。
2. ダウンロードしたファイルを開き、「この提供元のアプリを許可」を選びます。
3. 画面の案内に従ってインストールします。

- 対応は **Android 12 以上**、言語は日本語のみです。
- 配布は GitHub Releases のみで、Google Play では提供していません。APK は GitHub Actions でビルドし、署名しています。
- 新しい版が出ると、アプリの中でお知らせします（設定の「アップデートの確認」でオフにできます）。

## プライバシー

記録は端末の中にだけ保存され、運営者のサーバーには送られません。通信は、新しい版の確認（GitHub の公開 API）と、利用者が共有ボタンを押したときの共有だけです。

- [プライバシーポリシー](https://m4sak1.me/app/wadachi/privacy/)
- [データの削除について](https://m4sak1.me/app/wadachi/data-deletion/)

## よくある質問

<details>
<summary>機種を変えたら、記録は引き継げますか。</summary>

設定の「バックアップ」から JSON を書き出し、新しい端末のアプリで読み込んでください。

</details>

<details>
<summary>勉強しない日があると、連続記録は 0 に戻りますか。</summary>

週に 1 日の休息日と「おまもり」が自動で使われます。それでも途切れた場合も、最長記録は残ります。

</details>

<details>
<summary>止め忘れたまま寝てしまいました。</summary>

記録の終了時刻は、あとから修正できます。長く続いた計測は、通知でも確認します。

</details>

<details>
<summary>iPhone や、日本語以外には対応していますか。</summary>

Android 12 以上で、日本語のみです。

</details>

## 開発

Kotlin、Jetpack Compose（Material 3 Expressive）、Hilt、Room、DataStore、Glance、Haze。単一 Activity、MVVM です。最低対応は Android 12（minSdk 31）。

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Android SDK が必要です（`local.properties` の `sdk.dir`）。

| ファイル | 内容 |
| --- | --- |
| [docs/spec.md](docs/spec.md) | 仕様書 |
| [docs/progress.md](docs/progress.md) | 実装の進み具合と、次にやること |
| [docs/branches.md](docs/branches.md) | ブランチとリリースの決まり |
| [CLAUDE.md](CLAUDE.md) | 作業を引き継ぐときのメモ |
| [design/canvas/](design/canvas/) | 画面デザイン（Claude Design のキャンバスの写し） |

## ライセンス

[Apache License 2.0](LICENSE)。使っている部品とフォントのライセンスは、アプリの設定の「ライセンス」から確認できます。

## お問い合わせ

不具合やご質問は、[紹介サイトのコンタクトページ](https://m4sak1.me/contact/)、または X（[@m4sa_k1](https://x.com/m4sa_k1)）までご連絡ください。

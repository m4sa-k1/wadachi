<p align="center">
  <img src="docs/images/banner.png" alt="wadachi — 毎日の勉強を、轍として残す。" width="100%">
</p>

<h1 align="center">wadachi</h1>

<p align="center">
  <b>毎日の勉強を、轍（わだち）として残す。</b><br>
  勉強時間を記録する Android アプリ。無料・広告なし・アカウント不要。<br>
  <sub>A free study-time tracker for Android — no ads, no account. <a href="#-english">English ↓</a></sub>
</p>

<p align="center">
  <a href="https://github.com/m4sa-k1/wadachi/releases/latest"><img src="https://img.shields.io/github/v/release/m4sa-k1/wadachi?label=%E6%9C%80%E6%96%B0%E7%89%88&color=A8330F" alt="最新版"></a>
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white" alt="Android 12 以上">
  <img src="https://img.shields.io/badge/%E8%A8%80%E8%AA%9E-%E6%97%A5%E6%9C%AC%E8%AA%9E%20%7C%20English%20%7C%20%E4%B8%AD%E6%96%87-FFB59C" alt="日本語・English・中文">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache%202.0-54463D" alt="Apache License 2.0"></a>
</p>

<p align="center">
  <a href="https://m4sak1.me/app/wadachi/">紹介ページ</a> ・
  <a href="https://github.com/m4sa-k1/wadachi/releases/latest">ダウンロード</a> ・
  <a href="https://m4sak1.me/app/wadachi/privacy/">プライバシーポリシー</a>
</p>

---

## 🌱 wadachi ってどんなアプリ？

勉強した日が 1 日ずつ積み重なって、道のあと（轍）のように残っていく。
wadachi は、その **「続けてきた跡」** を見返せるようにするための、勉強時間の記録アプリです。

| | |
| --- | --- |
| ⚡ **すぐ始められる** | ホームの ▶ やウィジェットから、ワンタップで計測スタート |
| 🌿 **続けやすい** | 1 日休んでも連続記録は消えません（休息日と「おまもり」）。責める言い方はしません |
| 🔒 **記録は端末の中だけ** | アカウント・広告・解析ツールはありません |
| 🌏 **4 つの言語** | 日本語・English・简体中文・繁體中文。アプリの中で切り替えられます |

## 📱 画面

<table>
  <tr>
    <td width="33%"><img src="docs/images/screen-home.png" alt="ホーム"></td>
    <td width="33%"><img src="docs/images/screen-log.png" alt="記録"></td>
    <td width="33%"><img src="docs/images/screen-trail.png" alt="統計"></td>
  </tr>
  <tr>
    <td align="center">🏠 <b>ホーム</b><br>今日の時間と目標、今週の轍</td>
    <td align="center">🕘 <b>記録</b><br>日ごとの記録を科目の色つきで</td>
    <td align="center">👣 <b>統計（Trail）</b><br>勉強した日を濃淡のカレンダーで</td>
  </tr>
</table>

<sub>試験版のときに実際のアプリで撮影した画面です（記録は動作確認用の見本データです）。</sub>

## ✨ できること

### ⏱️ 計測
- **ストップウォッチ** と **ポモドーロ** の 2 つ。ポモドーロは初期設定で 集中 25 分・休憩 5 分、4 セットごとに 15 分の長い休憩（すべて変えられます）
- 記録されるのは **集中した時間だけ**。途中で終えても、そこまでの時間が残ります
- アプリを閉じても計測は続きます。止め忘れたときは通知でお知らせ（初期設定は 3 時間）
- 🌙 夜ふかし派のために **日付が変わる時刻** を 1 分単位で設定できます（初期設定は午前 4 時）

### 🕘 記録
- 日付ごとの一覧。手で足したり、時刻や科目をあとから直したりできます
- 📅 日付を押すと **その日の画面**。合計、科目ごとの割合、時刻に沿ったタイムラインで 1 日を振り返れます
- 科目は 18 色から。並べ替え・アーカイブもできます

### 👣 轍（Trail）
- 1 日 1 マスのカレンダー。たくさん勉強した日ほど色が濃くなります（週・月・年）
- 科目ごとの内訳、よく勉強する時間帯、曜日ごとの平均などの振り返り
- 🧿 **連続記録** は、週 1 日の休息日と、7 日続けるともらえる「おまもり」（最大 3 つ）で守られます

### 🎯 目標とお祝い
- 1 日の目標（5 分単位）と 1 週間の目標（1 時間単位）
- 🎉 達成した日はお祝い。画像にして Instagram ストーリーや X に共有できます。その日の記録も画像にできます（画像は端末の中で作ります）

### 🔔 通知・ウィジェット
- 計測中の通知から一時停止・終了（ロック画面からも）。Android 16 以上はステータスバーに残り時間のチップ
- ⏰ リマインダーは曜日と時刻で。目標に届いた日は知らせません
- 🧩 ホーム画面ウィジェットは小・中・大の 3 種類。ワンタップで計測を始められます

### 🎨 見た目
- ライト・ダーク・端末に合わせるの 3 つのテーマと、計測ボタンの色
- 🌏 日本語・English・简体中文・繁體中文（はじめての起動のときと、設定の「言語」で選べます）
- 🐢 **画面の動きを減らす** 設定（はじめは端末の「アニメーションを削除」に合わせます）

### 💾 バックアップ
- ☁️ Android の自動バックアップ（Google ドライブ）に記録と設定が含まれ、機種変更のときに自動で戻ります
- 📤 JSON / CSV での書き出し・読み込みもできます

## 📥 インストール

1. [GitHub Releases](https://github.com/m4sa-k1/wadachi/releases/latest) から最新の APK をダウンロード
2. ファイルを開いて「この提供元のアプリを許可」を選ぶ
3. 画面の案内に従ってインストール

> [!NOTE]
> - 対応は **Android 12 以上**、言語は日本語・英語・中国語（簡体字・繁体字）です
> - 配布は GitHub Releases だけで、Google Play にはありません（APK は GitHub Actions でビルド・署名しています）
> - 新しい版が出るとアプリの中でお知らせします（設定の「アップデートの確認」でオフにできます）
> - 正式版は `v1.0.0` のような版、試験版は `v1.1.0-1` のようにハイフンの付いた版です（v0.1.0〜v0.1.11 は正式版の前の試験版。[版の付け方](docs/versioning.md)）

## 🔐 プライバシー

記録は端末の中にだけ保存され、運営者のサーバーには送られません。
通信するのは、新しい版の確認（GitHub の公開 API）と、共有ボタンを押したときの共有だけです。

- 📄 [プライバシーポリシー](https://m4sak1.me/app/wadachi/privacy/)
- 🗑️ [データの削除について](https://m4sak1.me/app/wadachi/data-deletion/)

## ❓ よくある質問

<details>
<summary>📲 機種を変えたら、記録は引き継げますか？</summary>

Android の自動バックアップがオンなら、新しい端末で自動で戻ります。手動で移すときは、設定の「バックアップ」から JSON を書き出して、新しい端末で読み込んでください。

</details>

<details>
<summary>🔥 勉強しない日があると、連続記録は 0 に戻りますか？</summary>

週に 1 日の休息日と「おまもり」が自動で使われます。それでも途切れた場合も、最長記録は残ります。

</details>

<details>
<summary>😴 止め忘れたまま寝てしまいました…</summary>

終了した時刻は、あとから直せます。長く続いた計測は、通知でも確認します。

</details>

<details>
<summary>🍎 iPhone には対応していますか？</summary>

いまは Android 12 以上だけです。言語は日本語・英語・中国語（簡体字・繁体字）に対応しています。

</details>

<details>
<summary>🏷️ v0.1.x と v1.0.0 の違いは？</summary>

v0.1.0〜v0.1.11 は正式版の前の試験版です。最初の正式版が v1.0.0 で、試験版の上からそのまま更新でき、記録と設定は残ります。これからの試験版は `v1.1.0-1` のようにハイフンの付いた版で出します（[版の付け方](docs/versioning.md)）。

</details>

## 🛠️ 開発

Kotlin ・ Jetpack Compose（Material 3 Expressive）・ Hilt ・ Room ・ DataStore ・ Glance ・ Haze。単一 Activity の MVVM で、最低対応は Android 12（minSdk 31）です。

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Android SDK が必要です（`local.properties` の `sdk.dir`）。

| 📁 ファイル | 内容 |
| --- | --- |
| [docs/spec.md](docs/spec.md) | 仕様書 |
| [docs/progress.md](docs/progress.md) | 実装の進み具合と次にやること |
| [docs/branches.md](docs/branches.md) | ブランチとリリースの決まり（必読） |
| [docs/releases/](docs/releases/) | 各版のリリース文 |
| [docs/versioning.md](docs/versioning.md) | 版の付け方（正式版と試験版、versionCode） |
| [CLAUDE.md](CLAUDE.md) | 作業を引き継ぐときのメモ |

## 📜 ライセンス

[Apache License 2.0](LICENSE)。使っているライブラリとフォントのライセンスは、アプリの「設定 → オープンソースライセンス」から見られます。

## 💌 お問い合わせ

不具合やご質問は **sup@m4sak1.me** まで（アプリの「設定 → お問い合わせ」からも送れます）。
[紹介サイトのコンタクトページ](https://m4sak1.me/contact/) や X（[@m4sa_k1](https://x.com/m4sa_k1)）でも受け付けています。

---

## 🇬🇧 English

**wadachi** keeps a record of how long you study each day, so your study days build up like a rut ("wadachi" in Japanese) that you can look back on. Free, no ads, no account.

- ⏱️ **Timing:** stopwatch and Pomodoro (focus, break and long-break lengths and sets are adjustable). Only focused time is recorded.
- 🕘 **Log:** records by date, manual entry and editing, and a day view with a subject breakdown and a timeline.
- 👣 **Trail:** week, month and year heat maps, subject breakdown, best hours and weekdays, and streaks protected by a weekly rest day and "charms".
- 🎯 **Goals:** daily and weekly goals with a celebration you can share as an image to Instagram Stories or X.
- 🔔 **Notifications and widgets:** pause or stop from the notification, reminders by weekday and time, and small, medium and large home screen widgets.
- 💾 **Backup:** Android's automatic backup (Google Drive), plus JSON / CSV export and import.
- 🌏 **Languages:** Japanese, English, Simplified Chinese and Traditional Chinese.

**Install:** download the latest APK from [GitHub Releases](https://github.com/m4sa-k1/wadachi/releases/latest) (Android 12 or later). wadachi is not on Google Play.

**Privacy:** your records stay on your device. The app only goes online to check for new versions (GitHub's public API) and when you choose to share. See the [privacy policy](https://m4sak1.me/app/wadachi/privacy/) and [data deletion](https://m4sak1.me/app/wadachi/data-deletion/) pages.

**Contact:** sup@m4sak1.me

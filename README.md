<p align="center">
  <img src="docs/images/banner.png" alt="wadachi — 毎日の勉強を、轍として残す。" width="100%">
</p>

# wadachi

勉強時間を記録する Android アプリです。毎日の勉強を「轍（わだち）」として残し、週・月・年の足あとで振り返れます。

- 無料・広告なし・アカウント不要
- 記録は端末内にのみ保存（運営者のサーバーには送りません）
- 日本語のみ、Android 12 以上

紹介ページ: <https://m4sak1.me/app/wadachi/>

## 画面

<p>
  <img src="docs/images/screen-home.png" alt="ホーム" width="30%">
  <img src="docs/images/screen-log.png" alt="記録" width="30%">
  <img src="docs/images/screen-trail.png" alt="統計" width="30%">
</p>

実際のアプリを動かして撮影した画面です（記録は動作確認用の見本データです）。

## 主な機能

- **計測**: ストップウォッチとポモドーロ。集中・休憩の長さとセット数を設定できます。日付の切り替え時刻（初期設定は午前 4 時）を基準に記録します。
- **轍の表示**: 週・月・年の単位で、勉強した日を足あとのように確認できます。週 1 日の休息日と「おまもり」で、連続記録が途切れにくくなっています。
- **目標**: 1 日の目標（5 分単位）と 1 週間の目標（1 時間単位）。達成した日には、お祝いの画面と、Instagram ストーリーや X に投稿できる画像を表示します。
- **通知**: 計測中の通知、止め忘れたときの終了時刻の修正、曜日と時刻を決められるリマインダー。
- **ウィジェット**: 小・中・大。今日の時間と目標の進み具合を確認し、ホーム画面から計測を始められます。
- **バックアップ**: JSON / CSV で書き出し・読み込みができます。

## インストール

1. [GitHub Releases](https://github.com/m4sa-k1/wadachi/releases/latest) の最新版から APK をダウンロードします。
2. ダウンロードしたファイルを開き、「この提供元のアプリを許可」を選びます。
3. 画面の案内に従ってインストールします。

配布は GitHub Releases のみで、Google Play では提供していません。APK は GitHub Actions でビルドし、署名しています。

## プライバシー

- [プライバシーポリシー](https://m4sak1.me/app/wadachi/privacy/)
- [データの削除について](https://m4sak1.me/app/wadachi/data-deletion/)

通信は、新しい版の確認（GitHub の公開 API。設定でオフにできます）と、利用者が共有ボタンを押したときの共有だけです。

## 開発

Kotlin、Jetpack Compose（Material 3 Expressive）、Hilt、Room、DataStore、Glance、Haze を使っています。単一 Activity、MVVM。

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Android SDK が必要です（`local.properties` の `sdk.dir`）。

| ファイル | 内容 |
| --- | --- |
| [docs/spec.md](docs/spec.md) | 仕様書 |
| [docs/progress.md](docs/progress.md) | 実装の進み具合と、次にやること |
| [CLAUDE.md](CLAUDE.md) | 作業を引き継ぐときのメモ |
| [design/canvas/](design/canvas/) | 画面デザイン（Claude Design のキャンバスの写し） |

## ライセンス

[Apache License 2.0](LICENSE)。使っている部品とフォントのライセンスは、アプリの設定の「ライセンス」から確認できます。

## お問い合わせ

不具合やご質問は、[紹介サイトのコンタクトページ](https://m4sak1.me/contact/)、または X（[@m4sa_k1](https://x.com/m4sa_k1)）までご連絡ください。

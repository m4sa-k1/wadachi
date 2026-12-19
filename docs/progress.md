# 実装の進み具合

最終更新: 2026-12-19

仕様（`docs/spec.md` v1.0）と画面デザイン（Claude Design のキャンバス。リポジトリの中の HTML の写しは 2026-12-20 に削除）は確定済み。ここからは実装。
1つ終えたら `[x]` にして、気づいたことを下の「メモ」に書く。

## 0. 準備

- [x] 仕様書を確定（v1.0）
- [x] 画面デザインを確定し、リポジトリに写しを置く（`design/`）
- [x] Meta の開発者登録で Instagram 共有用のアプリ ID を取る（取得済み。`ShareActions.INSTAGRAM_APP_ID` に入れた。アプリ ID は公開してよい値。app secret はリポジトリに入れない。Meta 側のプライバシーポリシー URL とデータ削除の手順の入力はユーザーが行う）
- [x] 署名鍵を作った（別の場所に控える）
- [x] 署名鍵の4つの値を GitHub Actions の Secrets に入れた（ユーザーが行った）

## 1. 土台

- [x] Android プロジェクトを作る（Gradle の Kotlin DSL、バージョンカタログ、`me.m4sak1.wadachi`、minSdk 31）
- [x] Compose、material3 Expressive、Hilt、Room、DataStore を入れる
- [x] テーマの色（ライト・ダーク）
- [x] フォント同梱（Google Sans Flex、Google Sans Code、LINE Seed JP）と、文字・形のテーマ
- [x] アイコン: Material Symbols Rounded（塗りつぶし、太さ 600）。npm の `@material-symbols/svg-600`（Apache-2.0）の SVG から `ui/common/Symbols.kt` の `Sym` を作り、`material-icons-extended` は外した。一部は近い名前で代用（バックアップ=cloud_upload、アップデート=mobile_arrow_down、振動=mobile_vibrate、分析=query_stats）。足跡は footprint。新しいアイコンを足すときは、同じ SVG から `Sym` に足す
- [x] GitHub Actions: プッシュでビルドとテスト、タグで署名付き APK をリリースに添付
- [x] LICENSE（Apache-2.0）を置く

## 2. データ

- [x] Room: Subject、Session、Goal、Reminder（`data/db/`、スキーマは `app/schemas/`）
- [x] DataStore: 設定（`data/settings/`、spec §6）
- [x] 集計ロジック（1日の区切り、週の始まり、連続記録・お休み・おまもり）とユニットテスト（`domain/`）
- [x] リポジトリ（`data/repo/`）と Hilt（`di/DataModule.kt`）
- [x] 科目の色（18色のキー、`ui/theme/SubjectColors.kt`）と、初回の科目の例（はじめての説明の5枚目で選ぶ）
- [x] バックアップの JSON/CSV 変換（§5 で）

## 3. 計測

- [x] フォアグラウンドサービス（ストップウォッチ、ポモドーロ、強制終了からの復元）。`domain/timer/ActiveTimer.kt`（純粋な状態とテスト）、`service/`（TimerController、TimerService）。実機では未確認
- [x] 計測中の通知（`service/TimerNotifier.kt`、`TimerService.kt`、帯の計算は `domain/timer/PomodoroBar.kt` とテスト）: 計測中・一時停止・待機・切り替え・止め忘れ・目標達成（「画像で共有」「閉じる」）。ストップウォッチは今日の合計と目標までの帯、ポモドーロは1巡の流れの帯（`NotificationCompat.ProgressStyle`）。Android 16 のチップは `setRequestPromotedOngoing`。帯は1分ごとに更新。実機未確認。未実装: 止め忘れの「時刻を直す」ボタン、チップに出す残り時間の調整、「画像で共有」は押すとお祝いの画面を開くだけ（共有の選択はその画面で）
- [x] 計測開始シート、計測中の画面（`ui/start/`、`ui/timer/`。840dp以上は左にタイマー、右に操作の2列）

## 4. 画面

- [x] ナビ（つながったボタン＋FAB）と計測開始シート・計測中の画面（`ui/WadachiRoot.kt`、`ui/start/`、`ui/timer/`）。残り: FAB のモーフィング、計測画面のクッキー形の飾り。実機・見た目は未確認
- [x] Home（`ui/home/`）。残り: 最近の科目の並び
- [x] Log（`ui/log/`: 日付ごとの一覧、科目の絞り込みメニュー、編集・手動追加のシート、時刻のダイヤル、削除の取り消し、日付ジャンプ、記録がないとき）。実機は未確認。編集で時刻を変えると長さは「開始〜終了」になる
- [x] Trail（`ui/trail/`、計算は `domain/TrailCalc.kt` とテスト）: 週の積み上げ棒、月のカレンダー、年のヒートマップ、合計と前の期間との比較、連続記録、科目の内訳、分析（目標の達成、時間帯、曜日、集中のよう）、7日未満の案内。実機は未確認。残り: ポモドーロのセット完走率、年の月目盛り、タブレット2列
- [x] 目標達成のお祝いと画像で共有（`ui/celebrate/`、`share/`、`service/CelebrationManager.kt`）。1日・1週間の目標、それぞれ1回まで。画像はストーリー1080×1920とポスト1200×675。アプリを閉じているときは通知。画像の見た目は実機で未確認。**Instagram の直接連携は、Meta のアプリ ID を `ShareActions.INSTAGRAM_APP_ID` に入れると有効になる（空の間は通常の共有で Instagram に渡す）**
- [x] 設定（`ui/settings/`）と科目・科目の追加・編集（`ui/subjects/`）は実装済み（並べ替えは上下の矢印。ドラッグは未）。テーマの切り替えも反映。目標・ポモドーロ（`ui/settings/GoalScreen.kt`、`PomodoroScreen.kt`、ダイヤル `ui/common/RotaryDial.kt`、計測開始シートも同じダイヤル）も実装済み。ダイヤルの吸い付き（バネ）は未。リマインダー（`ui/settings/RemindersScreen.kt`、`reminder/`、`domain/ReminderTime.kt`とテスト。AlarmManager の正確な時刻、再起動後の再予約、目標達成日は通知しない、「始める」で開始シート）も実装済み（実機未確認）。ライセンス画面（`ui/settings/LicensesScreen.kt`、全文は `app/src/main/assets/licenses/`。行を押すと全文）も実装済み。はじめての説明（`ui/onboarding/`）は5枚を実装済み。初回起動で出し、設定の「使い方を見る」からも見られる。動きは簡略版（クッキー形の回転と轍、FAB の広がり、マスが埋まる動き、お祝いの形）で、動きを減らす設定なら静止。5枚目は科目チップ（数学・英語・国語・物理・化学・生物から選ぶ）、目標、リマインダー。未実装: 5枚目の「追加」チップ、形のモーフィングは角の丸みだけ、実画面の縮小表示ではなく簡略な絵。実機未確認。残り: 起動画面
- [x] 記録がないときの画面、起動画面（`ui/splash/SplashOverlay.kt`。OS の起動画面は静止のクッキー形と轍、そのあとアプリ内で約1秒の動き。設定でオフにできる。実機未確認。OS 側の起動画面は静止画でアニメーション付きベクターにはしていない）、はじめての説明

## 5. そのほか

- [x] ウィジェット（`widget/`、Glance。小・中・大、科目ボタンでワンタップ計測、計測中は一時停止・終了、波線と轍は画像、設定画面 `WidgetConfigActivity`）。実機未確認。残り: 設定画面のプレビューと「ボタンに出す科目」の選択UI、クッキー形（小）、ウィジェット一覧用のプレビュー画像、日付が変わったときの更新（いまは30分ごと）
- [x] リマインダー（AlarmManager）
- [x] バックアップ（`data/backup/`、`ui/settings/BackupScreen.kt`。JSON の書き出し・読み込み（同じ ID は上書き、ほかは残す）と CSV。変換はテスト済み。実機未確認。自動バックアップは allowBackup のまま）
- [x] アップデートの確認（`data/update/UpdateChecker.kt`。起動時に最大1日1回、GitHub の最新リリースを確認。新しければ Home の上に案内を出し、タップでリリースページを開く。設定でオフにできる。バージョン比較はテスト済み。案内の見た目はキャンバスに無いので仮。実機未確認）
- [x] タブレット（幅600dp以上で左のナビゲーションレール、840dp以上で Home と Trail を2列。`ui/WadachiRoot.kt` の `NavRail`、`HomeScreen`、`TrailScreen`）。Log は840dp以上で左に一覧、右に編集の2ペイン（`EditSheet` の `inline`）。未実装: 計測中の画面の2列。実機未確認
- [ ] 最初のリリース v1.0.0（いちばん最後。署名つきビルドを GitHub Actions で試す）
  - 初回の Actions は署名で失敗（Secrets の KEY_ALIAS と KEY_PASSWORD の入れ間違い）。Secrets を直して再実行する。
  - 署名なしの `assembleRelease`（R8 と縮小あり）と `lintRelease` は通る。署名つきは Actions で初めて試す。

### 実機の指摘への対応（引き継ぎ・最新）

実機で見つかった直しを、上から順に進めている。済みと残りは次のとおり。

**済み（push 済み）**
- ナビの形と動き、タブ・画面の移動アニメーション、つながったボタンの動き、ダイヤルの連続した動き、1日の目標を5分刻みに、選択ダイアログ（`ChoiceDialog`）。spec §11 の 31〜33。
- 開始シートの広がり（FAB から広がる）、計測画面の円（波とクッキー）、計測中の FAB は「計測画面を開き直す」、通知から計測画面を開く、終了ダイアログの作り直し、「記録しました」の表示。spec §11 の 34〜38。
- 記録の並び（Home はつながりを直した）と、記録の左の四角に記録のしかたのアイコン（ポモドーロ=timer、ストップウォッチ=schedule、手入力=edit）、ポモドーロのセット数の表示（`ui/common/SessionBadge.kt`）。
- Log の科目メニューを、下の内容を動かさない浮かぶメニューに（`LogScreen.kt` の `FilterRow` の Popup）。
- Home の目標の波を遅く（`waveSpeed = 10.dp`）。
- 画面の上下の帯をなくし、内容を状態バー・ナビバーの下まで流すように（`ui/common/Insets.kt` の `barsPadding`・`topInset`・`bottomInset`。root では横の insets だけを避ける。Log は見出しが固定なので、見出しを状態バーの分だけ下げる）。計測画面・はじめての説明はこれまでどおり。実機未確認。
- 下のナビの後ろのぼかしの帯（設計書 `Main.dc.html` の `.pb`）。高さ190dp、下へ向かうほど強くぼかす（Haze 2.3.0。ぼかしは別モジュールなので `haze-blur` を依存に足した）。Home・Log・Trail のタブで、下のナビがある幅のときだけ。`WadachiRoot.kt` の `BottomBlurBand`。実機未確認。
- Trail のグラフの出てくる動き（`TrailScreen.kt` の `rememberAppear`・`rise`・`stamp`）。週の棒・月ごとの合計・時間帯・曜日は左から順に下から伸びる。月のカレンダーは1日から順にスタンプのように押される。年のヒートマップは左の週から順に現れる。内訳の帯は左から伸びる。期間を切り替えたり前後に動かしたりすると、もう一度動く。折れ線のグラフは今の画面に無いので対象外。実機未確認。
- 独自のお知らせ表示（`ui/common/Notice.kt` の `NoticeHost` と `SnackbarHostState.notice`）。角丸24dp の primaryContainer の面に、丸いアイコン（保存はチェック、削除・捨てたはごみ箱）と文言、「元に戻す」は右の丸いボタン。root と Log の両方で使う。root のお知らせは、下のナビ（FAB）に重ならないよう Log と同じ高さ（140dp）にした。実機未確認。
- 統計の週の棒グラフを設計書（`design/canvas/TrailWeek.dc.html`）どおりに作り直した（`TrailScreen.kt` の `WeekBars`）。高さ216dp、科目ごとに角の丸い棒を2dp あけて積む（長い科目が下）、目標の点線（棒の下端から112dp）と「目標 3h」の札、休みは「休」の四角、先の日は点線の四角、今日は塗った丸、科目の色の見本。実機未確認。
- Log の科目メニュー（`LogScreen.kt` の `FilterRow`）: 位置をボタンのすぐ下に（`BelowAnchor`。入らなければ上）。面に影と細い縁を付けて背景と見分けやすく。開く・閉じる動き（ふわっと大きくなる）と、矢印の回る動き。開いているあいだのボタンの色を設計書どおりに。実機未確認。
- v0.1.3 の直し（すべて実機未確認。spec §11 の 39〜44）:
  - 統計の週グラフを見やすく（1日1本のつながった棒、0m を出さない、目標の値は見本の行へ）。
  - 計測画面: セットを小さなクッキー形に、下の文を「次は… · 今日の合計 …」に（`TimerViewModel.todaySavedSec`）、波を速く（1.6秒で1波長）。
  - 計測を終える画面を、ダイアログからふつうのページ `FinishPage` に作り直した（`TimerScreen.kt`）。
  - 計測開始シートを、下から出入りする形に（`StartSheet.kt`）。
  - お知らせを左右にはらって消せるように（`Notice.kt`）。
  - 科目の並べ替えで、押しのけられる行と離した行がなめらかに動くように（`SubjectsScreen.kt`）。
  - 計測中の通知の文面と帯の色を設計書 NotifyKinds どおりに（`TimerNotifier.kt`）。
  - 使い方の1枚目: クッキー形は60秒で1周、轍は起動画面と同じ動き（`OnboardingScreen.kt` の `Welcome`）。
  - ライセンス一覧を AboutLibraries で自動で集めるように（それまでは手書きの10件だった）。件数は CI の「ライセンス一覧の件数」に出る。
- v0.1.4 の直し（実機未確認）:
  - お知らせ: はらう動きを指にそのまま付いていく形にし、離した速さを引き継いで抜ける。影をやめ、細い縁で見分ける。
  - 科目の並べ替え: 持ち上げた行の影を、角の丸い形どおりに出す（四角い影が出ていた）。
  - 計測開始シート: シートのどこを下へ引いても、指に付いて下がり、離すと閉じるか戻る。
- v0.1.5: ウィジェットの作り直し（ブランチ `feature/widgets` → dev → main。実機未確認。spec §11 の 45〜46）:
  - 小・中・大と計測中を、設計書 `design/canvas/WidgetCard.dc.html` の色（背景4種）・余白（小18dp、中大16dp、クッキー34dp）・角（28dp、丸み大は小がまん丸で中大56dp）・文字の大きさ（数字32/40sp、単位15/18sp）で描き直した（`widget/WadachiWidgets.kt` の `WidgetContent`）。
  - 右の列は幅150dp。待機中はつながった科目ボタン3つ（再生アイコン・科目名・色の点）、計測中は「一時停止」（テラコッタ）と「終了」を 3:2 で。四隅で丸みが違うボタンは Glance の角丸で描けないので、形の drawable（`widget_btn_*`）を敷いて色を塗る。
  - ロゴ・波線（進んだぶんは波、残りは平ら）・ポモドーロのセット・轍（7列5行、今日は丸、先の日は点線）・クッキー形は端末で画像にする（`WidgetImages.kt`）。幅に合わせるため `SizeMode.Exact`。
  - 計測中の時間は spec どおり分単位（「18m」「1h 05m」）。設計書の「18:42」の秒は出さない。
  - 選ぶ画面のプレビュー: Android 12 以上は `widget_*_info.xml` の `android:previewLayout`（`layout/widget_preview_*.xml`、設計書の見本の値）。Android 15 以上は Glance の生成プレビュー（`providePreview` と、起動時の `GlanceAppWidgetManager.setWidgetPreviews`。1時間に2回ほどの制限があるので、アプリの版ごとに1回だけ。`WidgetUpdater.publishPreviews`）。`previewLayout` は生成用スクリプトなしの手書き相当の XML なので、見た目を変えたらこの XML も直す。
  - 設定画面（`WidgetConfigActivity.kt`）: 上のプレビューを本物と同じ Glance の描き方（`GlanceAppWidget.compose` で RemoteViews を作って表示）にした。設計書 `WidgetConfig.dc.html` どおり「プレビュー」（大きさ・表示の例）、「表示する内容」、「ボタンに出す科目」、「見た目」（背景の濃さは 25/50/75/100% のつながったボタン）、下に「ウィジェットを保存する」。

- v0.1.6: 2026-12-19 午後の直し（ブランチ `feature/polish-1219` → dev → main。実機未確認。spec §11 の 47〜48）:
  - 何時何分の時刻は時計の形（`ui/log/EditSheet.kt` の `TimeDialog`、M3 の TimePicker、1分単位）。日付が変わる時刻も時計で分まで（設定 `dayStartMinute`。以前の `day_start_hour` は読み替える）。
  - ダイヤル（`RotaryDial`）は、はじくと勢いのまま滑って一番近い目盛りに止まる。止め忘れの確認はダイヤル（1〜12時間）。
  - ライセンス画面: 行が上から順に現れ、全文へは横に移る（ほかの画面の移動と同じ）。
  - 自動バックアップ: それまでは `allowBackup` の既定（アプリのデータをほぼすべて）だった。`res/xml/data_extraction_rules.xml` で記録と設定を明示した。
  - プライバシーポリシーは `https://m4sak1.me/app/wadachi/privacy`。お問い合わせ `sup@m4sak1.me` を追加。運営者のアイコンをドット絵の画像に。
  - 使い方の2枚目: 設計書 `Onboarding.dc.html` の step 1 の形（小さなホーム画面、ナビ、FAB、計測開始シート）。設計書は FAB からシートへ広がる動きだが、アプリのシートは下から上がる形に変えたので、使い方も下から上がる動きにした。
  - 統計の期間切り替え: グラフと右の数字のカードは横にずれながら入れ替わり、カードの高さはバネで変わる。年だけのカードの出入りと、下のカードのずれもなめらかに。目標の1日・1週間の切り替えも同じ。

- v0.1.7: 2026-12-20 の直し（ブランチ `fix/trail-switch` → dev → main。実機未確認。spec §11 の 49〜52）:
  - 統計の年→月で重なっていた: 下のカードの位置のバネ（animateItem）が上のカードの伸び縮みに遅れていた。グラフと数字のカードは M3 のフェードスルー（古い中身が先に消える）にし、高さはカードの animateContentSize だけで動かす。年だけの「月ごとの合計」は高さを伸び縮みさせて出入りする。
  - 時刻: 24時間の2重の文字盤（`is24Hour = true`）。アプリの displayLarge（96sp）で数字がはみ出していたので、TimePicker の中だけ 57sp に。
  - つながったボタンは `ui/common/Toggles.kt` の `ConnectedToggleGroup`（M3 Expressive の ToggleButton と `ButtonGroupDefaults.connected*ButtonShapes`）。`Segmented` もこれを使う。曜日は `ShapeToggle`（オフは丸、オンは角の丸い四角）。material3 1.5.0 には `ToggleButtonDefaults.shapes()` と `toggleButtonColors()` が無いので、`ToggleButtonShapes`・`ToggleButtonColors` を直接作る。
  - テーマの secondary・tertiary などが未設定で M3 の既定の紫になっていた（記録が空のときの「手で足す」など）。テラコッタから作った色を設定した。
  - ポモドーロの1巡の流れ: 区切りの長さと色をバネで動かし、合計は数えるように変わる。
  - お問い合わせのメールに、端末の情報（アプリと Android の版、機種、言語）を前もって入れる。
  - ホームの「wadachi」を LOG・TRAIL と同じ見出しの大きさに。README を絵文字つきで書き直した。
- v0.1.8: 4言語と共有画像の直し（dev → main。実機未確認。spec §11 の 53〜57）:
  - 共有画像（`share/ShareImage.kt`）: 文字を測って上から順に置き、形の中の時間と見出しは幅に合わせて縮める。紙吹雪は文字と形を避ける。ストーリーは上下の隠れる部分を避ける。
  - 共有シート: 見本の枠の幅と高さをバネで動かし、画像は重ねて入れ替える。中身は `ShareSheetContent`（テストで描くため）。
  - お祝いの画面: 紙吹雪は丸のまわりだけ。時間は幅に合わせて縮む（BasicText の autoSize）。文字の色をテーマに合わせる（ダークで黒くならない）。ちょうど目標のときの文を別に。
  - 時間の書き方: ちょうどの時間は「3h」（`hmText`）。
  - 記録の追加: 時間のカードの中に日付の行。既定は暦の今日。
  - 4言語（`docs/i18n.md`）: 文字はすべて strings.xml。言語は `i18n/AppLanguage.kt`。はじめての説明は1枚目が言語、「はじめの設定」は削除。設定の「見た目」に言語。
  - 見た目のテスト（`docs/screenshots.md`）。Robolectric と Roborazzi を testImplementation に追加。
  - ソースコードの行に GitHub の公式ロゴ（`res/drawable/ic_github_mark.xml`、テーマに合わせて黒か白）。
- v0.1.9: v0.1.8 のあとの直し（dev → main。実機未確認）:
  - ウィジェットが古い値のまま残っていた: `provideGlance` で読んだ値を `provideContent` が抱えたままだったので、ウィジェットが開いているあいだに `updateAll` しても描き直されなかった。値は `snapshotFlow()` と `WidgetConfig.flow()` の流れで受け取る（計測中は1分ごと、ほかは5分ごとにも読み直す）。日付が変わる時刻に `WidgetTickReceiver` で描き直す（アプリが閉じていても）。
  - ウィジェット設定画面: 開いたときに上から順に出る、大きさを変えるとプレビューの枠がバネで動き中身が入れ替わる、「ボタンに出す科目」の開け閉めと矢印の回転。
  - デザインの HTML（`design/canvas/*.dc.html` 48個、`design/tools/sub/*.html` 6個）をユーザーの指示で削除。`canvas.json` とスクリプトは残した。
  - 記録を足す画面の「時間 TIME」を設計書 Edit.dc.html の大きさとそろえ方に。
  - 手で足した・直した記録で目標に届いたら、お祝いを出す（その記録の日で判定。お祝いした日と週は `celebrated_days`・`celebrated_weeks` に残す）。記録の画面では、目標に届いた日の見出しのボタンから、その日のお祝いをもう一度見られる。
  - お知らせ: アイコンを丸で囲まず控えめに。下のぼかしの帯（190dp）より上の 198dp に出す。
  - 設定の「開発を支援する」に Ko-fi のアイコン（ユーザーからもらった画像 `res/drawable-nodpi/kofi_icon.png`）。

- v0.1.0（最初の正式版。2026-12-20、ユーザーの指示）: 試験版 v0.1.0〜v0.1.11 を v0.1.0-0〜v0.1.0-11 に名前を変え（docs/branches.md「版の付け方」）、`versionCode` の決まりを変え、新しい版の確認をハイフン付きの試験版に対応させた。正式版のリリース文は日本語と英語（`docs/releases/v0.1.0.md`）。
- 旧 v0.1.11（いまの v0.1.0-11。実機未確認）: 起動画面の動きを Welcome にそろえる（`SplashContent`）、統計の小さなカードの入れ替え（`statTransform`）、ダイヤルの key（spec §11 の66〜68）。GitHub の Social preview 用の画像 `docs/images/social-preview.png`（設定はユーザーが手で行う）。
- v0.1.10（2026-12-20 に出した。実機未確認）:
  - その日の画面（`ui/log/DayScreen.kt`、`DayReport.kt`）と共有画像（`share/DayShareImage.kt`）。共有シートの中身は `ShareSheetBody` で、お祝いと共通。
  - 画面の動きを減らす（`ui/theme/Motion.kt` の `LocalReduceMotion`。設定は `AppSettings.reduceMotion`、null は端末に合わせる）。開いたときの動きは `rememberAppear`・`riseIn`・`popIn`。
  - 端末の戻る（`WadachiRoot` と `LogScreen` の BackHandler）、データの削除の行、FAB の色の動き、ポモドーロの数字の入れ替え（`ui/common/SwapByOrder.kt`）と2段のボタン（`ConnectedToggleGroup` の `secondary`）、ダイヤルを項目ごとに分ける。
  - 使い方の2枚目の見本を、枠の大きさに合わせて縮める（`StartDemo`）。

**起動画面（12b2d1a で push 済み）**
- 起動画面の動きを、デザイン（`design/canvas/Splash.dc.html`）の時間軸に合わせて作り直した（`ui/splash/SplashOverlay.kt`）。クッキーの回りながらのはね、轍が奥から敷かれて一瞬つぶれて戻る、全体のふくらみ、wadachi の現れ方。ビルドは通ったが、実機では未確認。

**残り（次にやること。ユーザーの指摘そのまま）**
1. 設定のスイッチ・つながったボタンなど、設計書に合っていない細かい点が見つかったら直す（実機で確認）。
2. 上の帯: 内容が状態バーの下まで流れるようになったので、状態バーのアイコンと文字が重なる。spec §5 の B1 では上にもぼかしの帯（スクロールしたときだけ出る）があるが、設計書のキャンバスには無いので、まだ付けていない。付けるかどうかをユーザーに聞く。

ここまでの4件（上下の帯・ぼかし・Trail の動き・お知らせ）は、この環境に Android SDK を入れられなかったため、push ごとに GitHub Actions の CI（テスト・lint・ビルド）で確かめた。実機ではどれも未確認。

**リリースの状態（2026-12-19 更新）**
- v0.1.0〜v0.1.9（すべてプレリリース、実機未確認）。v0.1.5 はウィジェットの作り直し、v0.1.6 は 2026-12-19 午後の直し、v0.1.7 は 2026-12-20 の直し、v0.1.8 は4言語と共有画像の直し、v0.1.9 はウィジェットの更新の直し。
- 見た目は `ScreenshotTest` で画像にして確かめられる（`docs/screenshots.md`）。言語の決まりは `docs/i18n.md`。
- main の保護（2026-12-20、ユーザーが設定）: GitHub の Ruleset「main保護」。プルリクエスト必須（承認0）、`build` のチェック必須、削除と強制 push の禁止。
- ブランチとリリースの決まりは `docs/branches.md`（必ず読む）。リリース文の書き方は `docs/releases/README.md`（外向けの、です・ます調の文章にする）。

### リリースの前に残っていること

- （済）実機で見つかった直し その2: 開始シートの広がり（FAB から広がる。競合の解消）、モード切り替えの高さの動き、計測画面の円（波・クッキー）、計測中の FAB を「開き直す」ボタンに、通知から計測画面を開く、終了ダイアログの作り直し、「記録しました」の表示。spec §11 の 34〜38。

- （済）実機で見つかった直し: ナビの形（Home の角）、タブと画面移動のアニメーション、つながったボタンの動き、ダイヤルの連続した動き、1日の目標を5分刻みに、選択肢ダイアログ（`ui/common/ChoiceDialog.kt`）。spec §11 の 31〜33。

- 実機での確認すべて（見た目、通知、ウィジェット、アラーム、共有画像、ダイヤルの手触り、FAB の広がる動き、科目のドラッグ）
- Meta 側: プライバシーポリシー URL（`https://m4sak1.me/app/wadachi/privacy`）とデータ削除の手順の入力（ユーザーが行う）
- （済）止め忘れの「時刻を直す」、FAB の広がる動き（FAB の形が計測開始シートへ広がる。`WadachiRoot` の `fabMorph`）、ダイヤルのバネ、科目のドラッグ並べ替え、ウィジェット設定の見本と科目の固定、5枚目の「追加」チップ、ダークの科目の色（spec §11 の29）、ポモドーロのセット完走率（DB 版2）、Log の時刻直し（spec §11 の28）

## メモ

- 土台のビルドは通った（`./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`、`:app:assembleRelease`）。画面はまだ「wadachi」の文字だけ。
- バージョン: AGP 9.5.3、Gradle 9.9.4、Kotlin 2.4.21、KSP 2.3.16、Hilt 2.61、Compose BOM 2026.12.00、material3 1.5.0。
  - Kotlin 2.5 は Hilt 2.61 が読めないので 2.4.21 にしている。Hilt が対応したら上げる。
  - Compose が Android API 37.1 以上を求めるので、`compileSdk` は 37.2（`release(37) { minorApiLevel = 2 }`）。
- AGP 9 は Kotlin を内蔵しているので、`kotlin-android` プラグインは入れない。
- Android SDK がない環境では、`dl.google.com` を許可して、`cmdline-tools` から `platforms;android-37.2` と `build-tools;37.0.0` を入れ、`local.properties` に `sdk.dir=` を書く（`local.properties` は commit しない）。
- release.yml が使う Secrets: `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。
- フォントは `res/font`。英数字は Google Sans Flex（可変）、日本語は LINE Seed JP で、`Typeface.CustomFallbackBuilder` で「Flex → LINE Seed JP」の順にしている（`ui/theme/Type.kt`）。独自の文字スタイルは `WadachiTheme.text.hero` などで使う。
  - ビルドは通ったが、実機・エミュレーターでの見た目はまだ確かめていない。最初に画面を載せるときに、デザインと見比べる。
  - Material Symbols Rounded は Google Fonts のリポジトリに無かったので、npm の `@material-symbols/svg-600`（registry.npmjs.org は許可されている）から SVG を取った。
  - フォントのライセンス（OFL）は `docs/licenses/`。アプリ内の「オープンソースライセンス」画面に載せるのは、その画面の実装のとき。
- アプリのアイコンは C「クッキーの轍」（spec §5.2）を実装済み（アダプティブ、モノクロ、通知の小さいアイコン。`res/drawable/ic_launcher_*.xml`）。画像で見た目は確認したが、実機のランチャーでは未確認。

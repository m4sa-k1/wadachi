# 見た目を画像で確かめる

実機がなくても、画面と共有画像を PNG にして目で確かめられる。

- テスト: `app/src/test/kotlin/me/m4sak1/wadachi/screenshot/ScreenshotTest.kt`（Robolectric の描画と Roborazzi）。
  合否は見ない。描いた PNG を `app/build/outputs/screenshots/` に置く。
- 描くもの: 共有画像（ストーリー・ポスト、3つの例）、お祝いの画面（ライト・ダーク）、共有シート、記録の追加、言語ごとの見た目。
- 手元で: `./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'`
- CI: 「見た目の画像を保存する」で artifact `screenshots` に保存する。artifact を開けない環境のために、
  「見た目の画像をログに出す」が PNG を base64 でログに出す（`SHOT-BEGIN 名前` から `SHOT-END` まで）。
  ジョブのログを取り、その間を base64 で戻すと PNG になる。
- 画面を撮るときは `createComposeRule` で描く。終わらない動き（お祝いの回転）は、テストの仕組みが止める。

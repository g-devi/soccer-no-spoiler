# ネタバレなし観戦（夫婦2人用・個人利用）

海外でプレーする日本人サッカー選手の試合予定と、日本での配信媒体だけを表示するAndroidアプリ。
結果・スコア・得点者・順位は、データにも画面にも一切存在しません。
後から配信で観る人のための「開いても絶対に安全な場所」です。

## 構成

```
週1回の調査 → data/matches.json を書き換えて push
                    ↓
        GitHub Pages（mainブランチのルートを公開）
                    ↓ 2台のPixelがここを読む
        Androidアプリ（本体リスト＋ホーム画面ウィジェット）
```

- **データ更新とアプリ更新は分離**されています。試合データは `data/matches.json` 1ファイルだけ。
  これを書き換えれば、2人のアプリとウィジェットが次回取得時に自動で最新になります。再インストール不要。
- アプリ機能を変えた時だけ、APKを作り直して2台に入れ直します。
- アプリは起動時にJSONを取得して端末内にキャッシュします。オフライン時はキャッシュ、
  それも無ければアプリ同梱の初期データ（`app/src/main/assets/matches.json`）を表示します。
- ホーム画面ウィジェットは「次の試合3件（日時・対戦・配信先）」だけを表示し、
  約30分ごとに更新されます。終わった試合は静かに消えます。タップでアプリが開きます。
- 「観た」チェックは端末ごとの保存です（2人で共有はされません）。
  キックオフを過ぎて未チェックの試合は「未視聴」タブに残ります。

## 初期セットアップ（1回だけ）

1. GitHubにリポジトリを作成し、この内容を `main` ブランチへ push する。
2. リポジトリの **Settings → Pages** で、公開元を **mainブランチ / ルート（/）** に設定する。
   これで `https://<アカウント名>.github.io/<リポジトリ名>/data/matches.json` が公開されます。
3. アプリ側のデータURLを実URLに書き換える（2か所、同じURLにする）:
   - `app/src/main/java/com/example/nospoiler/MatchData.kt` の `DATA_URL` 定数
   - `app/src/main/res/values/strings.xml` の `data_url`
   現在はプレースホルダ `https://g-devi.github.io/soccer-no-spoiler/data/matches.json` です。
4. push すると GitHub Actions（`.github/workflows/build.yml`）が自動でAPKをビルドします。
   リポジトリの **Actions** タブ → 最新の実行 → Artifacts から
   `soccer-no-spoiler-debug-apk`（`app-debug.apk`）をダウンロードします。

## Pixelへのインストール（2台とも）

1. APKファイルをPixelに送る（Googleドライブ、USB、Nearby Shareなど）。
2. ファイルを開いてインストールする。「不明なアプリのインストール」を許可するよう求められたら許可する。
   これはストア外アプリ全般への警告で、このアプリは個人利用の自作アプリです。
3. ホーム画面を長押し → ウィジェット → 「ネタバレなし観戦」→「次の試合（ネタバレなし）」を配置する。

アプリを更新する時は、新しいAPKを上書きインストールすれば「観た」チェックは保持されます。

## 週次データ更新の手順

1. 今後14日分の海外日本人選手の試合を調べる（日時JST・対戦・大会・日本人選手・配信媒体）。
2. `data/matches.json` を書き換える。
   - `generated_at`: 更新日時（ISO 8601、+09:00）
   - 各試合: `id` / `kickoff_jst` / `competition` / `home` / `away` /
     `japanese_players` / `broadcast_jp` / `broadcast_confirmed` / `note`
   - `id` は「キックオフ日時＋対戦スラッグ」で機械的に作り、同じ試合では変えない
     （「観た」チェックの紐付けに使います）。
   - `broadcast_confirmed` は、その試合の配信を個別に確認済みなら `true`、
     リーグ単位の権利からの推定なら `false`（画面に「配信未確認」と出ます）。
   - 過去の試合は、未視聴管理のため直近分だけ残し、古いものは削除してよい。
3. commit して push する。GitHub Pagesに反映されれば完了（アプリ側の作業は不要）。

## ネタバレ防止のルール（絶対条件）

- スコア・結果・得点者・順位・結果を含む見出しは、**データ自体に入れない**。
  表示で隠すのではなく、スキーマに存在させない。
- 調査の過程で結果を見てしまっても、JSONにもコミットメッセージにも書かない。
- ウィジェットと「今後の試合」タブには未来の試合しか出ない構造を維持する。
- 離脱中・登録外の選手は `note` にその旨を書く（例:「三笘薫は離脱中」）。

## 技術メモ

- Kotlin、minSdk 26 / compile・target SDK 35、Android Gradle Plugin 8.7.3、Kotlin 2.0.21
- Compose不使用（クラシックView）、サードパーティ依存なし（フレームワーク＋Kotlin標準ライブラリのみ）
- Gradle Wrapperは同梱せず、CIでは `gradle/actions/setup-gradle` でGradle 8.9を使う。
  ローカルでビルドする場合はJDK 17とGradle 8.9を用意して `gradle assembleDebug`。

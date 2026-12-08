# molino-skill

飲食店ホールスタッフのスキルチェックアプリです。店長がスタッフごと・仕事ごとの習熟度を記録し、スキルマップで一覧できます。

![スキルマップ画面](images/skill-map.png)

※ 画面のスタッフ名は架空のものです。

## デモ

| 項目 | 内容 |
| --- | --- |
| URL | https://nexora-skill.vercel.app |
| デモアカウント | メール `sato@example.com` / パスワード `password123` |
| 新規登録 | ログイン画面の「新規登録」から、誰でもアカウントを作成できます |

- デモ環境は架空の会社「Nexora」として、架空のスタッフとスキルのデータを入れています。実在の店舗のデータは含みません
- デモのデータは、ログインした全員で共有しています。個人情報は入力しないでください
- バックエンドは Render の無料プランで動いているため、しばらく使われていないと停止します。最初のアクセスで「サーバーに接続できませんでした」と表示された場合は、1〜2分待ってから開き直してください

## 要件定義

### 背景と課題

飲食店のホールでは、ドリンク、デシャップ、入口などのポジションごとに多くの仕事があります。スタッフの入れ替わりも多く、「誰がどの仕事をどこまでできるか」が社員の頭の中にしかないため、次のような困りごとがありました。

- シフトを組むときや仕事を任せるときに、任せられる人がすぐに分からない
- 新人に誰が教えればよいか、次に何を教えればよいかが分からない
- 育成の状況を社員の間で共有しにくい

### 対象ユーザー

- **主な利用者**: スタッフの育成と管理をする社員（店長など）
- 今後の予定: アルバイトスタッフが自分のスキルを閲覧できる機能

### このアプリで解決すること

- スタッフ × 仕事の習熟度を1枚の表（スキルマップ）にして、「誰が何をどこまでできるか」を一目で分かるようにする
- 仕事ごとに「できる人」を一覧し、仕事を任せる人や教える人を選びやすくする
- 入店3か月以内の新人を絞り込み、育成の状況を確認しやすくする
- スキルを1画面でまとめて登録・変更でき、記録の手間を減らす

## 主な機能

- **新規登録・ログイン・ログアウト**: Supabase Auth を使う。ログインしていない場合はログイン画面へ移動
- **スキルマップ**: スタッフ × 仕事の習熟度を一覧表示。ポジションの切り替え、新人のみの表示、スタッフごとのコメント。スマホでは、1人ずつのカード表示に切り替わる
- **注意事項**: スタッフごとのコメントを1画面にまとめて表示し、ポジションでの絞り込みと言葉での検索ができる
- **スタッフ管理**: 登録・編集・削除、名前検索、ポジションでの絞り込み、退職者の表示切り替え。入店から3か月以内のスタッフは「新人」として表示
- **スキルの一括編集**: スタッフ1人分の習熟度を1画面でまとめて登録・変更
- **仕事管理**: 登録・編集・削除、ポジションでの絞り込み。仕事ごとに「できる人」（習熟度2以上・在籍中）を一覧し、習熟度で絞り込み
- **育成のアドバイス（AI）**: スタッフ詳細のボタンから、次に教えるとよい仕事と理由を AI（Gemini）が提案する。教えられる人（習熟度3の在籍中のスタッフ）も一緒に表示する
- **入力チェック**: サーバー側で検証し、項目ごとに日本語のエラーメッセージを表示

| 習熟度 | 意味 |
| --- | --- |
| 0 | 未経験 |
| 1 | 教わった（やり方は習った。まだ一人には任せず、見守りが必要） |
| 2 | 1人でできる（言われなくても、その仕事を一人でやり切れる） |
| 3 | 教えられる（ほかの人に教えて、一人でできる状態まで育てられる） |

## 技術構成

| 領域 | 技術 |
| --- | --- |
| フロントエンド | Next.js 15（App Router）、React 19、Tailwind CSS v4、JavaScript |
| バックエンド | Java 21、Spring Boot 3.5、Spring Security（OAuth2 Resource Server）、Spring Data JPA、Flyway |
| データベース | PostgreSQL（デモ環境、Render）、H2 Database（ローカル開発）。テーブルは Flyway で管理 |
| 認証 | Supabase Auth。Spring Boot は、Supabase が ES256 で署名したトークンを公開鍵（JWKS）で確かめる |
| AI | Gemini API（Google の公式 Java SDK `google-genai`） |
| ホスティング | Vercel（フロントエンド）、Render（バックエンド、Docker） |

## 使用している外部サービス

| サービス | 用途 |
| --- | --- |
| [Vercel](https://vercel.com) | Next.js の公開。GitHub の `main` ブランチへの push で自動デプロイ |
| [Render](https://render.com) | Spring Boot の公開（Docker）と PostgreSQL（データの保存）。リージョンは米国（Oregon） |
| [Supabase](https://supabase.com) | Auth（新規登録・ログイン）。リージョンはシンガポール |
| [Gemini API](https://ai.google.dev)（Google） | 育成のアドバイス。モデルは環境変数 `AI_MODEL` で選ぶ（既定は `gemini-3.1-flash-lite`） |

## アーキテクチャ

ブラウザは、**ログインだけを Supabase Auth に直接**行い、それ以外は Next.js の `/api/*` を呼びます。Next.js の API Route（`frontend/app/api/[...path]/route.js`）は、受け取ったリクエストをそのまま Spring Boot へ転送します。Spring Boot は、Supabase が発行したトークンを公開鍵で確かめてから処理します。

```mermaid
flowchart LR
    Browser["ブラウザ"]

    subgraph Vercel["Vercel"]
        Next["Next.js<br/>画面 + /api/* の入口"]
    end

    subgraph Render["Render（米国 Oregon）"]
        Spring["Spring Boot<br/>API（Docker）"]
        PG[("PostgreSQL")]
    end

    subgraph Supabase["Supabase（シンガポール）"]
        Auth["Auth<br/>新規登録・ログイン"]
    end

    Gemini["Gemini API<br/>（Google）"]

    Browser -- "登録・ログイン" --> Auth
    Browser -- "/api/*<br/>（トークン付き）" --> Next
    Next -- "そのまま転送" --> Spring
    Spring -- "トークンの確認に使う公開鍵（JWKS）" --> Auth
    Spring -- "JDBC" --> PG
    Spring -- "育成のアドバイス" --> Gemini
```

| 環境 | 処理の流れ | データの保存先 | ログイン |
| --- | --- | --- | --- |
| デモ環境 | Next.js（Vercel）→ Spring Boot（Render） | Render の PostgreSQL | Supabase Auth |
| ローカル開発 | Next.js（localhost:3000）→ Spring Boot（localhost:8080） | H2 Database（`backend/data/`） | Supabase Auth（デモと同じプロジェクト） |

- ブラウザから Spring Boot を直接呼ばず、Next.js を通すので、画面に Spring Boot の URL を持たせずに済みます。Spring Boot には CORS（別のサイトからの呼び出しの許可）を設定していないので、ほかのサイトのページから API を呼ばれることもありません
- Spring Boot はパスワードを扱いません。登録とログインは Supabase Auth が行い、Spring Boot はトークンの署名・発行元・宛先（`authenticated`）・期限を確かめるだけです

### 育成のアドバイス（AI）の流れ

AI に送るのはポジション・入店からの期間・習熟度だけで、スタッフの名前は送りません。教える人は AI に選ばせず、データベースから選びます。

```mermaid
sequenceDiagram
    actor User as 社員（店長）
    participant Next as Next.js（Vercel）
    participant Spring as Spring Boot（Render）
    participant DB as PostgreSQL
    participant Gemini as Gemini API

    User->>Next: 「アドバイスをもらう」を押す
    Next->>Spring: POST /api/staffs/{id}/advice
    Spring->>DB: スタッフ・仕事・習熟度を取得
    DB-->>Spring: 習熟度の一覧
    Spring->>Gemini: ポジション・期間・習熟度（名前は送らない）
    Gemini-->>Spring: 次に教える仕事と理由（決めた形の JSON）
    Spring->>Spring: 候補にない仕事名を取り除く
    Spring->>DB: その仕事を教えられる人（習熟度3・在籍中）を取得
    DB-->>Spring: スタッフ名の一覧
    Spring-->>Next: 提案 + 教えられる人
    Next-->>User: アドバイスを表示
```

API キーは Render の環境変数にだけ置き、コードには書いていません。デモは架空のデータだけなので、Gemini API の無料枠を使っています（無料枠では、送った内容が Google の製品改善に使われることがあるため、実在の店舗のデータは送りません）。

Render を米国（Oregon）に置いているのは、Gemini API が送信元の地域を確認していて、Render のシンガポールからの呼び出しが `User location is not supported for the API use.`（400）で拒否されたためです（2026年12月）。DB も Spring Boot と同じリージョンに置き、DB への問い合わせごとに国をまたぐ通信が起きないようにしています。

### このリポジトリとお店で使っている環境

このリポジトリは、架空の会社のデータで動くデモ用です。スクールで学んだ Java を実際に公開して使い、controller / service / repository に分けた業務システムの構成を学ぶために作っています。

アルバイト先のお店で実際に使っている環境は、実在のスタッフのデータを扱うため、別の非公開リポジトリで管理しています。

## DB 設計

ER 図とテーブル定義は [docs/database.md](docs/database.md) にまとめています。テーブルは Flyway の SQL（`backend/src/main/resources/db/migration/`）で作り、Supabase では全テーブルで RLS を有効にしています。

## ローカルでの起動方法

### 必要なもの

- Node.js（Next.js 15 が動くバージョン）
- JDK 21
- Gradle 8.14（Gradle Wrapper は同梱していません。Gradle 8.14 は JDK 17〜24 で動かします）
- ログインに使う Supabase のプロジェクト（URL と publishable キー）

### 1. バックエンドを起動

```bash
cd backend
SUPABASE_URL=https://<プロジェクトID>.supabase.co gradle bootRun     # http://localhost:8080
```

初回起動時に、Flyway がテーブルを作り、見本のデータを入れます。データは `backend/data/` に保存されます（Git 管理外）。`SUPABASE_URL` は、ログインのトークンを確かめるのに使います（未設定だと起動しません）。

### 2. フロントエンドを起動

`frontend/.env.local` に、Supabase の URL と publishable キーを書きます（どちらも画面に埋め込む前提の公開の値です）。

```
NEXT_PUBLIC_SUPABASE_URL=https://<プロジェクトID>.supabase.co
NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
NEXT_PUBLIC_SIGNUP_ENABLED=true
```

```bash
cd frontend
npm install
npm run dev        # http://localhost:3000
```

### 3. ログイン

デモ環境と、デモと同じ Supabase のプロジェクトを使うローカル環境では、次のアカウントでログインできます。新規登録もできます。

- メール: `sato@example.com`
- パスワード: `password123`

## 環境変数

秘密情報はリポジトリに含めず、各サービスの環境変数で管理しています。

### バックエンド（Render）

| 変数名 | 必須 | 説明 |
| --- | --- | --- |
| `DATABASE_URL` | ○ | JDBC 形式の接続先。Render の PostgreSQL の内部用の URL を使う（例: `jdbc:postgresql://<ホスト名>/<DB名>`）。Spring Boot と同じリージョンに置く。未設定ならローカルの H2 |
| `DATABASE_USERNAME` | ○ | データベースのユーザー名 |
| `DATABASE_PASSWORD` | ○ | データベースのパスワード |
| `SUPABASE_URL` | ○ | Supabase のプロジェクトの URL。ここからトークン確認用の公開鍵を取る |
| `GEMINI_API_KEY` | | Gemini API のキー。未設定なら育成のアドバイスは 503 を返す |
| `AI_MODEL` | | 使うモデル（未設定なら `gemini-3.1-flash-lite`） |
| `DATABASE_POOL_SIZE` | | DB への同時接続数（未設定なら 5） |

### フロントエンド（Vercel）

| 変数名 | 必須 | 説明 |
| --- | --- | --- |
| `BACKEND_URL` | ○ | Spring Boot の URL |
| `NEXT_PUBLIC_SUPABASE_URL` | ○ | Supabase のプロジェクトの URL |
| `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` | ○ | Supabase の publishable キー（公開の値。Data API は無効なので、このキーでテーブルは読めない） |
| `NEXT_PUBLIC_APP_NAME` | | 画面に表示する会社名（未設定なら「Nexora」） |
| `NEXT_PUBLIC_SIGNUP_ENABLED` | | `true` で新規登録画面とリンクを表示 |
| `NEXT_PUBLIC_AI_ENABLED` | | `true` でスタッフ詳細に育成のアドバイスを表示 |

`NEXT_PUBLIC_` で始まる変数はビルド時に画面へ埋め込まれるため、変更したら再デプロイが必要です。

## ディレクトリ構成

```
frontend/
  app/                  各画面（login, signup, skill-map, notes, staffs, tasks）と API の入口
  components/           共通ヘッダー・UI部品・コメント（注意事項）の部品
  lib/api.js            クライアント側の API 呼び出しと表示用の定数
  lib/supabase.js       Supabase Auth（登録・ログイン・トークン）
backend/
  Dockerfile            Render で動かすためのイメージ
  src/main/java/jp/molino/skill/
    auth                ログイン中の利用者の情報（トークンから取り出す）
    staff, task, skill  機能別の controller / service / repository / entity / DTO（record）
    advice              育成のアドバイス（Gemini API の呼び出し）
    config              セキュリティ設定（トークンの確認）・初期データ
  src/main/resources/db/
    migration           Flyway のテーブル定義（V1, V2, ...）
    vendor/postgresql   PostgreSQL のときだけ動く SQL（RLS の有効化）
docs/
  database.md           DB 設計（ER 図・テーブル定義）
```

## 工夫した点

### 実際に使う人の目線で機能を考えた

私はこのレストランでアルバイトとして働いており、まず「現場でどんな能力が求められているか」を自分の経験から洗い出しました。ただ、このアプリを日常的に使うのはスタッフを育成・管理する社員の方です。アルバイトの目線だけでなく、社員の方の目線に立って「どんな情報があれば育成やシフトの判断に役立つか」を考えることを大切にしました。ここがいちばん苦労した点であり、いちばん楽しかった点でもあります。

### 社員の方と認識を合わせながら作った

自分の想像だけで作らないよう、社員の方と連絡を取り合い、必要な機能や使い方について何度もすり合わせました。

最初は「現場ではこういう能力が求められるから、この機能を入れよう」という、アルバイトの視点でしか考えられていませんでした。社員の方と意見を交換するなかで、スタッフを**管理する側**の視点が必要だと気づきました。その結果生まれたのが、スキルマップのスタッフ名の下に書き込めるコメント欄です。習熟度の数字だけでは分からない様子や伝えたいことを、社員の方が残せるようにしました。

### 作って終わりにせず、現場への導入まで進めた

完成後はホテルのレストランの支配人に向けてプレゼンを行い、現場での導入の許可をいただくところまで進めました。

### 公開リポジトリでの秘密情報の扱いを見直した

開発の途中で、公開リポジトリに初期パスワードと JWT の署名鍵が含まれていることに気づきました。秘密情報を環境変数へ移し、新規登録を制限し、安全な設定がないときはサーバーが処理を止める仕組みを入れました。反映の前には本番データのバックアップを取り、反映後に動作を確認しました。

## 今後の課題

### 導入の効果を確かめる

アプリは作って導入することがゴールではなく、スタッフの育成に役立つことが目的です。今後は実際に現場で使ってもらい、このアプリによってスタッフのスキルが本当に上がったのかを確かめていきたいと考えています。たとえば、習熟度が上がるまでの期間や「1人でできる」スタッフの人数の変化を見ることで、効果を確認できると考えています。

### 技術面の課題

- データベースを Supabase の PostgreSQL に移すことも試したが、Render から Supabase の接続プールへの接続が暗号化の前に切られるため、保留にしている（同じ Docker イメージでも自宅のネットワークからは接続できたので、Render の外向きの IP からの接続だけが切られていると考えている）
- ポジションをデータベースのテーブルで管理し、画面から追加・変更できるようにする
- 自動テストを増やす（今は、育成のアドバイス・AI のキーの確認・ログインした人の名前の取り出しの単体テストだけ）。GitHub Actions で push のたびに実行する
- Next.js を 16 に上げる（`npm audit` で、Next.js と、その中の postcss に指摘がある。直すには大きなバージョンアップが必要）
- 育成のアドバイスの使用回数に、アプリ側でも上限を設ける

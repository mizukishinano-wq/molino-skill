# DB 設計

スキルチェックアプリのデータベースの設計です。テーブルは Flyway の SQL（`backend/src/main/resources/db/migration/`）で作り、この文書はその内容をまとめたものです。テーブルを変えたときは、SQL とこの文書を一緒に直します。

| 環境 | データベース |
| --- | --- |
| デモ | Render の PostgreSQL（米国 Oregon） |
| ローカル開発 | H2 Database（PostgreSQL モード、`backend/data/molino-local`） |

## ER 図

```mermaid
erDiagram
    staffs ||--o{ skills : "持つ"
    tasks  ||--o{ skills : "評価される"

    staffs {
        BIGINT id PK
        VARCHAR(20) name
        VARCHAR(20) position
        DATE join_date
        BOOLEAN active
        VARCHAR(200) note
    }
    tasks {
        BIGINT id PK
        VARCHAR(30) name
        VARCHAR(20) position
    }
    skills {
        BIGINT id PK
        BIGINT staff_id FK
        BIGINT task_id FK
        INTEGER level
        DATE updated_on
    }
```

- スタッフと仕事は多対多の関係で、その間を `skills`（習熟度）がつなぎます。1人のスタッフ・1つの仕事につき、習熟度は1行だけです
- **習熟度0（未経験）は行を作りません。** 習熟度を0にすると、その行を削除します。そのため、表にある習熟度は1〜3だけです
- ログインする利用者は、このデータベースのテーブルではなく **Supabase Auth**（`auth` スキーマ）が管理します。アプリのテーブルとは外部キーでつないでいません

## テーブル定義

### staffs（スタッフ）

| 列 | 型 | NULL | 既定値 | 制約・説明 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 不可 | 自動採番 | 主キー |
| name | VARCHAR(20) | 不可 | | 名前（20文字以内） |
| position | VARCHAR(20) | 不可 | | メインポジション（朝食、ドリンク、フリーなど8種類） |
| join_date | DATE | 不可 | | 入店日。入店から3か月以内を「新人」として、読み出すときに計算する（保存しない） |
| active | BOOLEAN | 不可 | TRUE | 在籍中なら TRUE。退職は FALSE にして、行は消さない |
| note | VARCHAR(200) | 可 | '' | コメント（注意事項）。200文字以内 |

### tasks（仕事）

| 列 | 型 | NULL | 既定値 | 制約・説明 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 不可 | 自動採番 | 主キー |
| name | VARCHAR(30) | 不可 | | 仕事名（30文字以内） |
| position | VARCHAR(20) | 不可 | | その仕事のポジション |

- 一意制約 `uq_tasks_name_position (name, position)`: 同じポジションに同じ名前の仕事は1つだけ

### skills（習熟度）

| 列 | 型 | NULL | 既定値 | 制約・説明 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 不可 | 自動採番 | 主キー |
| staff_id | BIGINT | 不可 | | 外部キー → `staffs.id` |
| task_id | BIGINT | 不可 | | 外部キー → `tasks.id` |
| level | INTEGER | 不可 | | 習熟度。1 = 教わった、2 = 1人でできる、3 = 教えられる |
| updated_on | DATE | 不可 | | 習熟度が最後に変わった日。値が変わったときだけ更新する |

- 一意制約 `uq_skills_staff_task (staff_id, task_id)`: 1人・1つの仕事につき1行
- チェック制約 `ck_skills_level`: `level` は1〜3
- 索引 `ix_skills_task_id (task_id)`: 仕事ごとに「できる人」「教えられる人」を探すときに使う。スタッフごとの検索は、一意制約の索引（`staff_id` が先頭）で足りる
- 外部キーに `ON DELETE CASCADE` は付けていません。スタッフや仕事を消すときは、アプリが先にその習熟度を消してから本体を消します。消し忘れがあれば、DB がエラーにして止めます

## 業務ルールとの対応

| ルール | どこで守っているか |
| --- | --- |
| 習熟度は 0〜3 | 1〜3 は DB のチェック制約。0 は「行がない」で表す |
| 「できる人」は習熟度2以上かつ在籍中 | アプリ（`skills.level >= 2` かつ `staffs.active`） |
| 新人は入店から3か月以内（当日を含む） | アプリが `join_date` から計算する |
| 退職は消さずに残す | `staffs.active = FALSE`。物理削除するときは、そのスタッフの習熟度も一緒に消す |

## セキュリティ

- DB に接続できるのは Spring Boot だけです。画面（ブラウザ）は DB に直接つながらず、必ず Spring Boot の API を通ります
- PostgreSQL のときは、**全テーブルで RLS（行ごとのアクセス制御）を有効**にし、許可のルール（ポリシー）は作っていません。Supabase のように、テーブルを外から読み書きできる API（Data API）を持つサービスに DB を移しても、そこからは何も読めないようにするためです（Supabase への移行を試したときに入れ、今の Render の PostgreSQL でもそのまま有効にしています）
- RLS は、Flyway の `afterMigrate` の SQL（`db/vendor/postgresql/afterMigrate.sql`）で、起動のたびに全テーブルに設定します。テーブルを増やしたときも自動で対象になります
- Spring Boot はテーブルの持ち主として接続するので、RLS の影響を受けません

## 変更の履歴（Flyway）

| バージョン | ファイル | 内容 |
| --- | --- | --- |
| V1 | `V1__create_tables.sql` | users・staffs・tasks・skills を作成。外部キー・習熟度の制約・索引を追加 |
| V2 | `V2__drop_users.sql` | ログインを Supabase Auth に移したので、users を削除 |
| V3 | `V3__AddSampleNotes.java` | デモの見本のスタッフに、コメント（注意事項）の見本を足す。コメントが空の人だけに入れる。文章は `SampleNotes` で管理するため、SQL ではなく Java で書いている |

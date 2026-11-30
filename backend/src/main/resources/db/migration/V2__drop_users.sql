-- ログインを Supabase Auth に移したので、このアプリが持っていた利用者のテーブルは使わなくなった。
-- 利用者とパスワードは Supabase（auth スキーマ）が管理する。
DROP TABLE users;

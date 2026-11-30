"use client";

import Link from "next/link";
import { useState } from "react";
import { SIGNUP_ENABLED } from "../../lib/api";
import { authErrorText, NOT_CONFIGURED, supabase } from "../../lib/supabase";

const MAX_NAME_LENGTH = 20;
const MAX_EMAIL_LENGTH = 255;
const MIN_PASSWORD_LENGTH = 8; // Supabase の Auth の設定（Minimum password length）も同じ値にしておく
const MAX_PASSWORD_BYTES = 72; // Supabase はパスワードを bcrypt で保存し、bcrypt は先頭72バイトまでしか使わないため

// 以前 Java で行っていた登録時のチェックと同じ内容。登録は Supabase に直接送るので、画面で先に確かめる
function validate({ name, email, password, passwordConfirm }) {
  const errors = {};
  if (!name.trim()) errors.name = "名前を入力してください";
  else if (name.trim().length > MAX_NAME_LENGTH) errors.name = "名前は" + MAX_NAME_LENGTH + "文字以内で入力してください";
  if (!email) errors.email = "メールアドレスを入力してください";
  else if (email.length > MAX_EMAIL_LENGTH || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) errors.email = "メールアドレスの形式が正しくありません";
  if (password.length < MIN_PASSWORD_LENGTH) errors.password = "パスワードは" + MIN_PASSWORD_LENGTH + "文字以上で入力してください";
  else if (new TextEncoder().encode(password).length > MAX_PASSWORD_BYTES) errors.password = "パスワードが長すぎます";
  if (password !== passwordConfirm) errors.passwordConfirm = "パスワードが一致しません";
  return errors;
}

export default function SignupPage() {
  return SIGNUP_ENABLED ? <SignupForm /> : <SignupClosed />;
}

function SignupClosed() {
  return (
    <main className="grid min-h-screen place-items-center p-6">
      <section className="w-full max-w-md rounded-2xl bg-white p-8">
        <h1 className="text-2xl font-bold">新規登録は停止しています</h1>
        <p className="mt-2 text-sm text-stone-500">アカウントが必要な場合は、管理者に連絡してください。</p>
        <p className="mt-6 text-center text-sm text-green-800">
          <Link href="/login">ログイン画面へ戻る</Link>
        </p>
      </section>
    </main>
  );
}

function SignupForm() {
  const [form, setForm] = useState({ name: "", email: "", password: "", passwordConfirm: "" });
  const [fields, setFields] = useState({});
  const [sending, setSending] = useState(false);

  function set(key, value) {
    setForm({ ...form, [key]: value });
  }

  async function submit(event) {
    event.preventDefault();
    const email = form.email.trim().toLowerCase();
    const errors = validate({ ...form, email });
    setFields(errors);
    if (Object.keys(errors).length) return;
    if (!supabase) {
      setFields({ form: NOT_CONFIGURED });
      return;
    }
    // 登録は Supabase Auth が行う。名前は Supabase の利用者情報（user_metadata）に入れ、Spring Boot はトークンから読む
    setSending(true);
    const { data, error } = await supabase.auth.signUp({
      email,
      password: form.password,
      options: { data: { name: form.name.trim() } },
    });
    if (error) {
      setFields({ form: authErrorText(error) });
      setSending(false);
      return;
    }
    if (!data.session) {
      // Supabase の設定でメールの確認が必要なときは、確認が終わるまでログインできない
      setFields({ form: "確認のメールを送りました。メールのリンクを開いてから、ログインしてください" });
      setSending(false);
      return;
    }
    window.location.href = "/skill-map";
  }

  return (
    <main className="grid min-h-screen place-items-center p-6">
      {/* ブラウザ自身のチェック（吹き出し）ではなく、アプリの日本語のチェックで全項目をまとめて表示する */}
      <form onSubmit={submit} noValidate className="w-full max-w-md rounded-2xl bg-white p-8">
        <h1 className="text-2xl font-bold">社員アカウントを作成</h1>
        <p className="mt-1 text-sm text-stone-500">社員用のアカウントを作成します</p>
        {fields.form && <p className="mt-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{fields.form}</p>}
        <Field label="名前" name="name" hint="20文字以内" autoComplete="name" error={fields.name} value={form.name} onChange={(value) => set("name", value)} />
        <Field
          label="メールアドレス"
          name="email"
          type="email"
          autoComplete="username"
          error={fields.email}
          value={form.email}
          onChange={(value) => set("email", value)}
        />
        <Field
          label="パスワード"
          name="password"
          type="password"
          hint="8文字以上"
          autoComplete="new-password"
          error={fields.password}
          value={form.password}
          onChange={(value) => set("password", value)}
        />
        <Field
          label="パスワード（確認）"
          name="passwordConfirm"
          type="password"
          autoComplete="new-password"
          error={fields.passwordConfirm}
          value={form.passwordConfirm}
          onChange={(value) => set("passwordConfirm", value)}
        />
        <button type="submit" disabled={sending} className="mt-6 w-full rounded-md bg-[#1f6b4a] py-3 text-white disabled:opacity-60">
          {sending ? "登録しています..." : "登録する"}
        </button>
        <p className="mt-4 text-center text-sm text-green-800">
          <Link href="/login">アカウントをお持ちの方はログイン</Link>
        </p>
      </form>
    </main>
  );
}

function Field({ label, name, hint, error, value, onChange, type = "text", autoComplete }) {
  return (
    <label className="mt-4 block text-sm">
      {label} <span className="text-red-700">必須</span>
      <input
        name={name}
        type={type}
        autoComplete={autoComplete}
        className={"mt-1 w-full rounded border px-3 py-2 " + (error ? "border-red-400" : "")}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
      {hint && <span className="mt-1 block text-xs text-stone-500">{hint}</span>}
      {error && <span className="mt-1 block text-xs text-red-700">{error}</span>}
    </label>
  );
}

"use client";

import Link from "next/link";
import { useState } from "react";
import { SIGNUP_ENABLED } from "../../lib/api";
import { authErrorText, NOT_CONFIGURED, supabase } from "../../lib/supabase";

export default function LoginPage() {
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setMessage("");
    const form = new FormData(event.currentTarget);
    const email = String(form.get("email") || "")
      .trim()
      .toLowerCase();
    const password = String(form.get("password") || "");
    if (!email || !password) {
      setMessage("メールアドレスとパスワードを入力してください");
      return;
    }
    if (!supabase) {
      setMessage(NOT_CONFIGURED);
      return;
    }
    // パスワードの確認は Supabase Auth が行う。成功すると supabase-js がトークンをブラウザに保存する
    setSending(true);
    const { error } = await supabase.auth.signInWithPassword({ email, password });
    if (error) {
      setMessage(authErrorText(error));
      setSending(false);
      return;
    }
    window.location.href = "/skill-map";
  }

  return (
    <main className="grid min-h-screen place-items-center p-6">
      <form onSubmit={submit} className="w-full max-w-md rounded-2xl bg-white p-8">
        <h1 className="text-2xl font-bold">ログイン</h1>
        <p className="mt-1 text-sm text-stone-500">社員用のログインです</p>
        {message && <p className="mt-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{message}</p>}
        <label className="mt-6 block text-sm">
          メールアドレス
          <input
            name="email"
            type="email"
            autoComplete="username"
            autoCapitalize="none"
            autoCorrect="off"
            spellCheck={false}
            className="mt-1 w-full rounded border px-3 py-2"
          />
        </label>
        <label className="mt-4 block text-sm">
          パスワード
          <input name="password" type="password" autoComplete="current-password" className="mt-1 w-full rounded border px-3 py-2" />
        </label>
        <button type="submit" disabled={sending} className="mt-6 w-full rounded-md bg-[#1f6b4a] py-3 text-white disabled:opacity-60">
          {sending ? "ログインしています..." : "ログイン"}
        </button>
        {SIGNUP_ENABLED && (
          <p className="mt-4 text-center text-sm text-green-800">
            <Link href="/signup">アカウントをお持ちでない方は新規登録</Link>
          </p>
        )}
      </form>
    </main>
  );
}

import { createClient } from "@supabase/supabase-js";

// ログインは Supabase Auth を画面から直接呼ぶ。URL と publishable キーは画面に埋め込む前提の公開の値
// （DB のテーブルは Supabase の Data API を切ってあるので、このキーでは読み書きできない）。
// どちらもビルド時に埋め込まれるため、変えたら再デプロイが必要
const url = process.env.NEXT_PUBLIC_SUPABASE_URL;
const publishableKey = process.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY;

export const supabase = url && publishableKey ? createClient(url, publishableKey) : null;

export const NOT_CONFIGURED = "ログインの設定がされていません（NEXT_PUBLIC_SUPABASE_URL と NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY）";

// 今のログインのアクセストークン。期限が近ければ supabase-js が自動で更新したものを返す
export async function accessToken() {
  if (!supabase) return null;
  const { data } = await supabase.auth.getSession();
  return data.session?.access_token ?? null;
}

// Supabase Auth のエラーは英語なので、画面に出すときは日本語にする（code は supabase-js が付ける種類の名前）
const AUTH_MESSAGES = {
  invalid_credentials: "メールアドレスまたはパスワードが正しくありません",
  email_not_confirmed: "メールアドレスの確認が終わっていません。届いたメールのリンクを開いてください",
  user_already_exists: "このメールアドレスはすでに登録されています",
  email_exists: "このメールアドレスはすでに登録されています",
  email_address_invalid: "メールアドレスの形式が正しくありません",
  weak_password: "パスワードが短すぎるか、簡単すぎます",
  signup_disabled: "新規登録は停止しています",
  over_request_rate_limit: "試行が多すぎます。しばらくしてからやり直してください",
  over_email_send_rate_limit: "試行が多すぎます。しばらくしてからやり直してください",
};

export function authErrorText(error) {
  if (error?.code && AUTH_MESSAGES[error.code]) return AUTH_MESSAGES[error.code];
  if (error?.status === 429) return AUTH_MESSAGES.over_request_rate_limit;
  if (error?.name === "AuthRetryableFetchError" || error?.message === "Failed to fetch") {
    return "接続できませんでした。しばらくしてからやり直してください。";
  }
  return "ログインの処理に失敗しました。しばらくしてからやり直してください";
}

import { accessToken, supabase } from "./supabase";

// デモ環境では架空の会社名を表示するため、環境変数で切り替える（ビルド時に埋め込まれる）
export const APP_NAME = process.env.NEXT_PUBLIC_APP_NAME || "Nexora";
export const SIGNUP_ENABLED = process.env.NEXT_PUBLIC_SIGNUP_ENABLED === "true";
// 育成のアドバイス（AI）は API キーを設定した環境でだけ使えるため、表示も環境変数で切り替える
export const AI_ENABLED = process.env.NEXT_PUBLIC_AI_ENABLED === "true";

export const POSITIONS = ["朝食", "ドリンク", "フリー", "デシャップ", "入口", "8階", "ディナー", "営業外"];
export const NOTE_MAX_LENGTH = 200; // サーバー側（Java の StaffService）の上限と同じ
export const LEVELS = ["未経験", "教わった", "1人でできる", "教えられる"];
export const LEVEL_MEANINGS = [
  "",
  "やり方は習った。まだ一人には任せず、見守りが必要。",
  "言われなくても、その仕事を一人でやり切れる。",
  "ほかの人に教えて、一人でできる状態まで育てられる。",
];

export function levelClass(level) {
  if (level === 3) return "bg-[#124b3a] text-white";
  if (level === 2) return "bg-[#1e4e8c] text-white";
  if (level === 1) return "bg-[#8f3d32] text-white";
  return "border border-stone-200 text-stone-400";
}

export function formatJapaneseDate(iso) {
  if (!iso) return "";
  const [year, month, day] = iso.split("-");
  return Number(year) + "年" + Number(month) + "月" + Number(day) + "日";
}

export function formatJoin(iso) {
  if (!iso) return "";
  const [year, month] = iso.split("-");
  return year + "年" + Number(month) + "月入店";
}

export async function api(path, options = {}) {
  const headers = { ...(options.headers || {}) };
  if (options.body) headers["Content-Type"] = "application/json";
  // Supabase Auth のアクセストークンを付けて呼ぶ。Spring Boot がその署名を確かめる
  const token = await accessToken();
  if (token) headers.Authorization = "Bearer " + token;
  // 画面は必ず同じサイトの /api/* を呼ぶ（Next.js の route.js が Spring Boot へ転送する）
  const response = await fetch(path, {
    ...options,
    headers,
  });
  const data = await response.json().catch(() => ({}));
  if (response.status === 401) {
    // トークンが無効（期限切れや取り消し）なので、ログイン状態を消してログイン画面へ
    await supabase?.auth.signOut();
    window.location.href = "/login";
  }
  if (!response.ok) {
    const error = new Error(data.message || "エラーが発生しました");
    error.fields = data.fields || {};
    throw error;
  }
  return data;
}

// コメントだけを変えるときも、更新 API はスタッフの全項目を受け取るので、ほかの項目は今の値をそのまま送る
export function saveStaffNote(staff, note) {
  return api("/api/staffs/" + staff.id, {
    method: "PUT",
    body: JSON.stringify({
      name: staff.name,
      position: staff.position,
      joinDate: staff.joinDate,
      status: staff.status,
      note,
    }),
  });
}

// 通信そのものに失敗したとき（サーバーが止まっている、電波がないなど）、ブラウザは英語のメッセージを返すので日本語に置き換える
export function errorText(error) {
  const message = error?.message || "";
  if (message === "Failed to fetch" || message === "Load failed") return "接続できませんでした。しばらくしてからページを開き直してください。";
  return message || "エラーが発生しました";
}

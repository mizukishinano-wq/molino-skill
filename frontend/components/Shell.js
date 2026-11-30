"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { api, APP_NAME } from "../lib/api";
import { accessToken, supabase } from "../lib/supabase";

const LINKS = [
  ["/skill-map", "スキルマップ"],
  ["/notes", "注意事項"],
  ["/staffs", "スタッフ一覧"],
  ["/tasks", "仕事一覧"],
];

export default function Shell({ children }) {
  const path = usePathname();
  const publicPage = path === "/login" || path === "/signup";
  const [me, setMe] = useState(null);

  useEffect(() => {
    if (publicPage) return;
    // ログインしていなければ、API を呼ぶ前にログイン画面へ。ログイン中なら Spring Boot に名前を聞く（トークンの確認も兼ねる）
    accessToken()
      .then((token) => {
        if (!token) throw new Error("not logged in");
        return api("/api/auth/me");
      })
      .then(setMe)
      .catch(() => {
        window.location.href = "/login";
      });
  }, [publicPage, path]);

  if (publicPage) return children;
  if (!me) return <main className="p-8 text-stone-500">読み込み中...</main>;

  return (
    <div className="min-h-screen">
      <header className="border-b border-stone-200 bg-white">
        <div className="flex items-center justify-between gap-3 px-4 py-3 md:grid md:grid-cols-[1fr_auto_1fr] md:px-8">
          <div className="flex items-center gap-2 font-bold">
            <span className="grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-[#e5f5ec] text-[#1f6b4a]">
              <svg width="16" height="16" viewBox="0 0 16 16" fill="none" aria-hidden="true">
                <path d="M4 2.5v7.2a2.2 2.2 0 1 0 1.4 2.05V2.5H4Zm6.6 0v7.2a2.2 2.2 0 1 0 1.4 2.05V2.5h-1.4Z" fill="currentColor" />
              </svg>
            </span>
            {APP_NAME}
          </div>
          <nav className="hidden gap-8 text-sm md:flex">
            {LINKS.map(([href, label]) => (
              <Link key={href} href={href} className={path.startsWith(href) ? "underline decoration-2 underline-offset-8" : "text-stone-500"}>
                {label}
              </Link>
            ))}
          </nav>
          <div className="text-sm md:justify-self-end">
            <span className="mr-3">{me.name}</span>
            <button
              className="text-[#1f6b4a]"
              onClick={async () => {
                await supabase?.auth.signOut();
                window.location.href = "/login";
              }}
            >
              ログアウト
            </button>
          </div>
        </div>
        <nav className="flex gap-5 overflow-x-auto px-4 pb-3 text-sm md:hidden">
          {LINKS.map(([href, label]) => (
            <Link key={href} href={href} className={"shrink-0 " + (path.startsWith(href) ? "underline decoration-2 underline-offset-8" : "text-stone-500")}>
              {label}
            </Link>
          ))}
        </nav>
      </header>
      <main className="mx-auto max-w-6xl p-4 md:p-8">{children}</main>
    </div>
  );
}

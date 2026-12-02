package jp.molino.skill.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * デモの見本のスタッフに入れるコメント（注意事項）。名前 → コメント。
 * 初期データ（DataSeeder）と、既存の DB に足す Flyway の V3（db.migration.V3__AddSampleNotes）の両方から使う。
 * 内容は DataSeeder の見本の習熟度と食い違わないようにする。改行で区切ると、画面では箇条書きになる。
 */
public final class SampleNotes {
    public static final Map<String, String> NOTES = notes();

    private SampleNotes() {
    }

    private static Map<String, String> notes() {
        Map<String, String> notes = new LinkedHashMap<>();
        notes.put("佐藤美咲", """
                ドリンクは全般を任せられる
                新人に生ビールの注ぎ方を教えてもらっている
                カクテルは提供までの時間を短くするのが次の目標""");
        notes.put("田中健太", """
                生ビールとサワーは教えられるレベル
                カクテルはレシピを見ながら1人で対応できる
                ピーク時の声かけが上手""");
        notes.put("鈴木彩", """
                オーダー取りは1人でできる
                ドリンクのサワーとマシン飲料は教えられる
                2卓から同時に呼ばれたときの優先順位を練習中""");
        notes.put("高橋悠斗", """
                アレルギー・皿チェックを1人で対応できる
                次はデシャップの指示出しを教える予定""");
        notes.put("山本蓮", """
                入口の予約受付の電話対応を練習中
                生ビールはまだ先輩の見守りが必要""");
        notes.put("伊藤葵", """
                生ビール・サワー・マシン飲料は1人でできるようになった
                次はカクテルを教える""");
        notes.put("中村結衣", """
                8階の少人数での回し方を覚えている途中
                マシン飲料は教わった段階""");
        notes.put("小林翔", """
                生ビールとバッシングは教わった段階
                まずはオーダー取りを先輩と一緒に""");
        notes.put("渡辺修", "入口の仕事を長く担当していた（退職済み）");
        return Map.copyOf(notes);
    }
}

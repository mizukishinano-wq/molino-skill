package jp.molino.skill.advice;

import java.util.List;
import java.util.Map;

/**
 * AI に返させる回答の形（構造化出力）。
 * AI には jsonSchema で作った JSON スキーマを渡し、この形の JSON だけを返させる。形を変えるときは record と jsonSchema を一緒に直す。
 */
public record AiAdvice(String overview, List<Suggestion> suggestions) {

    public record Suggestion(String taskName, String reason) {
    }

    /**
     * 回答の形の指定。仕事名は enum で候補の名前だけに限る。
     * 限らないと、軽いモデルほど「カクテル」を「カクテル作り」のように言い換え、候補と一致しなくなる。
     */
    static Map<String, Object> jsonSchema(List<String> candidateTaskNames) {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "overview", Map.of(
                                "type", "string",
                                "description", "育成の方針の要約。1〜2文"),
                        "suggestions", Map.of(
                                "type", "array",
                                "description", "次に教えるとよい仕事。優先度の高い順に最大3件",
                                "maxItems", AdviceService.MAX_SUGGESTIONS,
                                "items", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "taskName", Map.of(
                                                        "type", "string",
                                                        "enum", List.copyOf(candidateTaskNames),
                                                        "description", "候補の一覧にある仕事名をそのまま書く"),
                                                "reason", Map.of(
                                                        "type", "string",
                                                        "description", "その仕事を次に教えるとよい理由。60文字程度")),
                                        "required", List.of("taskName", "reason")))),
                "required", List.of("overview", "suggestions"));
    }
}

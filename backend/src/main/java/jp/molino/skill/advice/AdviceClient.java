package jp.molino.skill.advice;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import com.google.genai.Client;
import com.google.genai.errors.ClientException;
import com.google.genai.errors.GenAiIOException;
import com.google.genai.errors.ServerException;
import com.google.genai.types.Content;
import com.google.genai.types.FinishReason;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.Part;
import com.google.genai.types.ThinkingConfig;
import com.google.genai.types.ThinkingLevel;
import jp.molino.skill.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Gemini API を呼ぶ部分。API キーは環境変数 GEMINI_API_KEY から読み、コードには書かない。
 * キーがない環境（ローカルやお店向け）では、呼ばれたときに 503 を返す。
 */
@Component
public class AdviceClient {
    private static final Logger log = LoggerFactory.getLogger(AdviceClient.class);
    // 画面側の転送（Vercel）は最大60秒しか待たないため、それより短くする
    private static final int TIMEOUT_MILLIS = 50_000;
    private static final int MAX_OUTPUT_TOKENS = 8000;
    private static final String NOT_CONFIGURED = "AI の設定がされていないため、アドバイスを作れません";
    private static final String BAD_KEY_FORMAT = "AI の API キーの形式が正しくありません。設定を確認してください";
    private static final String UNAVAILABLE = "AI に接続できませんでした。しばらくしてからやり直してください";

    private final Client client;
    private final String model;
    private final String configProblem;
    private final ObjectMapper objectMapper;

    public AdviceClient(@Value("${app.ai.api-key:}") String apiKey, @Value("${app.ai.model}") String model, ObjectMapper objectMapper) {
        this.model = model;
        this.objectMapper = objectMapper;
        this.configProblem = problemOf(apiKey);
        this.client = configProblem == null
                ? Client.builder().apiKey(apiKey).httpOptions(HttpOptions.builder().timeout(TIMEOUT_MILLIS).build()).build()
                : null;
    }

    /**
     * キーの設定の問題を、呼び出したときに分かりやすい文で返せるよう、起動時に1度だけ調べる。
     * キーは HTTP ヘッダーに入るため、ASCII 以外や空白があると、送る前にライブラリの中で想定外のエラー（500）になる。
     * 以前、Render にキーの代わりに日本語の説明文を貼ってしまい、500 になったことがある。
     */
    static String problemOf(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return NOT_CONFIGURED;
        }
        boolean printableAscii = apiKey.chars().allMatch(c -> c > 0x20 && c < 0x7f);
        return printableAscii ? null : BAD_KEY_FORMAT;
    }

    public AiAdvice ask(String systemPrompt, String userPrompt, Map<String, Object> responseSchema) {
        if (client == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, configProblem);
        }
        GenerateContentConfig config = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(systemPrompt)))
                .responseMimeType("application/json")
                .responseJsonSchema(responseSchema)
                .maxOutputTokens(MAX_OUTPUT_TOKENS)
                // 仕事を選ぶ程度の判断なので、考える量は少なめにして応答を速くする
                .thinkingConfig(ThinkingConfig.builder().thinkingLevel(ThinkingLevel.Known.LOW))
                .build();
        try {
            GenerateContentResponse response = client.models.generateContent(model, userPrompt, config);
            response.usageMetadata().ifPresent(usage -> log.info("AI advice: model={}, input_tokens={}, output_tokens={}",
                    model, usage.promptTokenCount().orElse(0), usage.candidatesTokenCount().orElse(0)));
            return parse(response);
        } catch (ClientException exception) {
            // 429 は無料枠の回数制限。それ以外の 4xx（キーが無効、モデル名の誤りなど）は内容をログにだけ残す
            log.warn("AI request rejected: code={}, message={}", exception.code(), exception.message());
            if (exception.code() == 429) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI が混み合っています。しばらくしてからやり直してください");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, UNAVAILABLE);
        } catch (ServerException | GenAiIOException exception) {
            log.warn("AI request failed: {}", exception.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, UNAVAILABLE);
        } catch (ApiException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            // ライブラリの想定外のエラーも、画面には統一の形のエラー（502）で返す。詳しい内容はログにだけ残す
            log.error("Unexpected AI client error", exception);
            throw new ApiException(HttpStatus.BAD_GATEWAY, UNAVAILABLE);
        }
    }

    private AiAdvice parse(GenerateContentResponse response) {
        FinishReason reason = response.finishReason();
        boolean finished = reason == null || reason.knownEnum() == FinishReason.Known.STOP;
        String text = response.text();
        if (!finished || text == null || text.isBlank()) {
            log.warn("AI returned no usable answer: finishReason={}", reason);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI が回答できませんでした。時間をおいてやり直してください");
        }
        try {
            return objectMapper.readValue(text, AiAdvice.class);
        } catch (JsonProcessingException exception) {
            log.warn("AI answer was not the expected JSON: {}", exception.getOriginalMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI の回答を読み取れませんでした");
        }
    }
}

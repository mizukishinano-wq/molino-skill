package jp.molino.skill.advice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import jp.molino.skill.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AdviceClientTest {

    @Test
    void キーが未設定なら_AI_を呼ばずに_503_を返す() {
        AdviceClient client = new AdviceClient("", "gemini-test", new ObjectMapper());

        assertThatThrownBy(() -> client.ask("system", "user", AiAdvice.jsonSchema(List.of("生ビール"))))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(error.getMessage()).contains("設定がされていない");
                });
    }

    @Test
    void キーに日本語や空白が入っていたら_形式の誤りとして_503_を返す() {
        AdviceClient client = new AdviceClient("ここに API キーを貼る", "gemini-test", new ObjectMapper());

        assertThatThrownBy(() -> client.ask("system", "user", AiAdvice.jsonSchema(List.of("生ビール"))))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(error.getMessage()).contains("形式が正しくありません");
                });
    }

    @Test
    void キーの形式の確認() {
        assertThat(AdviceClient.problemOf(null)).isNotNull();
        assertThat(AdviceClient.problemOf("   ")).isNotNull();
        assertThat(AdviceClient.problemOf("abc def")).isNotNull();
        assertThat(AdviceClient.problemOf("abc\n")).isNotNull();
        assertThat(AdviceClient.problemOf("AIzaSyExampleKey_123-abc")).isNull();
    }
}

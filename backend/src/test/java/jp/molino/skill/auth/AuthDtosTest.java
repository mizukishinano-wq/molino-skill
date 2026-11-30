package jp.molino.skill.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import jp.molino.skill.auth.AuthDtos.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class AuthDtosTest {

    private static Jwt token(Map<String, Object> claims) {
        Jwt.Builder builder = Jwt.withTokenValue("test").header("alg", "ES256")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60));
        claims.forEach(builder::claim);
        return builder.build();
    }

    @Test
    void 登録時の名前があればそれを使う() {
        UserResponse user = UserResponse.from(token(Map.of(
                "email", "sato@example.com",
                "user_metadata", Map.of("name", " 佐藤店長 "))));

        assertThat(user.name()).isEqualTo("佐藤店長");
        assertThat(user.email()).isEqualTo("sato@example.com");
    }

    @Test
    void 名前がなければメールの前半を使う() {
        assertThat(UserResponse.from(token(Map.of("email", "sato@example.com"))).name()).isEqualTo("sato");
        assertThat(UserResponse.from(token(Map.of("email", "sato@example.com", "user_metadata", Map.of()))).name()).isEqualTo("sato");
    }

    @Test
    void メールもなければ_利用者_と表示する() {
        assertThat(UserResponse.from(token(Map.of("sub", "x"))).name()).isEqualTo("利用者");
    }
}

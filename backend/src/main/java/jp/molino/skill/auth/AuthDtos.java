package jp.molino.skill.auth;

import java.util.Map;
import org.springframework.security.oauth2.jwt.Jwt;

/** 認証の API でやり取りする値。登録とログインは画面から Supabase Auth を直接呼ぶので、ここにはない。 */
public final class AuthDtos {
    private AuthDtos() {
    }

    public record UserResponse(String name, String email) {

        /** Supabase のトークンから、画面に表示する名前とメールを取り出す。名前は登録時に user_metadata.name に入れている。 */
        public static UserResponse from(Jwt jwt) {
            String email = jwt.getClaimAsString("email");
            Object metadata = jwt.getClaims().get("user_metadata");
            Object name = metadata instanceof Map<?, ?> values ? values.get("name") : null;
            if (name instanceof String text && !text.isBlank()) {
                return new UserResponse(text.trim(), email);
            }
            // 名前がない（ダッシュボードから作ったアカウントなど）ときは、メールの @ より前を表示する
            String fallback = email == null ? "利用者" : email.substring(0, Math.max(email.indexOf('@'), 0));
            return new UserResponse(fallback.isBlank() ? "利用者" : fallback, email);
        }
    }
}

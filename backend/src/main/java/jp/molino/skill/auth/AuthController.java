package jp.molino.skill.auth;

import jp.molino.skill.auth.AuthDtos.UserResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** ログイン中の利用者。トークンの確認は SecurityConfig で済んでいるので、ここでは中身を取り出すだけ。 */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(jwt);
    }
}

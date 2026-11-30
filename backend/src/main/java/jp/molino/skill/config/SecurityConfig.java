package jp.molino.skill.config;

import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * ログインは Supabase Auth が行う。画面は Supabase から受け取ったアクセストークンを Authorization ヘッダーで送り、
 * Spring はそのトークンが本物かを Supabase の公開鍵（JWKS）で確かめるだけにする（パスワードはこのアプリで扱わない）。
 */
@Configuration
public class SecurityConfig {
    // ログインした利用者のトークンだけを受け付ける（Supabase の匿名用のトークンは role が anon になる）
    private static final String AUTHENTICATED = "authenticated";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, exception) -> {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"ログインしてください\",\"fields\":{}}");
        };
        // トークンは Cookie ではなく Authorization ヘッダーで送るため、CSRF 対策は不要でセッションも使わない
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> { })
                        .authenticationEntryPoint(unauthorized))
                .exceptionHandling(handler -> handler.authenticationEntryPoint(unauthorized))
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.supabase.url:}") String supabaseUrl) {
        String base = supabaseUrl.trim().replaceAll("/+$", "");
        if (!base.startsWith("https://")) {
            throw new IllegalStateException("環境変数 SUPABASE_URL に Supabase のプロジェクトの URL（https://…supabase.co）を設定してください");
        }
        String issuer = base + "/auth/v1";
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/.well-known/jwks.json")
                .jwsAlgorithm(SignatureAlgorithm.ES256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                // 期限切れ・発行元（このプロジェクトの Supabase Auth か）を確かめる
                JwtValidators.createDefaultWithIssuer(issuer),
                audienceIsAuthenticated(),
                new JwtClaimValidator<String>("role", AUTHENTICATED::equals)));
        return decoder;
    }

    private static OAuth2TokenValidator<Jwt> audienceIsAuthenticated() {
        return new JwtClaimValidator<Object>(JwtClaimNames.AUD, audience ->
                audience instanceof Collection<?> values ? values.contains(AUTHENTICATED) : AUTHENTICATED.equals(audience));
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of(
                "http://localhost:*",
                "http://127.0.0.1:*",
                "http://10.*:*",
                "http://192.168.*:*",
                "http://172.*:*",
                "https://*.trycloudflare.com"));
        configuration.addAllowedHeader("*");
        configuration.addAllowedMethod("*");
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}

package jp.molino.skill.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RestExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handle(ApiException exception) {
        return body(exception.getStatus(), exception.getMessage(), exception.getFields());
    }

    // 本文が JSON として読めない、または DTO の型に変換できないとき（例: 文字列の項目に配列が送られた）。
    // Spring 標準の英語の形式ではなく、ほかのエラーと同じ { message, fields } の形で返す
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException exception) {
        return body(HttpStatus.BAD_REQUEST, "入力内容を確認してください", Map.of());
    }

    // 上のどれにも当たらない例外。Spring の標準のエラー（404 や 405 など、ErrorResponse を持つもの）はその状態のまま、
    // それ以外は 500 にして、画面にはほかのエラーと同じ形で返す。原因の詳細はログにだけ残し、画面には出さない
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception exception) {
        if (exception instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.resolve(errorResponse.getStatusCode().value());
            if (status != null && status.is4xxClientError()) {
                return body(status, status == HttpStatus.NOT_FOUND ? "見つかりません" : "リクエストを処理できませんでした", Map.of());
            }
        }
        log.error("Unexpected error", exception);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "エラーが発生しました。しばらくしてからやり直してください", Map.of());
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message, Map<String, String> fields) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", message);
        body.put("fields", fields);
        return ResponseEntity.status(status).body(body);
    }
}

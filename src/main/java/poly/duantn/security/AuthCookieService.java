package poly.duantn.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Tiện ích tạo / xóa / trích xuất Cookie HttpOnly chứa JWT phiên đăng nhập.
 */
@Component
public class AuthCookieService {

    @Value("${app.cookie.name:access_token}")
    private String cookieName;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.cookie.same-site:Lax}")
    private String sameSite;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationMs;

    public ResponseCookie buildLoginCookie(String token) {
        long maxAgeSeconds = Math.max(1L, jwtExpirationMs / 1000L);
        return ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite(sameSite)
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();
    }

    public ResponseCookie buildLogoutCookie() {
        return ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite(sameSite)
                .maxAge(0)
                .build();
    }

    public String extractTokenFromCookies(HttpServletRequest request) {
        if (request == null || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (cookieName.equals(cookie.getName())) {
                String value = cookie.getValue();
                if (value != null && !value.trim().isEmpty()) {
                    return value.trim();
                }
            }
        }
        return null;
    }

    public String getCookieName() {
        return cookieName;
    }
}

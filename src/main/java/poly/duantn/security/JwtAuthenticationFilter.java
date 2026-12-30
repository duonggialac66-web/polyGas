package poly.duantn.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import poly.duantn.entity.User;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;

import java.io.IOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * JWT Authentication Filter — chạy 1 lần mỗi request.
 * Đọc header "Authorization: Bearer <token>", xác thực JWT, set SecurityContext.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final AuthCookieService authCookieService;
    private final AuthorizationService authorizationService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // Ưu tiên đọc JWT từ Cookie HttpOnly; nếu không có thì fallback header Authorization: Bearer
        String token = authCookieService.extractTokenFromCookies(request);
        if (token == null) {
            final String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String bearer = authHeader.substring(7).trim();
                if (!bearer.isEmpty()) {
                    token = bearer;
                }
            }
        }

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            if (!jwtUtil.isTokenValid(token)) {
                log.warn("JWT token không hợp lệ hoặc đã hết hạn: {}", request.getRequestURI());
                filterChain.doFilter(request, response);
                return;
            }

            final String username = jwtUtil.extractUsername(token);
            final String rolesStr = jwtUtil.extractRoles(token);

            // Chỉ set SecurityContext nếu chưa được xác thực trong request này
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Nguồn quyền duy nhất từ RBAC (RoleDefinition + RolePermission) trong DB.
                // CUSTOMER dùng ROLE_CUSTOMER (không nằm trong catalog nhân viên).
                final Set<String> authorityStrings = new LinkedHashSet<>();

                // Nạp User để kiểm tra trạng thái tài khoản (INACTIVE) và phiên bản token
                User user = userRepository.findByUsername(username).orElse(null);

                if (user != null && isStaleTokenVersion(token, user)) {
                    log.warn("JWT có tokenVersion cũ hơn hiện tại → từ chối: {}", username);
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"success\":false,\"message\":\"Phiên đăng nhập đã hết hạn hoặc bị thu hồi, vui lòng đăng nhập lại\"}");
                    return;
                }

                if (user != null) {
                    if (user.getRole() == poly.duantn.entity.enums.Role.CUSTOMER) {
                        authorityStrings.add("ROLE_CUSTOMER");
                    } else {
                        Set<String> rbacAuthorities = authorizationService.getAuthorityStrings(user.getId());
                        if (rbacAuthorities != null && !rbacAuthorities.isEmpty()) {
                            rbacAuthorities.stream()
                                    .filter(Objects::nonNull)
                                    .forEach(authorityStrings::add);
                        } else if (rolesStr != null && !rolesStr.isBlank()) {
                            Arrays.stream(rolesStr.split(","))
                                    .map(String::trim)
                                    .filter(role -> !role.isEmpty())
                                    .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                                    .forEach(authorityStrings::add);
                        }
                    }
                } else if (rolesStr != null && !rolesStr.isBlank()) {
                    Arrays.stream(rolesStr.split(","))
                            .map(String::trim)
                            .filter(role -> !role.isEmpty())
                            .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                            .forEach(authorityStrings::add);
                }

                final List<SimpleGrantedAuthority> authorities = authorityStrings.stream()
                        .filter(Objects::nonNull)
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());

                // Token phát hành trước lần đổi mật khẩu gần nhất → coi như hết hiệu lực
                if (user != null && isIssuedBeforePasswordChange(token, user)) {
                    log.warn("JWT phát hành trước lần đổi mật khẩu gần nhất → từ chối: {}", username);
                    filterChain.doFilter(request, response);
                    return;
                }

                UserDetails userDetails = user != null
                        ? org.springframework.security.core.userdetails.User.builder()
                                .username(user.getUsername())
                                .password(user.getPassword())
                                .authorities(authorities)
                                .accountExpired(false)
                                .accountLocked(user.getStatus() ==
                                        poly.duantn.entity.enums.UserStatus.INACTIVE)
                                .credentialsExpired(false)
                                .disabled(false)
                                .build()
                        : null;

                // Trong Spring Security UserDetails: isAccountNonLocked() trả về true nếu tài khoản KHÔNG bị khóa
                if (userDetails != null && userDetails.isAccountNonLocked()) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails, null, userDetails.getAuthorities()
                            );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    log.debug("JWT auth OK: {} → {}", username, rolesStr);
                }
            }

        } catch (Exception e) {
            log.warn("Lỗi xử lý JWT filter: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Phase 6A - P6A-4: kiểm tra tokenVersion claim với giá trị hiện tại của user.
     * Token không có claim (phát hành trước Phase 6A) được chấp nhận.
     */
    private boolean isStaleTokenVersion(String token, User user) {
        Integer claimVersion = jwtUtil.extractTokenVersion(token);
        if (claimVersion == null) {
            return false;
        }
        int currentVersion = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        return claimVersion < currentVersion;
    }

    /**
     * So sánh claim "iat" của token với mốc đổi mật khẩu gần nhất của tài khoản.
     * Cho phép lệch 1 giây vì iat của JWT chỉ có độ chính xác tới giây.
     */
    private boolean isIssuedBeforePasswordChange(String token, User user) {
        if (user.getPasswordChangedAt() == null) {
            return false;
        }
        Date issuedAt = jwtUtil.extractIssuedAt(token);
        if (issuedAt == null) {
            return true;
        }
        long changedAtMs = user.getPasswordChangedAt()
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
        return issuedAt.getTime() + 1000L < changedAtMs;
    }

    /**
     * Bỏ qua filter cho các endpoint công khai (login, đăng ký khách hàng).
     * Các endpoint còn lại của /api/v1/auth (ví dụ /auth/me, đổi mật khẩu) vẫn cần xác thực JWT.
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/api/v1/auth/login")
                || path.startsWith("/api/v1/auth/register-customer")
                || path.startsWith("/api/v1/auth/logout")
                || path.startsWith("/api/v1/public/customers/register");
    }
}

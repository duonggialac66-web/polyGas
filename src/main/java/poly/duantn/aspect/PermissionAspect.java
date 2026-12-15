package poly.duantn.aspect;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;

/**
 * Phase 6A - P6A-5: Aspect kiểm tra {@link RequirePermission}.
 *
 * <p>OWNER luôn được phép (vai trò bảo vệ, toàn quyền catalog). Các vai trò khác
 * hợp quyền từ {@link AuthorizationService}. Thiếu quyền ném
 * {@link AccessDeniedException} để {@code GlobalExceptionHandler} trả JSON 403
 * thống nhất.</p>
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class PermissionAspect {

    private final AuthorizationService authorizationService;
    private final UserRepository userRepository;

    @Around("@annotation(requirePermission)")
    public Object checkMethodPermission(ProceedingJoinPoint joinPoint,
                                        RequirePermission requirePermission) throws Throwable {
        enforce(requirePermission, joinPoint.getSignature().toShortString());
        return joinPoint.proceed();
    }

    @Around("@within(requirePermission)")
    public Object checkClassPermission(ProceedingJoinPoint joinPoint,
                                       RequirePermission requirePermission) throws Throwable {
        enforce(requirePermission, joinPoint.getSignature().toShortString());
        return joinPoint.proceed();
    }

    private void enforce(RequirePermission requirement, String target) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Chưa xác thực");
        }

        String username = resolveUsername(authentication);
        if (username == null || username.isBlank() || "anonymousUser".equals(username)) {
            throw new AccessDeniedException("Chưa xác thực");
        }

        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            throw new AccessDeniedException("Không xác định được người dùng");
        }

        // OWNER: vai trò bảo vệ, toàn quyền.
        if (authorizationService.getRoleCodes(user.getId()).contains("OWNER")) {
            return;
        }

        PermissionCode[] required = requirement.value();
        if (required == null || required.length == 0) {
            return;
        }

        boolean allowed;
        if (requirement.logical() == RequirePermission.Logical.OR) {
            allowed = false;
            for (PermissionCode code : required) {
                if (authorizationService.has(user.getId(), code)) {
                    allowed = true;
                    break;
                }
            }
        } else {
            allowed = true;
            for (PermissionCode code : required) {
                if (!authorizationService.has(user.getId(), code)) {
                    allowed = false;
                    break;
                }
            }
        }

        if (!allowed) {
            log.warn("Từ chối truy cập {}: user {} thiếu quyền {}",
                    target, username, java.util.Arrays.toString(required));
            throw new AccessDeniedException("Không có quyền thực hiện thao tác");
        }
    }

    private String resolveUsername(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }
        if (principal instanceof String text) {
            return text;
        }
        return authentication.getName();
    }
}

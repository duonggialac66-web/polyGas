package poly.duantn.aspect;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import poly.duantn.entity.User;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuditLogService;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 6B - P6B-3: Aspect ghi audit cho các method gắn {@link Audit}.
 *
 * <p>Chạy ngoài transaction nghiệp vụ; {@link AuditLogService} tự mở transaction
 * riêng. Lỗi audit không ảnh hưởng kết quả trả về.</p>
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
@Order(10)
public class AuditAspect {

    private final AuditLogService auditLogService;
    private final UserRepository userRepository;

    @Around("@annotation(audit)")
    public Object recordAudit(ProceedingJoinPoint joinPoint, Audit audit) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String beforeJson = serializeArgs(args);
        UUID actorId = currentUserId();

        try {
            Object result = joinPoint.proceed();
            auditLogService.recordForActor(
                    actorId, audit.action(), audit.entity(),
                    resolveEntityId(args, result), beforeJson, serializeResult(result),
                    null, "API");
            return result;
        } catch (Throwable throwable) {
            // Từ chối quyền (403) chưa tác động vào dữ liệu nghiệp vụ nên không ghi nhật ký kiểm toán
            if (throwable instanceof AccessDeniedException) {
                throw throwable;
            }
            auditLogService.recordForActor(
                    actorId, audit.action(), audit.entity(),
                    resolveEntityId(args, null), beforeJson, null,
                    throwable.getClass().getSimpleName()
                            + (throwable.getMessage() != null ? ": " + throwable.getMessage() : ""),
                    "API");
            throw throwable;
        }
    }

    private UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String username = authentication.getName();
        if (username == null || username.isBlank() || "anonymousUser".equals(username)) {
            return null;
        }
        return userRepository.findByUsername(username).map(User::getId).orElse(null);
    }

    private UUID resolveEntityId(Object[] args, Object result) {
        if (args != null) {
            for (Object arg : args) {
                if (arg instanceof UUID uuid) {
                    return uuid;
                }
            }
        }
        if (result != null) {
            Object target = result;
            if (target instanceof org.springframework.http.ResponseEntity<?> responseEntity) {
                target = responseEntity.getBody();
            }
            if (target instanceof poly.duantn.dto.ApiResponse<?> apiResponse && apiResponse.getData() != null) {
                target = apiResponse.getData();
            }
            try {
                Method getId = target.getClass().getMethod("getId");
                Object id = getId.invoke(target);
                if (id instanceof UUID uuid) {
                    return uuid;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        List<Object> safe = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            if (arg instanceof Authentication
                    || arg instanceof org.springframework.validation.BindingResult
                    || arg instanceof jakarta.servlet.ServletRequest
                    || arg instanceof jakarta.servlet.ServletResponse) {
                continue;
            }
            safe.add(arg);
        }
        return JsonSupport.toJson(safe);
    }

    private String serializeResult(Object result) {
        if (result == null) {
            return null;
        }
        if (result instanceof org.springframework.http.ResponseEntity<?> responseEntity) {
            return JsonSupport.toJson(responseEntity.getBody());
        }
        return JsonSupport.toJson(result);
    }

    /** ObjectMapper dùng chung, tránh inject thêm bean vào aspect. */
    private static final class JsonSupport {
        private static final com.fasterxml.jackson.databind.ObjectMapper MAPPER =
                new com.fasterxml.jackson.databind.ObjectMapper()
                        .findAndRegisterModules();

        static String toJson(Object value) {
            try {
                return MAPPER.writeValueAsString(value);
            } catch (Exception ex) {
                return null;
            }
        }
    }
}

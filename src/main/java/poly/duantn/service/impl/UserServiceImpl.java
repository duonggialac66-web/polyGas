package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.User;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.UserService;

import java.util.UUID;

/**
 * Phase 6A - P6A-3: Triển khai {@link UserService}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional
    public void revokeSessions(UUID userId) {
        User user = getById(userId);
        int current = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        user.setTokenVersion(current + 1);
        userRepository.save(user);
        authorizationService.invalidate(userId);
        log.info("Đã thu hồi phiên đăng nhập của {} (tokenVersion={})",
                user.getUsername(), user.getTokenVersion());
    }

    @Override
    @Transactional(readOnly = true)
    public User getById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "id", userId));
    }
}

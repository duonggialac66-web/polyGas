package poly.duantn.service;

import poly.duantn.entity.User;

import java.util.UUID;

/**
 * Phase 6A - P6A-3: Dịch vụ quản lý vòng đời phiên đăng nhập của người dùng.
 */
public interface UserService {

    /**
     * Thu hồi toàn bộ phiên đăng nhập hiện tại của người dùng bằng cách tăng
     * {@code tokenVersion}. Mọi JWT phát hành trước đó sẽ bị từ chối.
     */
    void revokeSessions(UUID userId);

    User getById(UUID userId);
}

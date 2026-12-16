package poly.duantn.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service for broadcasting permission changes via WebSocket
 * 
 * When admin updates user permissions:
 * 1. Call broadcastPermissionUpdate(userId)
 * 2. WebSocket message sent to that user
 * 3. Frontend receives and reloads permissions
 * 4. Menu updates immediately
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Broadcast permission update to specific user
     * 
     * @param userId User whose permissions were updated
     */
    public void broadcastPermissionUpdate(UUID userId) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "PERMISSIONS_UPDATED");
            message.put("userId", userId.toString());
            message.put("timestamp", System.currentTimeMillis());
            
            // Send to specific user topic
            String destination = "/topic/permissions-updated/" + userId;
            messagingTemplate.convertAndSend(destination, message);
            
            log.info("Broadcasted permission update to user: {}", userId);
        } catch (Exception e) {
            log.error("Failed to broadcast permission update for user: {}", userId, e);
        }
    }

    /**
     * Broadcast permission update to all users (admin changed role permissions)
     */
    public void broadcastPermissionUpdateToAll() {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "PERMISSIONS_UPDATED_ALL");
            message.put("timestamp", System.currentTimeMillis());
            
            messagingTemplate.convertAndSend("/topic/permissions-updated-all", message);
            
            log.info("Broadcasted permission update to ALL users");
        } catch (Exception e) {
            log.error("Failed to broadcast permission update to all users", e);
        }
    }
}

package poly.duantn.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import poly.duantn.aspect.PermissionAspect;
import poly.duantn.config.DataInitializer;
import poly.duantn.controller.ChatController;
import poly.duantn.dto.ChatConversationResponse;
import poly.duantn.dto.ChatSendMessageRequest;
import poly.duantn.dto.ChatTemplateDto;
import poly.duantn.entity.ChatConversation;
import poly.duantn.entity.ChatMessage;
import poly.duantn.entity.ChatTemplate;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.*;
import poly.duantn.repository.ChatConversationRepository;
import poly.duantn.repository.ChatMessageRepository;
import poly.duantn.repository.ChatTemplateRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.ChatService;
import poly.duantn.service.impl.ChatServiceImpl;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatSupportTest {

    @Mock private ChatConversationRepository conversationRepository;
    @Mock private ChatMessageRepository messageRepository;
    @Mock private ChatTemplateRepository templateRepository;
    @Mock private UserRepository userRepository;
    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private AuthorizationService authorizationService;

    @InjectMocks private ChatServiceImpl chatService;

    private List<ChatMessage> storedMessages;
    private ChatTemplate priceTemplate;
    private ChatTemplate staffHandoverTemplate;

    @BeforeEach
    void setUp() {
        storedMessages = new ArrayList<>();
        priceTemplate = ChatTemplate.builder()
                .id(UUID.randomUUID())
                .title("Xem giá gas")
                .keywords("giá gas, bảng giá, bao nhiêu tiền")
                .content("Bảng giá bình 12kg từ 365.000đ - 390.000đ.")
                .quickReply(true)
                .displayOrder(1)
                .active(true)
                .build();
        staffHandoverTemplate = ChatTemplate.builder()
                .id(UUID.randomUUID())
                .title("Gặp nhân viên CSKH")
                .keywords("gặp nhân viên, cskh")
                .content("Đã chuyển tới chuyên viên CSKH.")
                .quickReply(true)
                .displayOrder(5)
                .active(true)
                .build();

        when(templateRepository.findByActiveTrueOrderByDisplayOrderAscTitleAsc())
                .thenReturn(List.of(priceTemplate, staffHandoverTemplate));

        when(messageRepository.save(any(ChatMessage.class))).thenAnswer(inv -> {
            ChatMessage m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(UUID.randomUUID());
            }
            if (m.getSentAt() == null) {
                m.setSentAt(LocalDateTime.now());
            }
            storedMessages.add(m);
            return m;
        });
        when(messageRepository.findByConversationIdOrderBySentAtAsc(any())).thenAnswer(inv -> {
            UUID convId = inv.getArgument(0);
            return storedMessages.stream()
                    .filter(m -> m.getConversation() != null && convId.equals(m.getConversation().getId()))
                    .toList();
        });
        when(messageRepository.findFirstByConversationIdOrderBySentAtDesc(any())).thenAnswer(inv -> {
            UUID convId = inv.getArgument(0);
            return storedMessages.stream()
                    .filter(m -> m.getConversation() != null && convId.equals(m.getConversation().getId()))
                    .reduce((first, second) -> second);
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @SuppressWarnings("unchecked")
    private Set<PermissionCode> defaultPerms(String roleCode) {
        DataInitializer initializer = Mockito.mock(DataInitializer.class, Mockito.CALLS_REAL_METHODS);
        return ReflectionTestUtils.invokeMethod(initializer, "defaultPermissionsFor", roleCode);
    }

    private ChatController proxiedChatController(String username, String roleCode, Role legacyRole) {
        UUID userId = UUID.randomUUID();
        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(User.builder().id(userId).username(username).role(legacyRole).build()));
        when(authorizationService.getRoleCodes(userId)).thenReturn(Set.of(roleCode));

        Set<PermissionCode> perms = defaultPerms(roleCode);
        when(authorizationService.has(eq(userId), any(PermissionCode.class)))
                .thenAnswer(inv -> perms.contains(inv.getArgument(1)));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "n/a",
                        List.of(new SimpleGrantedAuthority("ROLE_" + roleCode))));

        ChatService mockedService = Mockito.mock(ChatService.class);
        when(mockedService.getConversationsForStaff()).thenReturn(List.of());
        AspectJProxyFactory factory = new AspectJProxyFactory(new ChatController(mockedService));
        factory.addAspect(new PermissionAspect(authorizationService, userRepository));
        return factory.getProxy();
    }

    @Test
    @DisplayName("RBAC: OWNER, ADMIN, CSKH gọi được API hộp thư CSKH; SHIPPER, ACCOUNTANT, CUSTOMER bị 403")
    void chatSupportPermissionCheck() {
        for (String allowed : List.of("OWNER", "ADMIN", "CSKH")) {
            ChatController ctrl = proxiedChatController(
                    allowed.toLowerCase(),
                    allowed,
                    ("OWNER".equals(allowed) || "ADMIN".equals(allowed)) ? Role.ADMIN : Role.EMPLOYEE);
            assertEquals(200, ctrl.getStaffConversations().getStatusCode().value());
        }

        assertThrows(AccessDeniedException.class, () ->
                proxiedChatController("shipper01", "SHIPPER", Role.EMPLOYEE).getStaffConversations());
        assertThrows(AccessDeniedException.class, () ->
                proxiedChatController("accountant01", "ACCOUNTANT", Role.EMPLOYEE).getStaffConversations());
        assertThrows(AccessDeniedException.class, () ->
                proxiedChatController("customer01", "CUSTOMER", Role.CUSTOMER).getStaffConversations());
    }

    @Test
    @DisplayName("Bảo mật kênh khách: tài khoản nội bộ không thể mạo danh khách hàng; khách chỉ truy cập hội thoại của chính mình")
    void customerChannelLockedToCustomerRoleAndSelf() {
        User staffUser = User.builder().id(UUID.randomUUID()).username("cskh01").role(Role.EMPLOYEE).build();
        when(userRepository.findByUsername("cskh01")).thenReturn(Optional.of(staffUser));

        assertThrows(AccessDeniedException.class, () -> chatService.getOrCreateMyConversation("cskh01"));
        assertThrows(AccessDeniedException.class, () ->
                chatService.sendCustomerMessage("cskh01", ChatSendMessageRequest.builder().content("Xin chào").build()));

        // Khách A chỉ query đúng customerId của Khách A
        UUID custAId = UUID.randomUUID();
        User custA = User.builder().id(custAId).username("custA").name("Khách A").role(Role.CUSTOMER).build();
        ChatConversation convA = ChatConversation.builder()
                .id(UUID.randomUUID()).customer(custA).mode(ChatConversationMode.BOT).status(ChatConversationStatus.OPEN).build();
        when(userRepository.findByUsername("custA")).thenReturn(Optional.of(custA));
        when(conversationRepository.findFirstByCustomerIdAndStatusOrderByUpdatedAtDesc(custAId, ChatConversationStatus.OPEN))
                .thenReturn(Optional.of(convA));

        ChatConversationResponse res = chatService.getOrCreateMyConversation("custA");
        assertEquals(custAId, res.getCustomerId());
        verify(conversationRepository).findFirstByCustomerIdAndStatusOrderByUpdatedAtDesc(custAId, ChatConversationStatus.OPEN);
    }

    @Test
    @DisplayName("Bot tự trả lời theo từ khóa ở chế độ BOT và im lặng hoàn toàn khi CSKH đã tiếp quản (HUMAN)")
    void botAutoRepliesByKeywordAndSilencesInHumanMode() {
        UUID custId = UUID.randomUUID();
        UUID staffId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();

        User customer = User.builder().id(custId).username("customer01").name("Quán Cô Ba").role(Role.CUSTOMER).build();
        User staff = User.builder().id(staffId).username("cskh01").name("Nhân viên CSKH").role(Role.EMPLOYEE).build();
        ChatConversation conv = ChatConversation.builder()
                .id(convId)
                .customer(customer)
                .mode(ChatConversationMode.BOT)
                .status(ChatConversationStatus.OPEN)
                .waitingNoticeSent(false)
                .build();

        when(userRepository.findByUsername("customer01")).thenReturn(Optional.of(customer));
        when(userRepository.findByUsername("cskh01")).thenReturn(Optional.of(staff));
        when(conversationRepository.findFirstByCustomerIdAndStatusOrderByUpdatedAtDesc(custId, ChatConversationStatus.OPEN))
                .thenReturn(Optional.of(conv));
        when(conversationRepository.findById(convId)).thenReturn(Optional.of(conv));
        when(conversationRepository.save(any(ChatConversation.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Khách hỏi có từ khóa -> Bot tự trả lời, vẫn ở BOT
        chatService.sendCustomerMessage("customer01", ChatSendMessageRequest.builder().content("Cho mình hỏi bảng giá gas nhé").build());
        assertEquals(ChatConversationMode.BOT, conv.getMode());
        assertEquals(2, storedMessages.size());
        assertEquals(ChatSenderType.CUSTOMER, storedMessages.get(0).getSenderType());
        assertEquals(ChatSenderType.BOT, storedMessages.get(1).getSenderType());
        assertEquals(priceTemplate.getContent(), storedMessages.get(1).getContent());

        // 2. CSKH trả lời -> chuyển HUMAN, gán staff
        chatService.replyAsStaff(convId, "cskh01", ChatSendMessageRequest.builder().content("Dạ bên em giảm thêm 10k/bình cho quán ăn ạ").build());
        assertEquals(ChatConversationMode.HUMAN, conv.getMode());
        assertEquals(staff, conv.getStaff());
        assertEquals(3, storedMessages.size());

        // 3. Khách nhắn tiếp từ khóa giá gas -> đang HUMAN nên Bot IM LẶNG hoàn toàn
        chatService.sendCustomerMessage("customer01", ChatSendMessageRequest.builder().content("Xem giá gas loại 45kg").build());
        assertEquals(4, storedMessages.size());
        assertEquals(ChatSenderType.CUSTOMER, storedMessages.get(3).getSenderType());
    }

    @Test
    @DisplayName("Auto-fallback sau 60s ở WAITING_STAFF chỉ gửi 1 lần, không gửi lặp")
    void waitingStaffTimeoutSendsSingleNoticeAfter60Seconds() {
        User customer = User.builder().id(UUID.randomUUID()).username("customer01").name("Anh Minh").role(Role.CUSTOMER).build();
        ChatConversation overdue = ChatConversation.builder()
                .id(UUID.randomUUID())
                .customer(customer)
                .mode(ChatConversationMode.WAITING_STAFF)
                .status(ChatConversationStatus.OPEN)
                .lastCustomerMessageAt(LocalDateTime.now().minusSeconds(90))
                .waitingNoticeSent(false)
                .build();

        when(conversationRepository.findByModeAndStatusAndWaitingNoticeSentFalseAndLastCustomerMessageAtBefore(
                eq(ChatConversationMode.WAITING_STAFF), eq(ChatConversationStatus.OPEN), any(LocalDateTime.class)))
                .thenReturn(List.of(overdue))
                .thenReturn(Collections.emptyList());
        when(messageRepository.existsByConversationIdAndSenderTypeAndSentAtAfter(any(), eq(ChatSenderType.STAFF), any()))
                .thenReturn(false);
        when(conversationRepository.save(any(ChatConversation.class))).thenAnswer(inv -> inv.getArgument(0));

        // Lần 1: quá 60s -> gửi đúng 1 tin BOT & bật waitingNoticeSent=true
        int count1 = chatService.processWaitingStaffTimeouts();
        assertEquals(1, count1);
        assertTrue(Boolean.TRUE.equals(overdue.getWaitingNoticeSent()));
        assertEquals(1, storedMessages.size());
        assertEquals(ChatSenderType.BOT, storedMessages.get(0).getSenderType());
        assertEquals(ChatServiceImpl.WAITING_TIMEOUT_MESSAGE, storedMessages.get(0).getContent());

        // Lần 2: không gửi lặp
        int count2 = chatService.processWaitingStaffTimeouts();
        assertEquals(0, count2);
        assertEquals(1, storedMessages.size());
    }

    @Test
    @DisplayName("Cập nhật mẫu báo giá cập nhật updatedAt (giờ VN) và Bot tự gắn dòng (Cập nhật lúc ...)")
    void saveTemplateUpdatesTimestampAndPriceReplyIncludesTimestamp() {
        LocalDateTime updatedTime = LocalDateTime.of(2026, 12, 24, 9, 30);
        priceTemplate.setUpdatedAt(updatedTime);
        when(templateRepository.findById(priceTemplate.getId())).thenReturn(Optional.of(priceTemplate));
        when(templateRepository.save(any(ChatTemplate.class))).thenAnswer(inv -> inv.getArgument(0));

        ChatTemplateDto savedDto = chatService.saveTemplate(priceTemplate.getId(), ChatTemplateDto.builder()
                .title("Xem giá gas")
                .keywords("giá gas, báo giá")
                .content("Giá gas 12kg hôm nay: 370.000đ")
                .quickReply(true)
                .displayOrder(1)
                .active(true)
                .build());
        assertNotNull(savedDto.getUpdatedAt());

        // Test Bot auto-reply với mẫu có từ khóa "giá"
        priceTemplate.setUpdatedAt(updatedTime);
        UUID custId = UUID.randomUUID();
        User customer = User.builder().id(custId).username("customer01").name("Khách").role(Role.CUSTOMER).build();
        ChatConversation conv = ChatConversation.builder()
                .id(UUID.randomUUID()).customer(customer).mode(ChatConversationMode.BOT).status(ChatConversationStatus.OPEN).build();
        when(userRepository.findByUsername("customer01")).thenReturn(Optional.of(customer));
        when(conversationRepository.findFirstByCustomerIdAndStatusOrderByUpdatedAtDesc(custId, ChatConversationStatus.OPEN))
                .thenReturn(Optional.of(conv));
        when(conversationRepository.save(any(ChatConversation.class))).thenAnswer(inv -> inv.getArgument(0));

        chatService.sendCustomerMessage("customer01", ChatSendMessageRequest.builder().content("Báo giá bình 12kg").build());
        ChatMessage botReply = storedMessages.get(storedMessages.size() - 1);
        assertEquals(ChatSenderType.BOT, botReply.getSenderType());
        assertTrue(botReply.getContent().contains("(Cập nhật lúc 09:30 24/12/2026)"));
    }

    @Test
    @DisplayName("Typing indicator: kiểm tra quyền chặt chẽ và chỉ broadcast STOMP, không lưu DB")
    void typingIndicatorChecksPermissionsAndBroadcastsWithoutPersisting() {
        UUID custAId = UUID.randomUUID();
        UUID custBId = UUID.randomUUID();
        UUID staffId = UUID.randomUUID();
        UUID shipperId = UUID.randomUUID();
        UUID convAId = UUID.randomUUID();

        User custA = User.builder().id(custAId).username("custA").name("Khách A").role(Role.CUSTOMER).build();
        User custB = User.builder().id(custBId).username("custB").name("Khách B").role(Role.CUSTOMER).build();
        User cskh = User.builder().id(staffId).username("cskh01").name("CSKH Hà").role(Role.EMPLOYEE).build();
        User shipper = User.builder().id(shipperId).username("shipper01").name("Shipper").role(Role.EMPLOYEE).build();

        ChatConversation convA = ChatConversation.builder()
                .id(convAId).customer(custA).mode(ChatConversationMode.HUMAN).status(ChatConversationStatus.OPEN).build();

        when(userRepository.findByUsername("custA")).thenReturn(Optional.of(custA));
        when(userRepository.findByUsername("custB")).thenReturn(Optional.of(custB));
        when(userRepository.findByUsername("cskh01")).thenReturn(Optional.of(cskh));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(conversationRepository.findById(convAId)).thenReturn(Optional.of(convA));
        when(authorizationService.has(staffId, PermissionCode.CHAT_SUPPORT)).thenReturn(true);
        when(authorizationService.has(shipperId, PermissionCode.CHAT_SUPPORT)).thenReturn(false);

        // 1. Khách B không thể gửi typing cho hội thoại Khách A; Shipper thiếu CHAT_SUPPORT bị từ chối
        assertThrows(AccessDeniedException.class, () -> chatService.sendTypingStatus(convAId, "custB", true));
        assertThrows(AccessDeniedException.class, () -> chatService.sendTypingStatus(convAId, "shipper01", true));

        // 2. Khách A gửi typing -> broadcast CUSTOMER, không lưu DB
        chatService.sendTypingStatus(convAId, "custA", true);
        verify(messagingTemplate).convertAndSend(
                eq("/topic/chat/conversation/" + convAId + "/typing"),
                argThat((Map<String, Object> map) ->
                        convAId.toString().equals(map.get("conversationId"))
                                && ChatSenderType.CUSTOMER == map.get("senderType")
                                && "Khách A".equals(map.get("senderName"))
                                && Boolean.TRUE.equals(map.get("typing"))));

        // 3. CSKH gửi typing -> broadcast STAFF
        chatService.sendTypingStatus(convAId, "cskh01", false);
        verify(messagingTemplate).convertAndSend(
                eq("/topic/chat/conversation/" + convAId + "/typing"),
                argThat((Map<String, Object> map) ->
                        ChatSenderType.STAFF == map.get("senderType")
                                && "CSKH Hà".equals(map.get("senderName"))
                                && Boolean.FALSE.equals(map.get("typing"))));

        verify(conversationRepository, never()).save(any());
        verify(messageRepository, never()).save(any());
    }
}

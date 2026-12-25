package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.*;
import poly.duantn.entity.ChatConversation;
import poly.duantn.entity.ChatMessage;
import poly.duantn.entity.ChatTemplate;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.ChatConversationMode;
import poly.duantn.entity.enums.ChatConversationStatus;
import poly.duantn.entity.enums.ChatSenderType;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.ChatConversationRepository;
import poly.duantn.repository.ChatMessageRepository;
import poly.duantn.repository.ChatTemplateRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.ChatService;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatServiceImpl implements ChatService {

    public static final String WAITING_TIMEOUT_MESSAGE =
            "Hiện chuyên viên CSKH đang bận xử lý đơn. Yêu cầu của bạn đã được ghi nhận và sẽ phản hồi ngay khi quay lại — nếu cần giao gấp vui lòng gọi hotline cửa hàng.";

    public static final String HUMAN_HANDOVER_MESSAGE =
            "Đã chuyển tới chuyên viên CSKH. Bạn vui lòng đợi trong giây lát, nhân viên sẽ phản hồi ngay ạ!";

    public static final String BOT_FALLBACK_HANDOVER_MESSAGE =
            "Cảm ơn bạn đã nhắn tin! Yêu cầu của bạn đã được chuyển tới chuyên viên CSKH để hỗ trợ chi tiết nhất ạ.";

    private static final int WAITING_TIMEOUT_SECONDS = 60;
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter TEMPLATE_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final ChatTemplateRepository templateRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional
    public ChatConversationResponse getOrCreateMyConversation(String username) {
        User customer = loadCustomerUser(username);
        ChatConversation conversation = findOrCreateOpenConversation(customer);
        return buildDetailedResponse(conversation, true);
    }

    @Override
    @Transactional
    public ChatConversationResponse sendCustomerMessage(String username, ChatSendMessageRequest request) {
        User customer = loadCustomerUser(username);
        boolean requestHuman = request != null && Boolean.TRUE.equals(request.getRequestHuman());
        String rawContent = request != null && request.getContent() != null ? request.getContent().trim() : "";

        if (rawContent.isEmpty() && !requestHuman) {
            throw new BadRequestException("Nội dung tin nhắn không được để trống");
        }
        String finalContent = rawContent.isEmpty() ? "Tôi muốn gặp nhân viên CSKH" : truncate(rawContent, 2000);

        ChatConversation conversation = findOrCreateOpenConversation(customer);
        LocalDateTime now = LocalDateTime.now();

        ChatMessage customerMsg = saveMessage(conversation, customer, ChatSenderType.CUSTOMER, finalContent, false, now);
        conversation.setLastCustomerMessageAt(now);
        conversation.setWaitingNoticeSent(false);
        conversation.setUpdatedAt(now);

        List<ChatMessage> newlyCreated = new ArrayList<>();
        newlyCreated.add(customerMsg);

        // Chế độ HUMAN: Bot im lặng hoàn toàn để CSKH trao đổi trực tiếp
        if (conversation.getMode() == ChatConversationMode.BOT) {
            if (requestHuman || isHumanHandoverRequest(finalContent)) {
                conversation.setMode(ChatConversationMode.WAITING_STAFF);
                conversation.setWaitingNoticeSent(false);
                newlyCreated.add(saveMessage(conversation, null, ChatSenderType.BOT, HUMAN_HANDOVER_MESSAGE, true, now.plusNanos(1_000_000)));
            } else {
                Optional<ChatTemplate> matched = findMatchingTemplate(finalContent);
                if (matched.isPresent()) {
                    newlyCreated.add(saveMessage(
                            conversation,
                            null,
                            ChatSenderType.BOT,
                            buildBotTemplateContent(matched.get()),
                            true,
                            now.plusNanos(1_000_000)));
                } else {
                    conversation.setMode(ChatConversationMode.WAITING_STAFF);
                    conversation.setWaitingNoticeSent(false);
                    newlyCreated.add(saveMessage(conversation, null, ChatSenderType.BOT, BOT_FALLBACK_HANDOVER_MESSAGE, true, now.plusNanos(1_000_000)));
                }
            }
        }

        conversationRepository.save(conversation);
        broadcastMessagesAndInbox(conversation, newlyCreated);
        return buildDetailedResponse(conversation, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatConversationResponse> getConversationsForStaff() {
        List<ChatConversation> all = conversationRepository.findAllByOrderByUpdatedAtDesc();
        all.sort(Comparator
                .comparingInt((ChatConversation c) -> c.getStatus() == ChatConversationStatus.OPEN ? 0 : 1)
                .thenComparingInt(this::modePriority)
                .thenComparing(ChatConversation::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        return all.stream().map(this::buildSummaryResponse).toList();
    }

    @Override
    @Transactional
    public ChatConversationResponse getConversationMessagesForStaff(UUID conversationId) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuộc trò chuyện", "id", conversationId));

        int updatedRows = messageRepository.markMessagesAsReadByConversationAndSenderType(
                conversationId, ChatSenderType.CUSTOMER);
        if (updatedRows > 0) {
            broadcastInboxEvent(conversation, "CHAT_READ");
        }
        return buildDetailedResponse(conversation, false);
    }

    @Override
    @Transactional
    public ChatConversationResponse replyAsStaff(UUID conversationId, String staffUsername, ChatSendMessageRequest request) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuộc trò chuyện", "id", conversationId));
        User staff = userRepository.findByUsername(staffUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "username", staffUsername));

        String rawContent = request != null && request.getContent() != null ? request.getContent().trim() : "";
        if (rawContent.isEmpty()) {
            throw new BadRequestException("Nội dung phản hồi không được để trống");
        }

        LocalDateTime now = LocalDateTime.now();
        conversation.setMode(ChatConversationMode.HUMAN);
        conversation.setStatus(ChatConversationStatus.OPEN);
        conversation.setStaff(staff);
        conversation.setWaitingNoticeSent(false);
        conversation.setUpdatedAt(now);

        messageRepository.markMessagesAsReadByConversationAndSenderType(conversationId, ChatSenderType.CUSTOMER);
        ChatMessage staffMsg = saveMessage(conversation, staff, ChatSenderType.STAFF, truncate(rawContent, 2000), true, now);
        conversationRepository.save(conversation);

        broadcastMessagesAndInbox(conversation, List.of(staffMsg));
        return buildDetailedResponse(conversation, false);
    }

    @Override
    @Transactional
    public ChatConversationResponse updateConversationMode(UUID conversationId, String staffUsername, ChatModeUpdateRequest request) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuộc trò chuyện", "id", conversationId));
        if (request == null || (request.getMode() == null && request.getStatus() == null)) {
            throw new BadRequestException("Cần chỉ định chế độ hoặc trạng thái mới");
        }

        LocalDateTime now = LocalDateTime.now();
        List<ChatMessage> extraMessages = new ArrayList<>();

        if (request.getStatus() == ChatConversationStatus.CLOSED) {
            conversation.setStatus(ChatConversationStatus.CLOSED);
            conversation.setWaitingNoticeSent(false);
            extraMessages.add(saveMessage(
                    conversation,
                    null,
                    ChatSenderType.BOT,
                    "Hội thoại đã được đóng bởi nhân viên CSKH. Nếu cần hỗ trợ thêm, bạn có thể nhắn tin lại bất cứ lúc nào nhé!",
                    true,
                    now));
        } else {
            if (request.getStatus() == ChatConversationStatus.OPEN) {
                conversation.setStatus(ChatConversationStatus.OPEN);
            }
            if (request.getMode() == ChatConversationMode.BOT) {
                conversation.setMode(ChatConversationMode.BOT);
                conversation.setStatus(ChatConversationStatus.OPEN);
                conversation.setStaff(null);
                conversation.setWaitingNoticeSent(false);
                extraMessages.add(saveMessage(
                        conversation,
                        null,
                        ChatSenderType.BOT,
                        "Hội thoại đã chuyển về trợ lý tự động PolyGas.",
                        true,
                        now));
            } else if (request.getMode() != null) {
                conversation.setMode(request.getMode());
                conversation.setStatus(ChatConversationStatus.OPEN);
                if (request.getMode() == ChatConversationMode.HUMAN && staffUsername != null) {
                    userRepository.findByUsername(staffUsername).ifPresent(conversation::setStaff);
                }
                conversation.setWaitingNoticeSent(false);
            }
        }

        conversation.setUpdatedAt(now);
        conversationRepository.save(conversation);
        broadcastMessagesAndInbox(conversation, extraMessages);
        return buildDetailedResponse(conversation, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatTemplateDto> getTemplates(boolean activeOnly) {
        List<ChatTemplate> list = activeOnly
                ? templateRepository.findByActiveTrueOrderByDisplayOrderAscTitleAsc()
                : templateRepository.findAllByOrderByDisplayOrderAscTitleAsc();
        return list.stream().map(ChatTemplateDto::fromEntity).toList();
    }

    @Override
    @Transactional
    public ChatTemplateDto saveTemplate(UUID id, ChatTemplateDto dto) {
        if (dto == null || dto.getTitle() == null || dto.getTitle().trim().isEmpty()
                || dto.getContent() == null || dto.getContent().trim().isEmpty()) {
            throw new BadRequestException("Tiêu đề và nội dung mẫu trả lời không được để trống");
        }
        ChatTemplate entity = id != null
                ? templateRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Mẫu trả lời", "id", id))
                : new ChatTemplate();

        entity.setTitle(dto.getTitle().trim());
        entity.setKeywords(dto.getKeywords() != null ? dto.getKeywords().trim() : "");
        entity.setContent(dto.getContent().trim());
        entity.setQuickReply(dto.getQuickReply() == null || dto.getQuickReply());
        entity.setDisplayOrder(dto.getDisplayOrder() != null ? dto.getDisplayOrder() : 0);
        entity.setActive(dto.getActive() == null || dto.getActive());
        entity.setUpdatedAt(LocalDateTime.now(VIETNAM_ZONE));
        return ChatTemplateDto.fromEntity(templateRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteTemplate(UUID id) {
        ChatTemplate entity = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mẫu trả lời", "id", id));
        templateRepository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public void sendTypingStatus(UUID conversationId, String username, boolean typing) {
        if (conversationId == null) {
            throw new BadRequestException("Thiếu mã cuộc trò chuyện");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuộc trò chuyện", "id", conversationId));

        ChatSenderType senderType;
        if (user.getRole() == Role.CUSTOMER) {
            if (conversation.getCustomer() == null || !user.getId().equals(conversation.getCustomer().getId())) {
                throw new AccessDeniedException("Bạn không có quyền gửi trạng thái nhập tin cho hội thoại của khách khác");
            }
            senderType = ChatSenderType.CUSTOMER;
        } else {
            if (authorizationService == null || !authorizationService.has(user.getId(), PermissionCode.CHAT_SUPPORT)) {
                throw new AccessDeniedException("Bạn không có quyền hỗ trợ chat khách hàng (CHAT_SUPPORT)");
            }
            senderType = ChatSenderType.STAFF;
        }

        if (messagingTemplate == null) {
            return;
        }
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("conversationId", conversationId.toString());
            payload.put("senderType", senderType);
            payload.put("senderName", user.getName() != null ? user.getName() : user.getUsername());
            payload.put("typing", typing);
            messagingTemplate.convertAndSend("/topic/chat/conversation/" + conversationId + "/typing", payload);
        } catch (Exception ex) {
            log.debug("Không thể broadcast WebSocket typing: {}", ex.getMessage());
        }
    }

    /**
     * Tự động gửi 1 thông báo chờ khi khách chuyển sang WAITING_STAFF quá 60 giây mà chưa có CSKH phản hồi.
     * Cờ {@code waitingNoticeSent} đảm bảo không bao giờ gửi lặp trong cùng 1 lượt chờ.
     */
    @Override
    @Scheduled(fixedDelay = 15000)
    @Transactional
    public int processWaitingStaffTimeouts() {
        LocalDateTime cutoff = LocalDateTime.now().minusSeconds(WAITING_TIMEOUT_SECONDS);
        List<ChatConversation> overdueList =
                conversationRepository.findByModeAndStatusAndWaitingNoticeSentFalseAndLastCustomerMessageAtBefore(
                        ChatConversationMode.WAITING_STAFF, ChatConversationStatus.OPEN, cutoff);

        if (overdueList == null || overdueList.isEmpty()) {
            return 0;
        }

        int notifiedCount = 0;
        for (ChatConversation conv : overdueList) {
            boolean staffReplied = conv.getLastCustomerMessageAt() != null
                    && messageRepository.existsByConversationIdAndSenderTypeAndSentAtAfter(
                            conv.getId(), ChatSenderType.STAFF, conv.getLastCustomerMessageAt());
            conv.setWaitingNoticeSent(true);
            if (!staffReplied) {
                LocalDateTime now = LocalDateTime.now();
                ChatMessage noticeMsg = saveMessage(conv, null, ChatSenderType.BOT, WAITING_TIMEOUT_MESSAGE, true, now);
                conv.setUpdatedAt(now);
                conversationRepository.save(conv);
                broadcastMessagesAndInbox(conv, List.of(noticeMsg));
                notifiedCount++;
            } else {
                conversationRepository.save(conv);
            }
        }
        return notifiedCount;
    }

    private User loadCustomerUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));
        if (user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Chỉ tài khoản khách hàng mới dùng được kênh chat hỗ trợ này");
        }
        return user;
    }

    private ChatConversation findOrCreateOpenConversation(User customer) {
        Optional<ChatConversation> existing =
                conversationRepository.findFirstByCustomerIdAndStatusOrderByUpdatedAtDesc(
                        customer.getId(), ChatConversationStatus.OPEN);
        if (existing.isPresent()) {
            return existing.get();
        }
        ChatConversation created = ChatConversation.builder()
                .customer(customer)
                .mode(ChatConversationMode.BOT)
                .status(ChatConversationStatus.OPEN)
                .waitingNoticeSent(false)
                .build();
        created = conversationRepository.save(created);
        saveMessage(
                created,
                null,
                ChatSenderType.BOT,
                "Xin chào " + customer.getName() + "! Tôi là trợ lý ảo PolyGas. Bạn cần xem giá gas, giờ giao, đổi vỏ bình hay gặp nhân viên CSKH?",
                true,
                LocalDateTime.now());
        return created;
    }

    private ChatMessage saveMessage(
            ChatConversation conversation,
            User sender,
            ChatSenderType senderType,
            String content,
            boolean isRead,
            LocalDateTime sentAt) {
        ChatMessage msg = ChatMessage.builder()
                .conversation(conversation)
                .sender(sender)
                .senderType(senderType)
                .content(content)
                .isRead(isRead)
                .sentAt(sentAt != null ? sentAt : LocalDateTime.now())
                .build();
        return messageRepository.save(msg);
    }

    private boolean isHumanHandoverRequest(String content) {
        String normalized = normalizeText(content);
        return normalized.contains("gap nhan vien")
                || normalized.contains("nhan vien cskh")
                || normalized.contains("chuyen nhan vien")
                || normalized.contains("gap cskh")
                || normalized.equals("cskh")
                || normalized.contains("tu van vien")
                || normalized.contains("nguoi that");
    }

    private Optional<ChatTemplate> findMatchingTemplate(String content) {
        String normalizedContent = normalizeText(content);
        if (normalizedContent.isEmpty()) {
            return Optional.empty();
        }
        List<ChatTemplate> templates = templateRepository.findByActiveTrueOrderByDisplayOrderAscTitleAsc();
        if (templates == null || templates.isEmpty()) {
            return Optional.empty();
        }
        for (ChatTemplate tpl : templates) {
            String normalizedTitle = normalizeText(tpl.getTitle());
            if (normalizedTitle.contains("gap nhan vien") || normalizedTitle.contains("cskh")) {
                continue;
            }
            if (!normalizedTitle.isEmpty() && (normalizedContent.equals(normalizedTitle) || normalizedContent.contains(normalizedTitle))) {
                return Optional.of(tpl);
            }
            if (tpl.getKeywords() != null && !tpl.getKeywords().isBlank()) {
                String[] parts = tpl.getKeywords().split(",");
                for (String rawKw : parts) {
                    String kw = normalizeText(rawKw);
                    if (!kw.isEmpty() && normalizedContent.contains(kw)) {
                        return Optional.of(tpl);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private String buildBotTemplateContent(ChatTemplate tpl) {
        String base = tpl.getContent() != null ? tpl.getContent().trim() : "";
        if (tpl.getUpdatedAt() != null && isPriceQuoteTemplate(tpl)) {
            return base + "\n(Cập nhật lúc " + tpl.getUpdatedAt().format(TEMPLATE_TIME_FMT) + ")";
        }
        return base;
    }

    private boolean isPriceQuoteTemplate(ChatTemplate tpl) {
        String combined = normalizeText(
                (tpl.getTitle() != null ? tpl.getTitle() : "") + " " +
                (tpl.getKeywords() != null ? tpl.getKeywords() : ""));
        return combined.contains("bao gia") || combined.contains("gia");
    }

    private String normalizeText(String input) {
        if (input == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(input.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        String stripped = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        return stripped.replace('đ', 'd').replaceAll("\\s+", " ").trim();
    }

    private String truncate(String s, int maxLen) {
        if (s == null || s.length() <= maxLen) {
            return s;
        }
        return s.substring(0, maxLen);
    }

    private int modePriority(ChatConversation c) {
        if (c.getMode() == ChatConversationMode.WAITING_STAFF) {
            return 0;
        }
        if (c.getMode() == ChatConversationMode.HUMAN) {
            return 1;
        }
        return 2;
    }

    private ChatConversationResponse buildSummaryResponse(ChatConversation conv) {
        Optional<ChatMessage> lastOpt = messageRepository.findFirstByConversationIdOrderBySentAtDesc(conv.getId());
        long unread = messageRepository.countByConversationIdAndSenderTypeAndIsReadFalse(
                conv.getId(), ChatSenderType.CUSTOMER);
        return ChatConversationResponse.builder()
                .id(conv.getId())
                .customerId(conv.getCustomer() != null ? conv.getCustomer().getId() : null)
                .customerName(conv.getCustomer() != null ? conv.getCustomer().getName() : "Khách hàng")
                .customerPhone(conv.getCustomer() != null ? conv.getCustomer().getPhone() : null)
                .customerUsername(conv.getCustomer() != null ? conv.getCustomer().getUsername() : null)
                .staffId(conv.getStaff() != null ? conv.getStaff().getId() : null)
                .staffName(conv.getStaff() != null ? conv.getStaff().getName() : null)
                .mode(conv.getMode())
                .status(conv.getStatus())
                .lastCustomerMessageAt(conv.getLastCustomerMessageAt())
                .createdAt(conv.getCreatedAt())
                .updatedAt(conv.getUpdatedAt())
                .unreadCount(unread)
                .lastMessagePreview(lastOpt.map(m -> truncate(m.getContent(), 90)).orElse(""))
                .build();
    }

    private ChatConversationResponse buildDetailedResponse(ChatConversation conv, boolean quickRepliesOnly) {
        ChatConversationResponse base = buildSummaryResponse(conv);
        List<ChatMessage> messages = messageRepository.findByConversationIdOrderBySentAtAsc(conv.getId());
        base.setMessages(messages.stream().map(ChatMessageResponse::fromEntity).toList());
        List<ChatTemplate> templates = templateRepository.findByActiveTrueOrderByDisplayOrderAscTitleAsc();
        base.setQuickReplies(templates.stream()
                .filter(t -> !quickRepliesOnly || Boolean.TRUE.equals(t.getQuickReply()))
                .map(ChatTemplateDto::fromEntity)
                .toList());
        return base;
    }

    private void broadcastMessagesAndInbox(ChatConversation conv, List<ChatMessage> newMessages) {
        if (messagingTemplate == null || conv == null || conv.getId() == null) {
            return;
        }
        try {
            if (newMessages != null) {
                for (ChatMessage msg : newMessages) {
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("type", "CHAT_MESSAGE");
                    payload.put("conversationId", conv.getId().toString());
                    payload.put("mode", conv.getMode());
                    payload.put("status", conv.getStatus());
                    payload.put("staffName", conv.getStaff() != null ? conv.getStaff().getName() : null);
                    payload.put("message", ChatMessageResponse.fromEntity(msg));
                    messagingTemplate.convertAndSend("/topic/chat/conversation/" + conv.getId(), payload);
                }
            }
            broadcastInboxEvent(conv, "CHAT_CONVERSATION_UPDATED");
        } catch (Exception ex) {
            log.debug("Không thể broadcast WebSocket chat: {}", ex.getMessage());
        }
    }

    private void broadcastInboxEvent(ChatConversation conv, String type) {
        if (messagingTemplate == null || conv == null || conv.getId() == null) {
            return;
        }
        try {
            Map<String, Object> staffPayload = new HashMap<>();
            staffPayload.put("type", type);
            staffPayload.put("conversationId", conv.getId().toString());
            staffPayload.put("mode", conv.getMode());
            staffPayload.put("status", conv.getStatus());
            messagingTemplate.convertAndSend("/topic/chat/staff", staffPayload);
        } catch (Exception ex) {
            log.debug("Không thể broadcast WebSocket inbox CSKH: {}", ex.getMessage());
        }
    }
}

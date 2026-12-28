package com.quronest.quronest_backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.quronest.quronest_backend.dto.llm.LLMAssistantChatContextDto;
import com.quronest.quronest_backend.model.AssistantChatContext;
import com.quronest.quronest_backend.model.enums.AssistantChatContextType;
import com.quronest.quronest_backend.model.enums.AssistantChatType;
import com.quronest.quronest_backend.model.table.AssistantChat;
import com.quronest.quronest_backend.model.table.AssistantChatRoom;
import com.quronest.quronest_backend.model.table.DailyTask;
import com.quronest.quronest_backend.model.table.User;
import com.quronest.quronest_backend.model.table.UserJourney;
import com.quronest.quronest_backend.repository.AssistantChatRepository;
import com.quronest.quronest_backend.repository.DailyTaskRepository;
import com.quronest.quronest_backend.utils.JsonUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LLMContextServiceTest {

    private UserService userService;
    private UserJourneyService userJourneyService;
    private DailyTaskRepository dailyTaskRepository;
    private AssistantChatRepository assistantChatRepository;
    private LLMContextService llmContextService;

    @BeforeEach
    void setUp() {
        userService = Mockito.mock(UserService.class);
        userJourneyService = Mockito.mock(UserJourneyService.class);
        dailyTaskRepository = Mockito.mock(DailyTaskRepository.class);
        assistantChatRepository = Mockito.mock(AssistantChatRepository.class);
        llmContextService = new LLMContextService(
                userService,
                userJourneyService,
                dailyTaskRepository,
                assistantChatRepository
        );
    }

    @Test
    void testGetAssistantChatContextFetchesLastFourChatsInChronologicalOrder() {
        User user = new User();
        user.setId(UUID.randomUUID());
        when(userJourneyService.getUserCurrentJourney(user)).thenReturn(new UserJourney());

        AssistantChatRoom room = new AssistantChatRoom(user);
        room.setId(UUID.randomUUID());
        room.setChatSummary("Discussed BFS and DFS basics.");

        AssistantChat c4 = createChat(room, user, AssistantChatType.ASSISTANT, "Fourth message");
        AssistantChat c3 = createChat(room, user, AssistantChatType.USER, "Third message");
        AssistantChat cBlank = createChat(room, user, AssistantChatType.ASSISTANT, "   ");
        AssistantChat c1 = createChat(room, user, AssistantChatType.USER, "First message");

        when(assistantChatRepository.findTop4ByChatRoomAndUserAndMessageIsNotNullOrderByCreationTimestampDesc(room, user))
                .thenReturn(List.of(c4, c3, cBlank, c1));

        LLMAssistantChatContextDto result = llmContextService.getAssistantChatContext(user, room, null, "New prompt");

        assertEquals("New prompt", result.getUserPrompt());
        assertEquals("Discussed BFS and DFS basics.", result.getChatSummary());
        assertEquals(3, result.getChatHistory().size());
        assertEquals(c1.getId(), result.getChatHistory().get(0).getId());
        assertEquals(AssistantChatType.USER, result.getChatHistory().get(0).getType());
        assertEquals("First message", result.getChatHistory().get(0).getMessage());
        assertEquals(c3.getId(), result.getChatHistory().get(1).getId());
        assertEquals("Third message", result.getChatHistory().get(1).getMessage());
        assertEquals(c4.getId(), result.getChatHistory().get(2).getId());
        assertEquals("Fourth message", result.getChatHistory().get(2).getMessage());
    }

    @Test
    void testGetAssistantChatContextSkipsHistoryLookupWhenRoomIsNull() {
        User user = new User();
        user.setId(UUID.randomUUID());
        when(userJourneyService.getUserCurrentJourney(user)).thenReturn(new UserJourney());

        LLMAssistantChatContextDto result = llmContextService.getAssistantChatContext(user, null, List.of(), "Hello");

        assertTrue(result.getChatHistory().isEmpty());
        assertNull(result.getChatSummary());
        verify(assistantChatRepository, never())
                .findTop4ByChatRoomAndUserAndMessageIsNotNullOrderByCreationTimestampDesc(any(), any());
    }

    @Test
    void testGetAssistantChatContextFetchesAskChatWithoutMutatingInputContext() {
        User user = new User();
        user.setId(UUID.randomUUID());
        when(userJourneyService.getUserCurrentJourney(user)).thenReturn(new UserJourney());

        AssistantChatRoom room = new AssistantChatRoom(user);
        room.setId(UUID.randomUUID());

        UUID askChatId = UUID.randomUUID();
        UUID missingAskChatId = UUID.randomUUID();
        UUID blankAskChatId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        AssistantChat referencedChat = createChat(room, user, AssistantChatType.ASSISTANT, "Full referenced answer");
        referencedChat.setId(askChatId);
        AssistantChat blankChat = createChat(room, user, AssistantChatType.ASSISTANT, "");
        blankChat.setId(blankAskChatId);

        when(assistantChatRepository.findByIdAndUser(askChatId, user)).thenReturn(referencedChat);
        when(assistantChatRepository.findByIdAndUser(missingAskChatId, user)).thenReturn(null);
        when(assistantChatRepository.findByIdAndUser(blankAskChatId, user)).thenReturn(blankChat);

        DailyTask task = new DailyTask();
        task.setId(taskId);
        task.setTitle("Trees practice");
        when(dailyTaskRepository.findByIdAndUser(taskId, user)).thenReturn(task);

        AssistantChatContext askCtx = new AssistantChatContext(
                AssistantChatContextType.ASK_CHAT,
                "quoted snippet",
                null,
                askChatId
        );
        AssistantChatContext duplicateAskCtx = new AssistantChatContext(
                AssistantChatContextType.ASK_CHAT,
                null,
                null,
                askChatId
        );
        AssistantChatContext missingAskCtx = new AssistantChatContext(
                AssistantChatContextType.ASK_CHAT,
                null,
                null,
                missingAskChatId
        );
        AssistantChatContext blankAskCtx = new AssistantChatContext(
                AssistantChatContextType.ASK_CHAT,
                null,
                null,
                blankAskChatId
        );
        AssistantChatContext taskCtx = new AssistantChatContext(
                AssistantChatContextType.TASK,
                null,
                taskId,
                null
        );

        LLMAssistantChatContextDto result = llmContextService.getAssistantChatContext(
                user,
                room,
                List.of(askCtx, duplicateAskCtx, missingAskCtx, blankAskCtx, taskCtx),
                "Can you elaborate?"
        );

        assertEquals(1, result.getAskChatContexts().size());
        assertEquals(askChatId, result.getAskChatContexts().get(0).getId());
        assertEquals(AssistantChatType.ASSISTANT, result.getAskChatContexts().get(0).getType());
        assertEquals("Full referenced answer", result.getAskChatContexts().get(0).getMessage());
        assertEquals("quoted snippet", askCtx.getContextText());
        assertEquals(1, result.getTaskContexts().size());
        assertEquals("Trees practice", result.getTaskContexts().get(0).getTitle());
        verify(assistantChatRepository, times(1)).findByIdAndUser(askChatId, user);
    }

    @Test
    void testJsonSerializationIncludesNewSnakeCaseFields() throws Exception {
        UUID askChatId = UUID.randomUUID();
        AssistantChatContext ctx = new AssistantChatContext(
                AssistantChatContextType.ASK_CHAT,
                "snippet",
                null,
                askChatId
        );
        AssistantChat chat = createChat(null, null, AssistantChatType.USER, "Prior question");

        LLMAssistantChatContextDto dto = new LLMAssistantChatContextDto();
        dto.setUserPrompt("Follow up");
        dto.setChatContexts(List.of(ctx));
        dto.setAskChatContexts(List.of(new com.quronest.quronest_backend.dto.llm.LLMAssistantChatMessageDto(chat)));
        dto.setChatHistory(List.of(new com.quronest.quronest_backend.dto.llm.LLMAssistantChatMessageDto(chat)));
        dto.setChatSummary("Room summary text");

        JsonNode json = JsonUtils.readTree(JsonUtils.toJson(dto));
        assertEquals(askChatId.toString(), json.get("chat_contexts").get(0).get("ask_chat_id").asText());
        assertEquals("Prior question", json.get("ask_chat_contexts").get(0).get("message").asText());
        assertEquals("USER", json.get("chat_history").get(0).get("type").asText());
        assertEquals("Prior question", json.get("chat_history").get(0).get("message").asText());
        assertEquals("Room summary text", json.get("chat_summary").asText());
    }

    private AssistantChat createChat(AssistantChatRoom room, User user, AssistantChatType type, String message) {
        AssistantChat chat = new AssistantChat(room, user, type, null, message);
        chat.setId(UUID.randomUUID());
        return chat;
    }
}

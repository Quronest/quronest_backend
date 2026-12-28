package com.quronest.quronest_backend.service;

import com.quronest.quronest_backend.dto.llm.LLMAssistantChatContextDto;
import com.quronest.quronest_backend.dto.llm.LLMAssistantChatMessageDto;
import com.quronest.quronest_backend.dto.llm.LLMTaskContextDto;
import com.quronest.quronest_backend.dto.llm.LLMUserContextDto;
import com.quronest.quronest_backend.model.AssistantChatContext;
import com.quronest.quronest_backend.model.enums.AssistantChatContextType;
import com.quronest.quronest_backend.model.table.AssistantChat;
import com.quronest.quronest_backend.model.table.AssistantChatRoom;
import com.quronest.quronest_backend.model.table.DailyTask;
import com.quronest.quronest_backend.model.table.User;
import com.quronest.quronest_backend.model.table.UserJourney;
import com.quronest.quronest_backend.repository.AssistantChatRepository;
import com.quronest.quronest_backend.repository.DailyTaskRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class LLMContextService {
    private final UserService userService;
    private final UserJourneyService userJourneyService;
    private final DailyTaskRepository dailyTaskRepository;
    private final AssistantChatRepository assistantChatRepository;

    public LLMContextService(UserService userService, UserJourneyService userJourneyService,
                             DailyTaskRepository dailyTaskRepository,
                             AssistantChatRepository assistantChatRepository) {
        this.userService = userService;
        this.userJourneyService = userJourneyService;
        this.dailyTaskRepository = dailyTaskRepository;
        this.assistantChatRepository = assistantChatRepository;
    }

    public LLMUserContextDto getCurrentUserContext() {
        User user = userService.getAuthenticatedUser();
        return getUserContext(user);
    }

    public LLMUserContextDto getUserContext(UserJourney journey) {
        return new LLMUserContextDto(journey);
    }

    public LLMUserContextDto getUserContext(User user) {
        UserJourney journey = userJourneyService.getUserCurrentJourney(user);
        return getUserContext(journey);
    }

    public LLMAssistantChatContextDto getAssistantChatContext(User user,
                                                              AssistantChatRoom chatRoom,
                                                              List<AssistantChatContext> assistantChatContexts,
                                                              String userPrompt) {
        LLMUserContextDto userContextDto = getUserContext(user);
        List<LLMTaskContextDto> taskContextDtos = new ArrayList<>();
        List<LLMAssistantChatMessageDto> askChatContextDtos = new ArrayList<>();
        Set<UUID> seenAskChatIds = new HashSet<>();

        if (assistantChatContexts != null) {
            for (AssistantChatContext chatContext : assistantChatContexts) {
                if (chatContext == null || chatContext.getContextType() == null) {
                    continue;
                }
                if (chatContext.getContextType() == AssistantChatContextType.TASK
                        && chatContext.getTaskId() != null) {
                    DailyTask task = dailyTaskRepository.findByIdAndUser(chatContext.getTaskId(), user);
                    if (task != null) {
                        taskContextDtos.add(new LLMTaskContextDto(task));
                    }
                } else if (chatContext.getContextType() == AssistantChatContextType.ASK_CHAT
                        && chatContext.getAskChatId() != null
                        && seenAskChatIds.add(chatContext.getAskChatId())) {
                    AssistantChat askChat = assistantChatRepository.findByIdAndUser(chatContext.getAskChatId(), user);
                    if (askChat != null && askChat.getMessage() != null && !askChat.getMessage().isBlank()) {
                        askChatContextDtos.add(new LLMAssistantChatMessageDto(askChat));
                    }
                }
            }
        }

        List<LLMAssistantChatMessageDto> chatHistoryDtos = getRecentChatHistory(chatRoom, user);
        String chatSummary = chatRoom != null ? chatRoom.getChatSummary() : null;

        return new LLMAssistantChatContextDto(
                userPrompt,
                assistantChatContexts,
                askChatContextDtos,
                chatHistoryDtos,
                chatSummary,
                userContextDto,
                taskContextDtos
        );
    }

    private List<LLMAssistantChatMessageDto> getRecentChatHistory(AssistantChatRoom chatRoom, User user) {
        if (chatRoom == null) {
            return new ArrayList<>();
        }
        List<AssistantChat> recentChats = new ArrayList<>(
                assistantChatRepository.findTop4ByChatRoomAndUserAndMessageIsNotNullOrderByCreationTimestampDesc(
                        chatRoom, user)
        );
        Collections.reverse(recentChats);

        List<LLMAssistantChatMessageDto> history = new ArrayList<>();
        for (AssistantChat chat : recentChats) {
            if (chat.getMessage() != null && !chat.getMessage().isBlank()) {
                history.add(new LLMAssistantChatMessageDto(chat));
            }
        }
        return history;
    }
}

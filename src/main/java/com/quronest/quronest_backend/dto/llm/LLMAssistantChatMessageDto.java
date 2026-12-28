package com.quronest.quronest_backend.dto.llm;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.quronest.quronest_backend.model.enums.AssistantChatType;
import com.quronest.quronest_backend.model.table.AssistantChat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LLMAssistantChatMessageDto {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("type")
    private AssistantChatType type;

    @JsonProperty("message")
    private String message;

    public LLMAssistantChatMessageDto(AssistantChat chat) {
        if (chat != null) {
            this.id = chat.getId();
            this.type = chat.getType();
            this.message = chat.getMessage();
        }
    }
}

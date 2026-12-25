package com.quronest.quronest_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.quronest.quronest_backend.model.enums.AssistantActionState;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@JsonIgnoreProperties(ignoreUnknown = true)
public class AssistantChatAction {
    @JsonProperty("action_id")
    private UUID actionId;

    @JsonProperty("action_state")
    private AssistantActionState actionState;

    @JsonProperty("action_title")
    private String actionTitle;

    @JsonProperty("tool_name")
    private String toolName;

    @JsonProperty("error")
    private String error;
}

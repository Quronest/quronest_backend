package com.quronest.quronest_backend.controller;

import com.quronest.quronest_backend.config.Urls;
import com.quronest.quronest_backend.dto.AssistantAskDto;
import com.quronest.quronest_backend.dto.AssistantChatDto;
import com.quronest.quronest_backend.dto.AssistantChatRoomDto;
import com.quronest.quronest_backend.dto.BooleanDto;
import com.quronest.quronest_backend.service.AssistantService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.UUID;

@RestController
@RequestMapping(Urls.API_BASE_URL + "/assistant")
public class AssistantChatController {
    private final AssistantService assistantService;

    public AssistantChatController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping(value = "/chats/new", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<String>>> createNewAssistantChat(
            @Valid @RequestBody AssistantAskDto assistantAskDto) {
        Flux<ServerSentEvent<String>> stream = assistantService.askAssistant(assistantAskDto)
                .map(data -> ServerSentEvent.builder(data).build());

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(stream);
    }

    @GetMapping("/chats/{roomId}")
    public Page<AssistantChatDto> getAssistantChats(
            @PathVariable UUID roomId,
            @PageableDefault(size = 20, sort = "creationTimestamp", direction = Sort.Direction.ASC) Pageable pageable) {
        return assistantService.getAssistantChats(roomId, pageable);
    }

    @GetMapping("/rooms")
    public Page<AssistantChatRoomDto> getAssistantChatRooms(
            @PageableDefault(size = 20, sort = "updateTimestamp", direction = Sort.Direction.DESC) Pageable pageable) {
        return assistantService.getAssistantChatRooms(pageable);
    }

    @DeleteMapping("/rooms/{roomId}")
    public BooleanDto deleteAssistantChatRoom(@PathVariable UUID roomId) {
        return assistantService.deleteAssistantChatRoom(roomId);
    }
}

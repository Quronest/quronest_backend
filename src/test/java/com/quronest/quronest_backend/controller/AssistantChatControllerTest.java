package com.quronest.quronest_backend.controller;

import com.quronest.quronest_backend.dto.AssistantAskDto;
import com.quronest.quronest_backend.dto.AssistantChatDto;
import com.quronest.quronest_backend.dto.AssistantChatRoomDto;
import com.quronest.quronest_backend.dto.BooleanDto;
import com.quronest.quronest_backend.service.AssistantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class AssistantChatControllerTest {

    private AssistantService assistantService;
    private AssistantChatController assistantChatController;

    @BeforeEach
    void setUp() {
        assistantService = Mockito.mock(AssistantService.class);
        assistantChatController = new AssistantChatController(assistantService);
    }

    @Test
    void testCreateNewAssistantChat() {
        AssistantAskDto askDto = new AssistantAskDto();
        askDto.setMessage("Hello");
        askDto.setContexts(new ArrayList<>());

        when(assistantService.askAssistant(askDto)).thenReturn(Flux.just("chunk1", "chunk2"));

        ResponseEntity<Flux<ServerSentEvent<String>>> response = assistantChatController.createNewAssistantChat(askDto);
        assertEquals(MediaType.TEXT_EVENT_STREAM, response.getHeaders().getContentType());
        assertEquals("no-cache, no-transform", response.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL));
        assertEquals("no", response.getHeaders().getFirst("X-Accel-Buffering"));
        assertNotNull(response.getBody());

        List<String> collected = response.getBody()
                .map(ServerSentEvent::data)
                .collectList()
                .block();

        assertNotNull(collected);
        assertEquals(2, collected.size());
        assertEquals("chunk1", collected.get(0));
        assertEquals("chunk2", collected.get(1));

        verify(assistantService, times(1)).askAssistant(askDto);
    }

    @Test
    void testGetAssistantChats() {
        UUID roomId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);

        AssistantChatDto chatDto = new AssistantChatDto();
        chatDto.setMessage("Hello response");
        Page<AssistantChatDto> mockPage = new PageImpl<>(List.of(chatDto));

        when(assistantService.getAssistantChats(roomId, pageable)).thenReturn(mockPage);

        Page<AssistantChatDto> result = assistantChatController.getAssistantChats(roomId, pageable);
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Hello response", result.getContent().get(0).getMessage());

        verify(assistantService, times(1)).getAssistantChats(roomId, pageable);
    }

    @Test
    void testGetAssistantChatRooms() {
        Pageable pageable = PageRequest.of(0, 20);

        AssistantChatRoomDto roomDto = new AssistantChatRoomDto();
        roomDto.setId(UUID.randomUUID());
        roomDto.setTitle("Java Basics");
        Page<AssistantChatRoomDto> mockPage = new PageImpl<>(List.of(roomDto));

        when(assistantService.getAssistantChatRooms(pageable)).thenReturn(mockPage);

        Page<AssistantChatRoomDto> result = assistantChatController.getAssistantChatRooms(pageable);
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Java Basics", result.getContent().get(0).getTitle());

        verify(assistantService, times(1)).getAssistantChatRooms(pageable);
    }

    @Test
    void testDeleteAssistantChatRoom() {
        UUID roomId = UUID.randomUUID();
        when(assistantService.deleteAssistantChatRoom(roomId)).thenReturn(new BooleanDto(true));

        BooleanDto result = assistantChatController.deleteAssistantChatRoom(roomId);
        assertNotNull(result);
        assertEquals(true, result.isStatus());

        verify(assistantService, times(1)).deleteAssistantChatRoom(roomId);
    }
}

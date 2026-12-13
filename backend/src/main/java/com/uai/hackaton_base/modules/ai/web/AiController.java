package com.uai.hackaton_base.modules.ai.web;

import com.uai.hackaton_base.modules.ai.application.AiSettings;
import com.uai.hackaton_base.modules.ai.application.AssistantService;
import com.uai.hackaton_base.modules.ai.application.ExtractionService;
import com.uai.hackaton_base.modules.ai.application.dto.AiStatus;
import com.uai.hackaton_base.modules.ai.application.dto.ChatReply;
import com.uai.hackaton_base.modules.ai.application.dto.ChatRequest;
import com.uai.hackaton_base.modules.ai.application.dto.ItemDraft;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * Inteligencia artificial:
 *   GET    /api/ai/status                  ¿está configurada la IA?
 *   POST   /api/ai/chat                    respuesta completa
 *   POST   /api/ai/chat/stream             respuesta por partes (Server-Sent Events)
 *   DELETE /api/ai/chat/{conversationId}   olvidar una conversación
 *   POST   /api/ai/extract/item            leer una foto o PDF y devolver un borrador de Item
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class AiController {

    private final AssistantService assistantService;
    private final ExtractionService extractionService;
    private final AiSettings aiSettings;

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<AiStatus>> status() {
        return ResponseEntity.ok(ApiResponse.ok(aiSettings.status()));
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<ChatReply>> chat(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChatRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(assistantService.chat(user, request)));
    }

    /**
     * Eventos que recibe el frontend:
     *   start {conversationId}  ->  token {text} (muchos)  ->  done {}
     *   o bien: error {message}
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Map<String, String>>> chatStream(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChatRequest request
    ) {
        String conversationId = assistantService.resolveConversationId(request.conversationId());

        Flux<ServerSentEvent<Map<String, String>>> tokens = assistantService
                .stream(user, conversationId, request.message())
                .map(text -> event("token", Map.of("text", text)));

        return Flux.concat(
                        Flux.just(event("start", Map.of("conversationId", conversationId))),
                        tokens,
                        Flux.just(event("done", Map.<String, String>of())))
                .onErrorResume(ex -> Flux.just(event("error", Map.of("message", ex.getMessage()))));
    }

    @DeleteMapping("/chat/{conversationId}")
    public ResponseEntity<ApiResponse<Void>> clear(@AuthenticationPrincipal User user, @PathVariable String conversationId) {
        assistantService.clear(user, conversationId);
        return ResponseEntity.ok(ApiResponse.ok("Conversación borrada", null));
    }

    @PostMapping(value = "/extract/item", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ItemDraft>> extractItem(@RequestPart("file") MultipartFile file) {
        ItemDraft draft = extractionService.extract(file, ItemDraft.class,
                "Lee el archivo y propón un item: un nombre corto y una descripción con los datos más relevantes.");
        return ResponseEntity.ok(ApiResponse.ok("Datos leídos del archivo", draft));
    }

    private static ServerSentEvent<Map<String, String>> event(String name, Map<String, String> data) {
        return ServerSentEvent.<Map<String, String>>builder().event(name).data(data).build();
    }
}

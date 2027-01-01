package org.example.analyticsservice.controllers;

import org.example.analyticsservice.services.AnalyticsService;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/analytics")
public class AnalyticsRestController {
    private final AnalyticsService analyticsService;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public AnalyticsRestController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    // Statistiques à l'instant t
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return analyticsService.snapshot();
    }

    // Temps réel : Server-Sent Events, le navigateur reçoit les stats toutes les secondes
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() throws IOException {
        SseEmitter emitter = new SseEmitter(0L); // pas de timeout
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        emitter.send(SseEmitter.event().name("stats").data(analyticsService.snapshot()));
        return emitter;
    }

    @Scheduled(fixedRate = 1000)
    public void broadcast() {
        if (emitters.isEmpty()) return;
        Map<String, Object> snapshot = analyticsService.snapshot();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("stats").data(snapshot));
            } catch (Exception e) {
                emitters.remove(emitter);
            }
        }
    }
}

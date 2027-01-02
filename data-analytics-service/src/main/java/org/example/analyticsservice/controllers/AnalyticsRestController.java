package org.example.analyticsservice.controllers;

import org.example.analyticsservice.model.AccountTotals;
import org.example.analyticsservice.streams.AnalyticsQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/analytics")
public class AnalyticsRestController {
    private final AnalyticsQueryService queryService;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public AnalyticsRestController(AnalyticsQueryService queryService) {
        this.queryService = queryService;
    }

    // Statistiques de la banque à l'instant t
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return queryService.snapshot();
    }

    // Totaux des débits et crédits par compte, sur une période (ex. ?debut=2027-01-01&fin=2027-01-31)
    @GetMapping("/comptes")
    public List<AccountTotals> totalsByAccount(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return queryService.totalsByAccount(debut, fin);
    }

    // Temps réel : Server-Sent Events, le navigateur reçoit les stats toutes les secondes
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() throws IOException {
        SseEmitter emitter = new SseEmitter(0L); // pas de timeout
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        emitter.send(SseEmitter.event().name("stats").data(queryService.snapshot()));
        return emitter;
    }

    @Scheduled(fixedRate = 1000)
    public void broadcast() {
        if (emitters.isEmpty()) return;
        Map<String, Object> snapshot = queryService.snapshot();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("stats").data(snapshot));
            } catch (Exception e) {
                emitters.remove(emitter);
            }
        }
    }
}

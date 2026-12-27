package com.tomato.live.controller;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders")
public class OrderTrackingController {

    private final Map<String, CopyOnWriteArrayList<SseEmitter>> clients =
            new java.util.concurrent.ConcurrentHashMap<>();

    @GetMapping(value = "/{id}/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter trackOrder(@PathVariable String id) {

        SseEmitter emitter = new SseEmitter(0L);

        clients.computeIfAbsent(id,
                key -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> clients.get(id).remove(emitter));
        emitter.onTimeout(() -> clients.get(id).remove(emitter));

        return emitter;
    }

    @PostMapping("/{id}/stream/update")
    public String sendUpdate(
            @PathVariable String id,
            @RequestBody Map<String, Object> update) {

        var emitters = clients.get(id);

        if (emitters != null) {
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(
                            SseEmitter.event()
                                    .name("order-update")
                                    .data(update)
                    );
                } catch (IOException e) {
                    emitter.completeWithError(e);
                    emitters.remove(emitter);
                }
            }
        }

        return "Update sent successfully";
    }
}
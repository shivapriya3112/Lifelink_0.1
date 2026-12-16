package com.lifelink.controller;

import com.lifelink.dto.Dtos.NotificationDto;
import com.lifelink.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notifications;
    private final CurrentUser current;

    @GetMapping("/me")
    public List<NotificationDto> mine() { return notifications.mine(current.get()); }

    @PutMapping("/read-all")
    public Map<String, String> readAll() {
        notifications.markAllRead(current.get());
        return Map.of("message", "All notifications marked as read.");
    }

    @PutMapping("/{id}/read")
    public Map<String, String> read(@PathVariable Long id) {
        notifications.markRead(id, current.get());
        return Map.of("message", "Marked as read.");
    }
}

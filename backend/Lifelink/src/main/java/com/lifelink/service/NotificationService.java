package com.lifelink.service;

import com.lifelink.dto.Dtos.NotificationDto;
import com.lifelink.entity.*;
import com.lifelink.exception.ApiException;
import com.lifelink.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repo;

    /** Must be called inside the caller's transaction so it commits or rolls back with the status change. */
    public void notify(User to, BloodRequest request, String message) {
        Notification n = new Notification();
        n.setRecipient(to);
        n.setRequest(request);
        n.setMessage(message.length() > 500 ? message.substring(0, 500) : message);
        repo.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> mine(User u) {
        return repo.findTop100ByRecipientOrderByCreatedAtDesc(u).stream()
                .map(n -> new NotificationDto(n.getId(), n.getRequest() == null ? null : n.getRequest().getId(),
                        n.getMessage(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void markRead(Long id, User u) {
        Notification n = repo.findById(id)
                .filter(x -> x.getRecipient() != null
                    && x.getRecipient().getId().equals(u.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));
        n.setRead(true);
    }

    @Transactional
    public void markAllRead(User u) {
        repo.findByRecipientAndReadFalse(u).forEach(n -> n.setRead(true));
    }
}

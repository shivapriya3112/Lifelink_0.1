package com.lifelink.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "request_status_history")
@Getter @Setter @NoArgsConstructor
public class RequestStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "request_id")
    private BloodRequest request;
    @ManyToOne(optional = false) @JoinColumn(name = "changed_by")
    private User changedBy;
    @Enumerated(EnumType.STRING)
    private RequestStatus oldStatus;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private RequestStatus newStatus;
    @Column(length = 500)
    private String remarks;
    private LocalDateTime createdAt = LocalDateTime.now();
}

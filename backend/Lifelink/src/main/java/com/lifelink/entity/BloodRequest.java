package com.lifelink.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "blood_requests", indexes = @Index(columnList = "requester_id,status,created_at"))
@Getter @Setter @NoArgsConstructor
public class BloodRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, length = 30)
    private String reference;
    @ManyToOne(optional = true)
    @JoinColumn(name = "requester_id", nullable = true)
    private User requester;
    @Column(nullable = false, length = 5)
    private String bloodGroup;
    @Column(nullable = false)
    private int unitsRequired;
    @Column(nullable = false, length = 30)
    private String urgency;
    @Column(nullable = false, length = 160)
    private String hospitalName;
    @Column(nullable = false, length = 100)
    private String hospitalCity;
    @Column(nullable = false, length = 20)
    private String contactNumber;
    @Column(length = 1000)
    private String additionalInformation;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private RequestStatus status = RequestStatus.PENDING;
    @Column(length = 500)
    private String adminRemark;
    @ManyToOne @JoinColumn(name = "reviewed_by")
    private User reviewedBy;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    void touch() { updatedAt = LocalDateTime.now(); }
}

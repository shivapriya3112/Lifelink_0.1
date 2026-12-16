package com.lifelink.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "donor_profiles", indexes = @Index(columnList = "blood_group,city,availability"))
@Getter @Setter @NoArgsConstructor
public class DonorProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", unique = true)
    private User user;
    private Integer age;
    @Column(length = 30)
    private String gender;
    @Column(nullable = false, length = 5)
    private String bloodGroup;
    @Column(nullable = false, length = 100)
    private String city;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Availability availability = Availability.AVAILABLE;
    private Boolean donatedBefore;
    private LocalDate lastDonationDate;
    @Column(nullable = false)
    private boolean consentToContact;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ProfileStatus profileStatus = ProfileStatus.ACTIVE;
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    void touch() { updatedAt = LocalDateTime.now(); }
}

package com.lifelink.dto;

import com.lifelink.entity.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @Pattern(regexp = "^$|^[0-9+\\-\\s]{7,20}$", message = "Enter a valid phone number") String phone,
            @NotBlank @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters") String password,
            @AssertTrue(message = "You must accept the privacy notice") boolean consent) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record UserDto(Long id, String fullName, String email, String phone, Role role) {}

    public record DonorProfileRequest(
            @NotNull(message = "Enter your age")
            @Min(value = 18, message = "Donors must be 18 to 65 years old")
            @Max(value = 65, message = "Donors must be 18 to 65 years old") Integer age,
            @Size(max = 30) String gender,
            @NotBlank @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Choose a valid blood group") String bloodGroup,
            @NotBlank @Size(max = 100) String city,
            @NotNull(message = "Choose your availability") Availability availability,
            Boolean donatedBefore,
            @PastOrPresent(message = "Date cannot be in the future") LocalDate lastDonationDate,
            boolean consentToContact) {}

    public record DonorProfileDto(Long id, Integer age, String gender, String bloodGroup, String city,
            Availability availability, Boolean donatedBefore, LocalDate lastDonationDate,
            boolean consentToContact, ProfileStatus profileStatus) {}

    public record PublicDonorDto(String name, String bloodGroup, String city, Availability availability) {}

    public record AdminDonorDto(Long id, String fullName, String email, String phone, String bloodGroup,
            String city, Availability availability, ProfileStatus profileStatus, boolean consentToContact) {}

    public record BloodRequestCreate(
            @NotBlank @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Choose a valid blood group") String bloodGroup,
            @NotNull(message = "Enter the units required") @Min(1) @Max(10) Integer unitsRequired,
            @NotBlank @Pattern(regexp = "^(NORMAL|URGENT|CRITICAL)$", message = "Choose NORMAL, URGENT or CRITICAL") String urgency,
            @NotBlank @Size(max = 160) String hospitalName,
            @NotBlank @Size(max = 100) String hospitalCity,
            @NotBlank @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Enter a valid contact number") String contactNumber,
            @Size(max = 1000) String additionalInformation) {}

    public record HistoryDto(RequestStatus oldStatus, RequestStatus newStatus, String remarks,
            String changedBy, LocalDateTime createdAt) {}

    public record BloodRequestDto(Long id, String reference, String bloodGroup, int unitsRequired, String urgency,
            String hospitalName, String hospitalCity, String contactNumber, String additionalInformation,
            RequestStatus status, String adminRemark, LocalDateTime createdAt, LocalDateTime updatedAt,
            String requesterName, String requesterEmail, List<HistoryDto> history) {}

    public record DecisionRequest(@Size(max = 500) String remark) {}

    public record NotificationDto(Long id, Long requestId, String message, boolean read, LocalDateTime createdAt) {}

    public record StatsDto(long members, long donors, long requests, long pending, long approved,
            long rejected, long fulfilled, long cancelled) {}

    public record PageDto<T>(List<T> content, long totalElements, int totalPages) {}
}

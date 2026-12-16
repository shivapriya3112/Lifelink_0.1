package com.lifelink.controller;

import com.lifelink.dto.Dtos.*;
import com.lifelink.entity.*;
import com.lifelink.repository.*;
import com.lifelink.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final UserRepository users;
    private final DonorProfileRepository profiles;
    private final BloodRequestRepository requests;
    private final RequestService requestService;
    private final DonorService donorService;
    private final CurrentUser current;

    @GetMapping("/stats")
    public StatsDto stats() {
        return new StatsDto(users.countByRole(Role.MEMBER), profiles.count(), requests.count(),
                requests.countByStatus(RequestStatus.PENDING), requests.countByStatus(RequestStatus.APPROVED),
                requests.countByStatus(RequestStatus.REJECTED), requests.countByStatus(RequestStatus.FULFILLED),
                requests.countByStatus(RequestStatus.CANCELLED));
    }

    @GetMapping("/requests")
    public PageDto<BloodRequestDto> list(@RequestParam(required = false) RequestStatus status,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return requestService.adminList(status, page, size);
    }

    @PutMapping("/requests/{id}/approve")
    public BloodRequestDto approve(@PathVariable Long id, @RequestBody(required = false) DecisionRequest b) {
        return requestService.transition(id, current.get(), RequestStatus.APPROVED, b == null ? null : b.remark());
    }

    @PutMapping("/requests/{id}/reject")
    public BloodRequestDto reject(@PathVariable Long id, @RequestBody(required = false) DecisionRequest b) {
        return requestService.transition(id, current.get(), RequestStatus.REJECTED, b == null ? null : b.remark());
    }

    @PutMapping("/requests/{id}/fulfill")
    public BloodRequestDto fulfill(@PathVariable Long id, @RequestBody(required = false) DecisionRequest b) {
        return requestService.transition(id, current.get(), RequestStatus.FULFILLED, b == null ? null : b.remark());
    }

    @GetMapping("/donors")
    public PageDto<AdminDonorDto> donors(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return donorService.adminList(page, size);
    }

    @PutMapping("/donors/{id}/activate")
    public Map<String, String> activate(@PathVariable Long id) {
        donorService.setStatus(id, ProfileStatus.ACTIVE);
        return Map.of("message", "Donor profile activated.");
    }

    @PutMapping("/donors/{id}/deactivate")
    public Map<String, String> deactivate(@PathVariable Long id) {
        donorService.setStatus(id, ProfileStatus.INACTIVE);
        return Map.of("message", "Donor profile deactivated.");
    }
}

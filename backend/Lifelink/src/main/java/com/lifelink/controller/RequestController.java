package com.lifelink.controller;

import com.lifelink.dto.Dtos.*;
import com.lifelink.entity.RequestStatus;
import com.lifelink.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class RequestController {
    private final RequestService requests;
    private final CurrentUser current;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BloodRequestDto create(@Valid @RequestBody BloodRequestCreate d) {
        return requests.create(current.get(), d);
    }

    @GetMapping("/my")
    public List<BloodRequestDto> mine() {
        return requests.mine(current.get());
    }

    @GetMapping("/{id}")
    public BloodRequestDto get(@PathVariable Long id) {
        return requests.get(id, current.get());
    }

    @PutMapping("/{id}/cancel")
    public BloodRequestDto cancel(@PathVariable Long id) {
        return requests.transition(id, current.get(), RequestStatus.CANCELLED, null);
    }
}

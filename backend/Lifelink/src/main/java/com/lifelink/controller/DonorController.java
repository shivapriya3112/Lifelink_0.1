package com.lifelink.controller;

import com.lifelink.dto.Dtos.*;
import com.lifelink.entity.Availability;
import com.lifelink.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/donors")
@RequiredArgsConstructor
public class DonorController {
    private final DonorService donors;
    private final CurrentUser current;

    @GetMapping("/search")
    public List<PublicDonorDto> search(@RequestParam(required = false) String bloodGroup,
                                       @RequestParam(required = false) String city,
                                       @RequestParam(required = false) Availability availability) {
        return donors.search(bloodGroup, city, availability);
    }

    @PostMapping("/profile")
    public DonorProfileDto save(@Valid @RequestBody DonorProfileRequest d) {
        return donors.save(current.get(), d);
    }

    @GetMapping("/profile/me")
    public DonorProfileDto mine() {
        return donors.mine(current.get());
    }
}

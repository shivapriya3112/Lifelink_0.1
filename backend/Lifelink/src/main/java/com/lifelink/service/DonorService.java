package com.lifelink.service;

import com.lifelink.dto.Dtos.*;
import com.lifelink.entity.*;
import com.lifelink.exception.ApiException;
import com.lifelink.repository.DonorProfileRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class DonorService {
    private static final Pattern BG = Pattern.compile("^(A|B|AB|O)[+-]$");
    private final DonorProfileRepository profiles;
    private final NotificationService notifications;

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    @Transactional
    public DonorProfileDto save(User u, DonorProfileRequest d) {
        DonorProfile p = profiles.findByUser(u).orElseGet(() -> {
            DonorProfile n = new DonorProfile();
            n.setUser(u);
            return n;
        });
        p.setAge(d.age());
        p.setGender(blank(d.gender()));
        p.setBloodGroup(d.bloodGroup());
        p.setCity(d.city().trim());
        p.setAvailability(d.availability());
        p.setDonatedBefore(d.donatedBefore());
        p.setLastDonationDate(d.lastDonationDate());
        p.setConsentToContact(d.consentToContact());
        return toDto(profiles.save(p));
    }

    @Transactional(readOnly = true)
    public DonorProfileDto mine(User u) {
        return profiles.findByUser(u).map(this::toDto)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No donor profile yet."));
    }

    /** Public search: only active, consenting donors; only non-contact fields are returned. */
    @Transactional(readOnly = true)
    public List<PublicDonorDto> search(String bloodGroup, String city, Availability availability) {
        if (blank(bloodGroup) != null && !BG.matcher(bloodGroup.trim()).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a valid blood group.");
        }
        return shareable(blank(bloodGroup), blank(city), availability, 100).stream()
                .map(p -> new PublicDonorDto(p.getUser().getFullName(), p.getBloodGroup(), p.getCity(), p.getAvailability()))
                .toList();
    }

    private List<DonorProfile> shareable(String bg, String city, Availability av, int limit) {
        Specification<DonorProfile> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("profileStatus"), ProfileStatus.ACTIVE));
            ps.add(cb.isTrue(root.get("consentToContact")));
            if (bg != null) ps.add(cb.equal(root.get("bloodGroup"), bg));
            if (city != null) ps.add(cb.equal(cb.lower(root.get("city")), city.toLowerCase()));
            if (av != null) ps.add(cb.equal(root.get("availability"), av));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return profiles.findAll(spec, PageRequest.of(0, limit, Sort.by("id"))).getContent();
    }

    /** Called from the approval transaction: notifies matching, available donors in the hospital city. */
    public void alertMatching(BloodRequest r) {
        for (DonorProfile p : shareable(r.getBloodGroup(), r.getHospitalCity().trim(), Availability.AVAILABLE, 200)) {
            if (p.getUser().getId().equals(r.getRequester().getId())) continue;
            notifications.notify(p.getUser(), r, String.format(
                    "Blood needed: %d unit(s) of %s at %s, %s (%s). Contact: %s.",
                    r.getUnitsRequired(), r.getBloodGroup(), r.getHospitalName(), r.getHospitalCity(),
                    r.getUrgency().toLowerCase(), r.getContactNumber()));
        }
    }

    @Transactional(readOnly = true)
    public PageDto<AdminDonorDto> adminList(int page, int size) {
        Pageable pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "id"));
        Page<DonorProfile> res = profiles.findAll(pg);
        return new PageDto<>(res.getContent().stream().map(p -> new AdminDonorDto(p.getId(), p.getUser().getFullName(),
                p.getUser().getEmail(), p.getUser().getPhone(), p.getBloodGroup(), p.getCity(), p.getAvailability(),
                p.getProfileStatus(), p.isConsentToContact())).toList(), res.getTotalElements(), res.getTotalPages());
    }

    @Transactional
    public void setStatus(Long id, ProfileStatus status) {
        DonorProfile p = profiles.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Donor not found."));
        p.setProfileStatus(status);
    }

    private DonorProfileDto toDto(DonorProfile p) {
        return new DonorProfileDto(p.getId(), p.getAge(), p.getGender(), p.getBloodGroup(), p.getCity(), p.getAvailability(),
                p.getDonatedBefore(), p.getLastDonationDate(), p.isConsentToContact(), p.getProfileStatus());
    }
}

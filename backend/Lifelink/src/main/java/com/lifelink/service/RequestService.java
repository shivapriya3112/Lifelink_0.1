package com.lifelink.service;

import com.lifelink.dto.Dtos.*;
import com.lifelink.entity.*;
import com.lifelink.exception.ApiException;
import com.lifelink.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RequestService {
    private static final Map<RequestStatus, Set<RequestStatus>> ALLOWED = Map.of(
            RequestStatus.PENDING, Set.of(RequestStatus.APPROVED, RequestStatus.REJECTED, RequestStatus.CANCELLED),
            RequestStatus.APPROVED, Set.of(RequestStatus.FULFILLED, RequestStatus.CANCELLED));

    private final BloodRequestRepository requests;
    private final RequestStatusHistoryRepository history;
    private final NotificationService notifications;
    private final DonorService donors;

    @Transactional
    public BloodRequestDto create(User u, BloodRequestCreate d) {
        BloodRequest r = new BloodRequest();
        r.setRequester(u);
        r.setBloodGroup(d.bloodGroup());
        r.setUnitsRequired(d.unitsRequired());
        r.setUrgency(d.urgency());
        r.setHospitalName(d.hospitalName().trim());
        r.setHospitalCity(d.hospitalCity().trim());
        r.setContactNumber(d.contactNumber().trim());
        r.setAdditionalInformation(d.additionalInformation() == null || d.additionalInformation().isBlank()
                ? null : d.additionalInformation().trim());
        r.setStatus(RequestStatus.PENDING);
        r = requests.save(r);
        r.setReference("LL-" + Year.now().getValue() + "-" + String.format("%05d", r.getId()));
        record(r, u, null, RequestStatus.PENDING, "Request submitted");
        return toDto(r, true);
    }

    @Transactional(readOnly = true)
    public List<BloodRequestDto> mine(User u) {
        return requests.findByRequesterOrderByCreatedAtDesc(u).stream().map(r -> toDto(r, true)).toList();
    }

    @Transactional(readOnly = true)
    public BloodRequestDto get(Long id, User u) {
        BloodRequest r = find(id);
        if (u.getRole() != Role.ADMIN &&
        (r.getRequester() == null || !r.getRequester().getId().equals(u.getId()))) {
         throw notFound();
        }
        return toDto(r, true);
    }

    @Transactional(readOnly = true)
    public PageDto<BloodRequestDto> adminList(RequestStatus status, int page, int size) {
        Pageable p = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<BloodRequest> pg = status == null ? requests.findAll(p) : requests.findByStatus(status, p);
        return new PageDto<>(pg.getContent().stream().map(r -> toDto(r, false)).toList(), pg.getTotalElements(), pg.getTotalPages());
    }

    /** Status change, history row and notifications all commit (or roll back) together. */
    @Transactional
    public BloodRequestDto transition(Long id, User actor, RequestStatus to, String remark) {
        BloodRequest r = find(id);
        boolean admin = actor.getRole() == Role.ADMIN;
        boolean owner = r.getRequester() != null
        && r.getRequester().getId().equals(actor.getId());
        if (!admin && !owner) throw notFound();
        if (!admin && to != RequestStatus.CANCELLED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only cancel your own request.");
        }
        if (!ALLOWED.getOrDefault(r.getStatus(), Set.of()).contains(to)) {
            throw new ApiException(HttpStatus.CONFLICT, "A " + r.getStatus() + " request cannot be changed to " + to + ".");
        }
        String note = remark == null || remark.isBlank() ? null : remark.trim();
        if (to == RequestStatus.REJECTED && note == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a reason before rejecting a request.");
        }
        RequestStatus old = r.getStatus();
        r.setStatus(to);
        if (admin) {
            r.setReviewedBy(actor);
            r.setReviewedAt(LocalDateTime.now());
            if (to == RequestStatus.APPROVED || to == RequestStatus.REJECTED) r.setAdminRemark(note);
        }
        record(r, actor, old, to, note != null ? note : (owner && !admin ? "Cancelled by requester" : null));
        if (admin && r.getRequester() != null) {
        notifications.notify(r.getRequester(), r, "Your blood request " + r.getReference() + " is now " + to
            + (note != null ? ". Remark: " + note : "."));
        }
        if (to == RequestStatus.APPROVED) donors.alertMatching(r);
        return toDto(r, true);
    }

    private void record(BloodRequest r, User by, RequestStatus old, RequestStatus now, String remarks) {
        RequestStatusHistory h = new RequestStatusHistory();
        h.setRequest(r);
        h.setChangedBy(by);
        h.setOldStatus(old);
        h.setNewStatus(now);
        h.setRemarks(remarks);
        history.save(h);
    }

    private BloodRequest find(Long id) {
        return requests.findById(id).orElseThrow(RequestService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Request not found.");
    }

    private BloodRequestDto toDto(BloodRequest r, boolean withHistory) {
    User requester = r.getRequester();

    List<HistoryDto> h = withHistory
            ? history.findByRequestOrderByIdAsc(r).stream()
                    .map(x -> new HistoryDto(
                            x.getOldStatus(),
                            x.getNewStatus(),
                            x.getRemarks(),
                            x.getChangedBy() != null
                                    ? x.getChangedBy().getFullName()
                                    : "Unknown",
                            x.getCreatedAt()))
                    .toList()
            : null;

    return new BloodRequestDto(
            r.getId(),
            r.getReference(),
            r.getBloodGroup(),
            r.getUnitsRequired(),
            r.getUrgency(),
            r.getHospitalName(),
            r.getHospitalCity(),
            r.getContactNumber(),
            r.getAdditionalInformation(),
            r.getStatus(),
            r.getAdminRemark(),
            r.getCreatedAt(),
            r.getUpdatedAt(),
            requester != null ? requester.getFullName() : "Requester information unavailable",
            requester != null ? requester.getEmail() : null,
                       h
    );
}
}
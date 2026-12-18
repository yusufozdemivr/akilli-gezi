package com.akilligezi.tour;

import com.akilligezi.security.AuthUser;
import com.akilligezi.tour.TourDtos.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-08 Tur ve seans yönetimi. Yalnızca AGENCY_ADMIN. */
@RestController
@RequestMapping("/api/v1/agency")
@Tag(name = "7. Acenta")
public class AgencyController {

    private final TourService service;

    public AgencyController(TourService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public AgencyInfo me(@AuthenticationPrincipal AuthUser me) {
        return service.agencyInfo(me.id());
    }

    @GetMapping("/tours")
    public List<TourAdmin> tours(@AuthenticationPrincipal AuthUser me) {
        return service.myTours(me.id());
    }

    @PostMapping("/tours")
    @ResponseStatus(HttpStatus.CREATED)
    public TourAdmin create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody TourUpsert r) {
        return service.create(me.id(), r);
    }

    @PutMapping("/tours/{id}")
    public TourAdmin update(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody TourUpsert r) {
        return service.update(me.id(), id, r);
    }

    @PostMapping("/tours/{id}/publish")
    public TourAdmin publish(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return service.publish(me.id(), id);
    }

    @PostMapping("/tours/{id}/unpublish")
    public TourAdmin unpublish(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return service.unpublish(me.id(), id);
    }

    @GetMapping("/tours/{id}/sessions")
    public List<SessionAdmin> sessions(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return service.tourSessions(me.id(), id);
    }

    @PostMapping("/tours/{id}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionAdmin createSession(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                      @Valid @RequestBody SessionCreate r) {
        return service.createSession(me.id(), id, r);
    }

    @GetMapping("/sessions/{id}/bookings")
    public List<SessionBooking> sessionBookings(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return service.sessionBookings(me.id(), id);
    }

    @GetMapping("/guides")
    public List<GuideDto> guides(@AuthenticationPrincipal AuthUser me) {
        return service.agencyGuides(me.id());
    }

    @PostMapping("/guides")
    @ResponseStatus(HttpStatus.CREATED)
    public GuideDto createGuide(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody GuideCreate r) {
        return service.createGuide(me.id(), r);
    }
}

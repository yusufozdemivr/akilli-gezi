package com.akilligezi.place;

import com.akilligezi.place.PlaceDtos.PlaceAdmin;
import com.akilligezi.place.PlaceDtos.PlaceUpsert;
import com.akilligezi.place.PlaceDtos.ReviewRequest;
import com.akilligezi.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-10 İçerik doğrulama. Yalnızca EXPERT rolü. */
@RestController
@RequestMapping("/api/v1/expert/places")
@Tag(name = "6. Uzman - içerik doğrulama")
public class ExpertController {

    private final PlaceService service;

    public ExpertController(PlaceService service) {
        this.service = service;
    }

    @GetMapping("/mine")
    public List<PlaceAdmin> mine(@AuthenticationPrincipal AuthUser me) {
        return service.mine(me.id());
    }

    @GetMapping("/review-queue")
    public List<PlaceAdmin> queue(@AuthenticationPrincipal AuthUser me) {
        return service.reviewQueue(me.id());
    }

    @GetMapping("/{id}")
    public PlaceAdmin detail(@PathVariable Long id) {
        return service.adminDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlaceAdmin create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody PlaceUpsert r) {
        return service.create(me.id(), r);
    }

    @PutMapping("/{id}")
    public PlaceAdmin update(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody PlaceUpsert r) {
        return service.update(me.id(), id, r);
    }

    @PostMapping("/{id}/submit")
    public PlaceAdmin submit(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return service.submit(me.id(), id);
    }

    @PostMapping("/{id}/reviews")
    public PlaceAdmin review(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody ReviewRequest r) {
        return service.review(me.id(), id, r);
    }
}

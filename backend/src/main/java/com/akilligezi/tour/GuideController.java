package com.akilligezi.tour;

import com.akilligezi.security.AuthUser;
import com.akilligezi.tour.TourDtos.SessionAdmin;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/guide")
@Tag(name = "8. Rehber")
public class GuideController {

    private final TourService service;

    public GuideController(TourService service) {
        this.service = service;
    }

    @GetMapping("/sessions")
    public List<SessionAdmin> sessions(@AuthenticationPrincipal AuthUser me) {
        return service.guideSessions(me.id());
    }
}

package com.akilligezi.route;

import com.akilligezi.route.RouteDtos.*;
import com.akilligezi.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/routes")
@Tag(name = "5. Rota motoru")
public class RouteController {

    private final RouteService service;

    public RouteController(RouteService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public RouteDto generate(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody GenerateRequest r) {
        return service.generate(me.id(), r);
    }

    @GetMapping("/mine")
    public List<RouteSummary> mine(@AuthenticationPrincipal AuthUser me) {
        return service.mine(me.id());
    }

    @GetMapping("/{id}")
    public RouteDto get(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                        @RequestParam(defaultValue = "tr") String lang) {
        return service.get(me.id(), id, lang);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        service.delete(me.id(), id);
    }
}

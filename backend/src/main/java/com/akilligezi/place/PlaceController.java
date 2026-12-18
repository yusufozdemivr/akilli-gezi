package com.akilligezi.place;

import com.akilligezi.place.PlaceDtos.PlaceDetail;
import com.akilligezi.place.PlaceDtos.PlaceSummary;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Herkese açık: yalnızca uzman onaylı (PUBLISHED) içerik döner. */
@RestController
@RequestMapping("/api/v1/places")
@Tag(name = "2. Mekânlar")
public class PlaceController {

    private final PlaceService service;

    public PlaceController(PlaceService service) {
        this.service = service;
    }

    @GetMapping
    public List<PlaceSummary> list(@RequestParam(defaultValue = "tr") String lang,
                                   @RequestParam(required = false) String category) {
        return service.listPublished(lang, category);
    }

    @GetMapping("/nearby")
    public List<PlaceSummary> nearby(@RequestParam double lat, @RequestParam double lng,
                                     @RequestParam(defaultValue = "10") int k,
                                     @RequestParam(defaultValue = "tr") String lang) {
        return service.nearby(lat, lng, k, lang);
    }

    @GetMapping("/{id}")
    public PlaceDetail detail(@PathVariable Long id, @RequestParam(defaultValue = "tr") String lang) {
        return service.publishedDetail(id, lang);
    }
}

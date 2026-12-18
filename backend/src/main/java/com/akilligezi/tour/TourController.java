package com.akilligezi.tour;

import com.akilligezi.tour.TourDtos.TourDetail;
import com.akilligezi.tour.TourDtos.TourSummary;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tours")
@Tag(name = "3. Turlar")
public class TourController {

    private final TourService service;

    public TourController(TourService service) {
        this.service = service;
    }

    /** q: başlık/açıklamada arama, tourLang: turun dili, date: o gün boş koltuklu seans olan turlar */
    @GetMapping
    public List<TourSummary> search(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) String tourLang,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                    @RequestParam(defaultValue = "tr") String lang) {
        return service.search(q, tourLang, date, lang);
    }

    @GetMapping("/{id}")
    public TourDetail detail(@PathVariable Long id, @RequestParam(defaultValue = "tr") String lang) {
        return service.detail(id, lang);
    }
}

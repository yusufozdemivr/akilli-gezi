package com.akilligezi.admin;

import com.akilligezi.auth.AuthDtos.UserDto;
import com.akilligezi.auth.AuthService;
import com.akilligezi.common.ApiException;
import com.akilligezi.domain.Agency;
import com.akilligezi.domain.Booking;
import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.domain.Enums.Role;
import com.akilligezi.domain.Enums.TourStatus;
import com.akilligezi.domain.Guide;
import com.akilligezi.repo.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** UC-11 Lisans doğrulama ve yönetim. Yalnızca ADMIN. */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "9. Yönetici")
public class AdminController {

    public record AgencyAdmin(Long id, String name, String tursabLicenseNo, String ownerName, String ownerEmail,
                              boolean verified, LocalDateTime verifiedAt, long tourCount) {
    }

    public record GuideAdmin(Long id, String fullName, String email, String agencyName, String licenseNo,
                             String languages, boolean verified) {
    }

    public record ExpertCreate(@NotBlank @Email String email, @NotBlank @Size(min = 8, max = 72) String password,
                               @NotBlank @Size(max = 120) String fullName) {
    }

    private final AgencyRepository agencies;
    private final GuideRepository guides;
    private final TourRepository tours;
    private final UserRepository users;
    private final PlaceRepository places;
    private final BookingRepository bookings;
    private final AuthService auth;

    public AdminController(AgencyRepository agencies, GuideRepository guides, TourRepository tours,
                           UserRepository users, PlaceRepository places, BookingRepository bookings, AuthService auth) {
        this.agencies = agencies;
        this.guides = guides;
        this.tours = tours;
        this.users = users;
        this.places = places;
        this.bookings = bookings;
        this.auth = auth;
    }

    @GetMapping("/agencies")
    @Transactional(readOnly = true)
    public List<AgencyAdmin> agencies() {
        return agencies.findAllByOrderByIdAsc().stream().map(this::agencyDto).toList();
    }

    @PostMapping("/agencies/{id}/verify")
    @Transactional
    public AgencyAdmin verifyAgency(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean verified) {
        Agency a = agencies.findById(id).orElseThrow(() -> ApiException.notFound("Acenta"));
        a.setVerifiedAt(verified ? LocalDateTime.now() : null);
        return agencyDto(a);
    }

    @GetMapping("/guides")
    @Transactional(readOnly = true)
    public List<GuideAdmin> guides() {
        return guides.findAllByOrderByIdAsc().stream().map(AdminController::guideDto).toList();
    }

    @PostMapping("/guides/{id}/verify")
    @Transactional
    public GuideAdmin verifyGuide(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean verified) {
        Guide g = guides.findById(id).orElseThrow(() -> ApiException.notFound("Rehber"));
        g.setVerifiedAt(verified ? LocalDateTime.now() : null);
        return guideDto(g);
    }

    @PostMapping("/experts")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserDto createExpert(@Valid @RequestBody ExpertCreate r) {
        return UserDto.of(auth.createUser(r.email(), r.password(), r.fullName(), Role.EXPERT));
    }

    @GetMapping("/stats")
    @Transactional(readOnly = true)
    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("users", users.count());
        m.put("tourists", users.countByRole(Role.TOURIST));
        m.put("placesPublished", places.countByStatus(PlaceStatus.PUBLISHED));
        m.put("placesInReview", places.countByStatus(PlaceStatus.IN_REVIEW));
        m.put("toursPublished", tours.countByStatus(TourStatus.PUBLISHED));
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (BookingStatus s : BookingStatus.values()) {
            byStatus.put(s.name(), bookings.countByStatus(s));
        }
        m.put("bookingsByStatus", byStatus);
        BigDecimal revenue = bookings.findByStatusIn(List.of(BookingStatus.CONFIRMED, BookingStatus.COMPLETED)).stream()
                .map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        m.put("grossRevenueTRY", revenue);
        return m;
    }

    private AgencyAdmin agencyDto(Agency a) {
        return new AgencyAdmin(a.getId(), a.getName(), a.getTursabLicenseNo(), a.getOwner().getFullName(),
                a.getOwner().getEmail(), a.isVerified(), a.getVerifiedAt(), tours.countByAgencyId(a.getId()));
    }

    private static GuideAdmin guideDto(Guide g) {
        return new GuideAdmin(g.getId(), g.getUser().getFullName(), g.getUser().getEmail(),
                g.getAgency() == null ? null : g.getAgency().getName(), g.getLicenseNo(), g.getLanguages(), g.isVerified());
    }
}

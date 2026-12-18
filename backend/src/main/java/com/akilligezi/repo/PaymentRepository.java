package com.akilligezi.repo;

import com.akilligezi.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByProviderRef(String providerRef);
    Optional<Payment> findFirstByBookingIdOrderByIdDesc(Long bookingId);
}

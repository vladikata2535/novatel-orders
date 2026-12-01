package com.vdobrev.novatel.provisioning.persistence;

import com.vdobrev.novatel.provisioning.domain.Activation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivationRepository extends JpaRepository<Activation, UUID> {

    boolean existsByOrderId(UUID orderId);

    Optional<Activation> findByOrderId(UUID orderId);
}

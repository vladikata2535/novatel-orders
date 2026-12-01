package com.vdobrev.novatel.order.persistence;

import com.vdobrev.novatel.order.domain.TimelineEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimelineRepository extends JpaRepository<TimelineEntry, Long> {

    List<TimelineEntry> findByOrderIdOrderByOccurredAtAscIdAsc(UUID orderId);

    List<TimelineEntry> findAllByOrderByOccurredAtDescIdDesc(Limit limit);
}

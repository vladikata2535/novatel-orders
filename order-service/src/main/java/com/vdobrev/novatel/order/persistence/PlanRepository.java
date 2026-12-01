package com.vdobrev.novatel.order.persistence;

import com.vdobrev.novatel.order.domain.Plan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<Plan, String> {

    List<Plan> findAllByOrderByMonthlyPriceAsc();
}

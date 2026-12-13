package pl.sgorski.nethelt.webapi.features.quick_start.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStart;

public interface QuickStartRepository extends JpaRepository<QuickStart, Long> {}

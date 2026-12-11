package com.poltrona.catalog.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ShowtimeJpaRepository extends JpaRepository<ShowtimeEntity, UUID> {
}

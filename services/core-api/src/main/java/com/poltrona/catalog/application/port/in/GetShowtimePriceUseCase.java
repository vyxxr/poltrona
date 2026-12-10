package com.poltrona.catalog.application.port.in;

import com.poltrona.shared.domain.Money;
import java.util.UUID;

public interface GetShowtimePriceUseCase {

    Money fullPriceOf(UUID showtimeId);
}

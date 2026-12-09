package com.poltrona.reservation.application.port.out;

import com.poltrona.shared.domain.Money;
import java.util.UUID;

/** The showtime's full price, owned by the catalog module (BR14). */
public interface ShowtimePricePort {

    Money fullPriceOf(UUID showtimeId);
}

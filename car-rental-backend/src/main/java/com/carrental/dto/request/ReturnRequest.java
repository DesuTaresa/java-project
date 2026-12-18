package com.carrental.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReturnRequest(
        Integer returnMileage,
        String returnConditionNotes,
        BigDecimal damageFee,
        LocalDateTime actualReturnTime,
        boolean markMaintenance
) {
}

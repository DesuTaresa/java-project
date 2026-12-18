package com.carrental.dto.request;

import com.carrental.model.VehicleStatus;

public record VehicleStatusRequest(
        VehicleStatus status
) {
}

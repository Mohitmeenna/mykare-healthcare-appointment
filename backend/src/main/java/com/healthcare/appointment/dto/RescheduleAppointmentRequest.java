package com.healthcare.appointment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class RescheduleAppointmentRequest {

    @NotBlank
    private String doctorId;

    @NotNull
    private Instant slotStart;
}

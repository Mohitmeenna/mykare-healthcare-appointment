package com.healthcare.appointment.controller;

import com.healthcare.appointment.dto.AppointmentResponse;
import com.healthcare.appointment.dto.UpdateNotificationStatusRequest;
import com.healthcare.appointment.service.AppointmentService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/appointments")
@RequiredArgsConstructor
@Hidden
public class InternalAppointmentController {

    private final AppointmentService appointmentService;

    @PatchMapping("/{id}/notification-status")
    public AppointmentResponse updateNotificationStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateNotificationStatusRequest request
    ) {
        return appointmentService.updateNotificationStatus(id, request);
    }
}

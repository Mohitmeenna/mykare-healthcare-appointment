package com.healthcare.appointment.controller;

import com.healthcare.appointment.dto.*;
import com.healthcare.appointment.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@Tag(name = "Appointments")
@SecurityRequirement(name = "Bearer Authentication")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping("/doctors")
    @Operation(summary = "List available doctors")
    public List<DoctorResponse> getDoctors() {
        return appointmentService.getDoctors();
    }

    @GetMapping("/slots")
    @Operation(summary = "Fetch available appointment slots for a doctor")
    public List<SlotResponse> getSlots(@RequestParam String doctorId) {
        return appointmentService.getAvailableSlots(doctorId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book a new appointment")
    public AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request) {
        return appointmentService.createAppointment(request);
    }

    @GetMapping
    @Operation(summary = "Fetch current user's appointments")
    public List<AppointmentResponse> list() {
        return appointmentService.getUserAppointments();
    }

    @GetMapping("/history")
    @Operation(summary = "Fetch appointment history with activity logs")
    public List<AppointmentResponse> history() {
        return appointmentService.getAppointmentHistory();
    }

    @GetMapping("/{id:\\d+}")
    @Operation(summary = "Get appointment details with history logs")
    public AppointmentResponse get(@PathVariable Long id) {
        return appointmentService.getAppointment(id);
    }

    @PostMapping("/{id:\\d+}/cancel")
    @Operation(summary = "Cancel an appointment")
    public AppointmentResponse cancel(@PathVariable Long id) {
        return appointmentService.cancelAppointment(id);
    }

    @PostMapping("/{id:\\d+}/reschedule")
    @Operation(summary = "Reschedule an appointment to a new slot")
    public AppointmentResponse reschedule(
            @PathVariable Long id,
            @Valid @RequestBody RescheduleAppointmentRequest request
    ) {
        return appointmentService.rescheduleAppointment(id, request);
    }
}

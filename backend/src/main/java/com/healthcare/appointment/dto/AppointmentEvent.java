package com.healthcare.appointment.dto;

import com.healthcare.appointment.entity.AppointmentStatus;
import com.healthcare.appointment.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentEvent {

    private String eventType;
    private Long appointmentId;
    private Long userId;
    private String userEmail;
    private String doctorId;
    private String doctorName;
    private Instant slotStart;
    private Instant slotEnd;
    private AppointmentStatus status;
    private NotificationStatus notificationStatus;
    private Instant timestamp;
}

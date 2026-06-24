package com.healthcare.appointment.dto;

import com.healthcare.appointment.entity.AppointmentStatus;
import com.healthcare.appointment.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentResponse {

    private Long id;
    private String doctorId;
    private String doctorName;
    private Instant slotStart;
    private Instant slotEnd;
    private AppointmentStatus status;
    private NotificationStatus notificationStatus;
    private Instant createdAt;
    private Instant updatedAt;
    private List<AppointmentLogResponse> logs;
}

package com.healthcare.appointment.dto;

import com.healthcare.appointment.entity.NotificationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateNotificationStatusRequest {

    @NotNull
    private NotificationStatus status;

    private String details;
}

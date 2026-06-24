package com.healthcare.appointment.service;

import com.healthcare.appointment.config.KafkaConfig;
import com.healthcare.appointment.dto.AppointmentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentEventPublisher {

    private final KafkaTemplate<String, AppointmentEvent> kafkaTemplate;

    public void publish(AppointmentEvent event) {
        try {
            kafkaTemplate.send(KafkaConfig.APPOINTMENT_EVENTS_TOPIC, String.valueOf(event.getAppointmentId()), event);
            log.info("Published {} event for appointment {}", event.getEventType(), event.getAppointmentId());
        } catch (Exception ex) {
            log.error("Failed to publish Kafka event for appointment {}: {}", event.getAppointmentId(), ex.getMessage());
        }
    }
}

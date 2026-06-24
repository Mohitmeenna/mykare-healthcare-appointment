package com.healthcare.appointment.repository;

import com.healthcare.appointment.entity.Appointment;
import com.healthcare.appointment.entity.AppointmentLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentLogRepository extends JpaRepository<AppointmentLog, Long> {

    List<AppointmentLog> findByAppointmentOrderByCreatedAtDesc(Appointment appointment);
}

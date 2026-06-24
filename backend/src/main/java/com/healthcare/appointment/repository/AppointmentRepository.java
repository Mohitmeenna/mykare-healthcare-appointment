package com.healthcare.appointment.repository;

import com.healthcare.appointment.entity.Appointment;
import com.healthcare.appointment.entity.AppointmentStatus;
import com.healthcare.appointment.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByUserOrderBySlotStartDesc(User user);

    List<Appointment> findByUserOrderByUpdatedAtDesc(User user);

    Optional<Appointment> findByIdAndUser(Long id, User user);

    @Query("""
            SELECT a FROM Appointment a
            WHERE a.doctorId = :doctorId
              AND a.slotStart = :slotStart
              AND a.status = :status
            """)
    Optional<Appointment> findActiveByDoctorAndSlot(
            @Param("doctorId") String doctorId,
            @Param("slotStart") Instant slotStart,
            @Param("status") AppointmentStatus status
    );

    @Query("""
            SELECT a.slotStart FROM Appointment a
            WHERE a.doctorId = :doctorId
              AND a.status = 'BOOKED'
              AND a.slotStart >= :from
              AND a.slotStart < :to
            """)
    List<Instant> findBookedSlotStarts(
            @Param("doctorId") String doctorId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}

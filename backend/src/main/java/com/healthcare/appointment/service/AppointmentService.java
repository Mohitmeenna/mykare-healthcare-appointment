package com.healthcare.appointment.service;

import com.healthcare.appointment.dto.*;
import com.healthcare.appointment.entity.Appointment;
import com.healthcare.appointment.entity.AppointmentLog;
import com.healthcare.appointment.entity.AppointmentStatus;
import com.healthcare.appointment.entity.NotificationStatus;
import com.healthcare.appointment.entity.User;
import com.healthcare.appointment.exception.BadRequestException;
import com.healthcare.appointment.exception.ConflictException;
import com.healthcare.appointment.exception.ResourceNotFoundException;
import com.healthcare.appointment.repository.AppointmentLogRepository;
import com.healthcare.appointment.repository.AppointmentRepository;
import com.healthcare.appointment.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final List<DoctorResponse> DOCTORS = List.of(
            DoctorResponse.builder().id("doc-1").name("Dr. Sarah Chen").specialty("General Physician").build(),
            DoctorResponse.builder().id("doc-2").name("Dr. James Wilson").specialty("Cardiologist").build(),
            DoctorResponse.builder().id("doc-3").name("Dr. Priya Sharma").specialty("Dermatologist").build()
    );

    private final AppointmentRepository appointmentRepository;
    private final AppointmentLogRepository appointmentLogRepository;
    private final CurrentUserService currentUserService;
    private final AppointmentEventPublisher eventPublisher;

    @Value("${app.slots.days-ahead:7}")
    private int daysAhead;

    @Value("${app.slots.slot-duration-minutes:30}")
    private int slotDurationMinutes;

    @Value("${app.slots.start-hour:9}")
    private int startHour;

    @Value("${app.slots.end-hour:17}")
    private int endHour;

    public List<DoctorResponse> getDoctors() {
        return DOCTORS;
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> getAvailableSlots(String doctorId) {
        DoctorResponse doctor = findDoctor(doctorId);
        ZoneId zone = ZoneId.systemDefault();
        Instant rangeStart = Instant.now();
        Instant rangeEnd = rangeStart.plus(Duration.ofDays(daysAhead));

        Set<Instant> booked = new HashSet<>(
                appointmentRepository.findBookedSlotStarts(doctorId, rangeStart, rangeEnd)
        );

        List<SlotResponse> slots = new ArrayList<>();
        LocalDate today = LocalDate.now(zone);
        for (int day = 0; day < daysAhead; day++) {
            LocalDate date = today.plusDays(day);
            if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            LocalDateTime cursor = date.atTime(startHour, 0);
            LocalDateTime dayEnd = date.atTime(endHour, 0);
            while (cursor.plusMinutes(slotDurationMinutes).compareTo(dayEnd) <= 0) {
                Instant slotStart = cursor.atZone(zone).toInstant();
                Instant slotEnd = cursor.plusMinutes(slotDurationMinutes).atZone(zone).toInstant();
                if (slotStart.isAfter(Instant.now())) {
                    boolean available = !booked.contains(slotStart);
                    slots.add(SlotResponse.builder()
                            .doctorId(doctor.getId())
                            .doctorName(doctor.getName())
                            .slotStart(slotStart)
                            .slotEnd(slotEnd)
                            .available(available)
                            .build());
                }
                cursor = cursor.plusMinutes(slotDurationMinutes);
            }
        }
        return slots;
    }

    @Transactional
    public AppointmentResponse createAppointment(CreateAppointmentRequest request) {
        User user = currentUserService.getCurrentUser();
        DoctorResponse doctor = findDoctor(request.getDoctorId());

        appointmentRepository.findActiveByDoctorAndSlot(
                doctor.getId(), request.getSlotStart(), AppointmentStatus.BOOKED
        ).ifPresent(existing -> {
            throw new ConflictException("This slot is already booked");
        });

        validateSlot(request.getSlotStart(), doctor.getId());

        Instant slotEnd = request.getSlotStart().plus(Duration.ofMinutes(slotDurationMinutes));

        Appointment appointment = Appointment.builder()
                .user(user)
                .doctorId(doctor.getId())
                .doctorName(doctor.getName())
                .slotStart(request.getSlotStart())
                .slotEnd(slotEnd)
                .status(AppointmentStatus.BOOKED)
                .notificationStatus(NotificationStatus.PENDING)
                .build();

        try {
            appointment = appointmentRepository.save(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("This slot is already booked");
        }

        addLog(appointment, "BOOKED", "Appointment created by user");

        eventPublisher.publish(AppointmentEvent.builder()
                .eventType("APPOINTMENT_BOOKED")
                .appointmentId(appointment.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .doctorId(doctor.getId())
                .doctorName(doctor.getName())
                .slotStart(appointment.getSlotStart())
                .slotEnd(appointment.getSlotEnd())
                .status(appointment.getStatus())
                .notificationStatus(appointment.getNotificationStatus())
                .timestamp(Instant.now())
                .build());

        return toResponse(appointment, false);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getUserAppointments() {
        User user = currentUserService.getCurrentUser();
        return appointmentRepository.findByUserOrderBySlotStartDesc(user).stream()
                .map(appointment -> toResponse(appointment, false))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentHistory() {
        User user = currentUserService.getCurrentUser();
        return appointmentRepository.findByUserOrderByUpdatedAtDesc(user).stream()
                .map(appointment -> toResponse(appointment, true))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointment(Long id) {
        User user = currentUserService.getCurrentUser();
        Appointment appointment = appointmentRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return toResponse(appointment, true);
    }

    @Transactional
    public AppointmentResponse cancelAppointment(Long id) {
        User user = currentUserService.getCurrentUser();
        Appointment appointment = appointmentRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BadRequestException("Appointment is already cancelled");
        }
        if (appointment.getSlotStart().isBefore(Instant.now())) {
            throw new BadRequestException("Cannot cancel a past appointment");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment = appointmentRepository.save(appointment);
        addLog(appointment, "CANCELLED", "Appointment cancelled by user");

        eventPublisher.publish(AppointmentEvent.builder()
                .eventType("APPOINTMENT_CANCELLED")
                .appointmentId(appointment.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .doctorId(appointment.getDoctorId())
                .doctorName(appointment.getDoctorName())
                .slotStart(appointment.getSlotStart())
                .slotEnd(appointment.getSlotEnd())
                .status(appointment.getStatus())
                .notificationStatus(appointment.getNotificationStatus())
                .timestamp(Instant.now())
                .build());

        return toResponse(appointment, true);
    }

    @Transactional
    public AppointmentResponse rescheduleAppointment(Long id, RescheduleAppointmentRequest request) {
        User user = currentUserService.getCurrentUser();
        Appointment appointment = appointmentRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new BadRequestException("Only booked appointments can be rescheduled");
        }
        if (appointment.getSlotStart().isBefore(Instant.now())) {
            throw new BadRequestException("Cannot reschedule a past appointment");
        }

        DoctorResponse doctor = findDoctor(request.getDoctorId());
        Instant oldSlotStart = appointment.getSlotStart();
        Long appointmentId = appointment.getId();

        if (!oldSlotStart.equals(request.getSlotStart()) || !appointment.getDoctorId().equals(doctor.getId())) {
            appointmentRepository.findActiveByDoctorAndSlot(
                    doctor.getId(), request.getSlotStart(), AppointmentStatus.BOOKED
            ).ifPresent(existing -> {
                if (!existing.getId().equals(appointmentId)) {
                    throw new ConflictException("This slot is already booked");
                }
            });
            validateSlot(request.getSlotStart(), doctor.getId());
        }

        appointment.setDoctorId(doctor.getId());
        appointment.setDoctorName(doctor.getName());
        appointment.setSlotStart(request.getSlotStart());
        appointment.setSlotEnd(request.getSlotStart().plus(Duration.ofMinutes(slotDurationMinutes)));
        appointment.setNotificationStatus(NotificationStatus.PENDING);
        appointment = appointmentRepository.save(appointment);

        addLog(appointment, "RESCHEDULED",
                "Rescheduled from " + oldSlotStart + " to " + request.getSlotStart());

        eventPublisher.publish(AppointmentEvent.builder()
                .eventType("APPOINTMENT_RESCHEDULED")
                .appointmentId(appointment.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .doctorId(doctor.getId())
                .doctorName(doctor.getName())
                .slotStart(appointment.getSlotStart())
                .slotEnd(appointment.getSlotEnd())
                .status(appointment.getStatus())
                .notificationStatus(appointment.getNotificationStatus())
                .timestamp(Instant.now())
                .build());

        return toResponse(appointment, true);
    }

    @Transactional
    public AppointmentResponse updateNotificationStatus(Long id, UpdateNotificationStatusRequest request) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        appointment.setNotificationStatus(request.getStatus());
        appointment = appointmentRepository.save(appointment);

        String details = request.getDetails() != null
                ? request.getDetails()
                : "Notification status updated to " + request.getStatus();
        addLog(appointment, "NOTIFICATION_" + request.getStatus(), details);

        return toResponse(appointment, true);
    }

    private void validateSlot(Instant slotStart, String doctorId) {
        findDoctor(doctorId);
        if (slotStart.isBefore(Instant.now())) {
            throw new BadRequestException("Cannot book a slot in the past");
        }

        List<SlotResponse> available = getAvailableSlots(doctorId);
        boolean valid = available.stream()
                .anyMatch(slot -> slot.getSlotStart().equals(slotStart) && slot.isAvailable());
        if (!valid) {
            throw new BadRequestException("Selected slot is not available");
        }
    }

    private DoctorResponse findDoctor(String doctorId) {
        return DOCTORS.stream()
                .filter(d -> d.getId().equals(doctorId))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Invalid doctor id"));
    }

    private void addLog(Appointment appointment, String action, String details) {
        appointmentLogRepository.save(AppointmentLog.builder()
                .appointment(appointment)
                .action(action)
                .details(details)
                .build());
    }

    private AppointmentResponse toResponse(Appointment appointment, boolean includeLogs) {
        List<AppointmentLogResponse> logs = null;
        if (includeLogs) {
            logs = appointmentLogRepository.findByAppointmentOrderByCreatedAtDesc(appointment).stream()
                    .map(log -> AppointmentLogResponse.builder()
                            .id(log.getId())
                            .action(log.getAction())
                            .details(log.getDetails())
                            .createdAt(log.getCreatedAt())
                            .build())
                    .collect(Collectors.toList());
        }

        return AppointmentResponse.builder()
                .id(appointment.getId())
                .doctorId(appointment.getDoctorId())
                .doctorName(appointment.getDoctorName())
                .slotStart(appointment.getSlotStart())
                .slotEnd(appointment.getSlotEnd())
                .status(appointment.getStatus())
                .notificationStatus(appointment.getNotificationStatus())
                .createdAt(appointment.getCreatedAt())
                .updatedAt(appointment.getUpdatedAt())
                .logs(logs)
                .build();
    }
}

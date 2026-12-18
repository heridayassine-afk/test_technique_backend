package com.maiia.pro.service;

import com.maiia.pro.entity.Appointment;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.entity.TimeSlot;
import com.maiia.pro.exception.InvalidPeriodException;
import com.maiia.pro.exception.OverlappingTimeSlotsException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of the availability computation: plain objects in memory, no Spring context, no database.
 * Every assertion checks the exact availabilities produced (start and end, in order).
 */
class AvailabilityCalculatorTest {

    private static final Integer PRACTITIONER_ID = 42;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final LocalDateTime DAY = LocalDateTime.of(2020, 2, 5, 0, 0);

    private final AvailabilityCalculator calculator = new AvailabilityCalculator(Duration.ofMinutes(15));
    private final List<TimeSlot> timeSlots = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();

    @Test
    void noTimeSlotGivesNoAvailability() {
        assertAvailabilities();
    }

    @Test
    void everyAvailabilityBelongsToThePractitioner() {
        timeSlot("11:00", "11:30");

        assertTrue(compute().stream().allMatch(a -> PRACTITIONER_ID.equals(a.getPractitionerId())));
    }

    @Test
    void durationIsAParameter() {
        AvailabilityCalculator tenMinutes = new AvailabilityCalculator(Duration.ofMinutes(10));
        timeSlot("11:00", "11:25");

        assertEquals(List.of("11:00-11:10", "11:10-11:20", "11:20-11:30"),
                format(tenMinutes.compute(PRACTITIONER_ID, timeSlots, appointments)));
    }

    @Test
    void durationMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new AvailabilityCalculator(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new AvailabilityCalculator(Duration.ofMinutes(-15)));
    }

    // --- time slots ---

    @Test
    void eachTimeSlotIsSplitIndependently() {
        timeSlot("14:00", "14:30");
        timeSlot("09:00", "09:30");

        assertAvailabilities("09:00-09:15", "09:15-09:30", "14:00-14:15", "14:15-14:30");
    }

    @Test
    void overlappingTimeSlotsAreRejected() {
        timeSlot("09:00", "10:00");
        timeSlot("09:30", "10:30");

        assertOverlapRejected();
    }

    @Test
    void timeSlotContainedInAnotherIsRejected() {
        timeSlot("09:00", "10:00");
        timeSlot("09:15", "09:45");

        assertOverlapRejected();
    }

    @Test
    void overlapIsDetectedWhateverTheInputOrder() {
        timeSlot("09:30", "10:30");
        timeSlot("14:00", "15:00");
        timeSlot("09:00", "10:00");

        assertOverlapRejected();
    }

    @Test
    void adjacentTimeSlotsNeverProduceOverlappingAvailabilities() {
        timeSlot("09:00", "09:40");
        timeSlot("09:40", "10:00");

        assertAvailabilities("09:00-09:15", "09:15-09:30", "09:30-09:45", "09:45-10:00");
    }

    @Test
    void closeTimeSlotsNeverProduceOverlappingAvailabilities() {
        timeSlot("09:42", "10:00");
        timeSlot("09:00", "09:40");

        assertAvailabilities("09:00-09:15", "09:15-09:30", "09:30-09:45", "09:45-10:00");
    }

    @Test
    void lastAvailabilityLastsFifteenMinutesEvenPastTimeSlotEnd() {
        timeSlot("10:00", "10:40");

        assertAvailabilities("10:00-10:15", "10:15-10:30", "10:30-10:45");
    }

    // --- appointments ---

    @Test
    void overflowNeverOverlapsAnAppointment() {
        timeSlot("11:00", "11:50");
        appointment("11:50", "12:05");

        assertAvailabilities("11:00-11:15", "11:15-11:30", "11:30-11:45");
    }

    @Test
    void appointmentCoveringTheWholeTimeSlotLeavesNoAvailability() {
        timeSlot("11:00", "12:00");
        appointment("11:00", "12:00");

        assertAvailabilities();
    }

    @Test
    void appointmentExceedingTimeSlotEndStopsTheSplit() {
        timeSlot("11:00", "12:00");
        appointment("11:30", "12:30");

        assertAvailabilities("11:00-11:15", "11:15-11:30");
    }

    @Test
    void appointmentStartingBeforeTimeSlotShiftsTheFirstAvailability() {
        timeSlot("11:00", "12:00");
        appointment("10:50", "11:10");

        assertAvailabilities("11:10-11:25", "11:25-11:40", "11:40-11:55", "11:55-12:10");
    }

    @Test
    void overlappingAppointmentsResumeAfterTheLatestEnd() {
        timeSlot("11:00", "12:00");
        appointment("11:00", "11:20");
        appointment("11:10", "11:40");

        assertAvailabilities("11:40-11:55", "11:55-12:10");
    }

    @Test
    void jumpOverAnAppointmentCarriesIntoTheNextTimeSlot() {
        timeSlot("09:00", "10:00");
        timeSlot("10:10", "11:00");
        appointment("09:50", "10:30");

        assertAvailabilities("09:00-09:15", "09:15-09:30", "09:30-09:45", "10:30-10:45", "10:45-11:00");
    }

    @Test
    void consecutiveAppointmentsAreAllSkipped() {
        timeSlot("11:00", "12:00");
        appointment("11:00", "11:15");
        appointment("11:15", "11:30");

        assertAvailabilities("11:30-11:45", "11:45-12:00");
    }

    @Test
    void appointmentOutsideTimeSlotHasNoEffect() {
        timeSlot("11:00", "12:00");
        appointment("14:00", "14:15");

        assertAvailabilities("11:00-11:15", "11:15-11:30", "11:30-11:45", "11:45-12:00");
    }

    // --- invalid periods (BR-07) ---

    @Test
    void timeSlotEndingBeforeItStartsIsRejected() {
        timeSlot("10:00", "09:00");

        assertInvalidPeriodRejected("time slot", "[2020-02-05T10:00, 2020-02-05T09:00)");
    }

    @Test
    void emptyTimeSlotIsRejected() {
        timeSlot("10:00", "10:00");

        assertInvalidPeriodRejected("time slot", "[2020-02-05T10:00, 2020-02-05T10:00)");
    }

    @Test
    void appointmentEndingBeforeItStartsIsRejected() {
        timeSlot("09:00", "12:00");
        appointment("11:00", "10:45");

        assertInvalidPeriodRejected("appointment", "[2020-02-05T11:00, 2020-02-05T10:45)");
    }

    @Test
    void emptyAppointmentIsRejectedEvenOutsideTimeSlots() {
        timeSlot("09:00", "10:00");
        appointment("15:00", "15:00");

        assertInvalidPeriodRejected("appointment", "[2020-02-05T15:00, 2020-02-05T15:00)");
    }

    // --- helpers ---

    private void timeSlot(String start, String end) {
        timeSlots.add(TimeSlot.builder().practitionerId(PRACTITIONER_ID).startDate(at(start)).endDate(at(end)).build());
    }

    private void appointment(String start, String end) {
        appointments.add(Appointment.builder().practitionerId(PRACTITIONER_ID).startDate(at(start)).endDate(at(end)).build());
    }

    private List<Availability> compute() {
        return calculator.compute(PRACTITIONER_ID, timeSlots, appointments);
    }

    private void assertAvailabilities(String... expected) {
        assertEquals(List.of(expected), format(compute()));
    }

    private void assertOverlapRejected() {
        OverlappingTimeSlotsException exception = assertThrows(OverlappingTimeSlotsException.class, this::compute);
        assertTrue(exception.getMessage().startsWith("Practitioner " + PRACTITIONER_ID + " has overlapping time slots"),
                exception.getMessage());
    }

    private void assertInvalidPeriodRejected(String kind, String period) {
        InvalidPeriodException exception = assertThrows(InvalidPeriodException.class, this::compute);
        assertEquals("Practitioner " + PRACTITIONER_ID + " has an invalid " + kind + " #null " + period
                + ": its end must be after its start", exception.getMessage());
    }

    private static LocalDateTime at(String time) {
        String[] parts = time.split(":");
        return DAY.withHour(Integer.parseInt(parts[0])).withMinute(Integer.parseInt(parts[1]));
    }

    /** Keeps the computed order: the calculator returns availabilities sorted by start. */
    private static List<String> format(List<Availability> availabilities) {
        return availabilities.stream()
                .map(a -> a.getStartDate().format(TIME) + "-" + a.getEndDate().format(TIME))
                .toList();
    }
}

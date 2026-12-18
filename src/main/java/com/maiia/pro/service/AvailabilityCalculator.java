package com.maiia.pro.service;

import com.maiia.pro.entity.Appointment;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.entity.TimeSlot;
import com.maiia.pro.exception.InvalidPeriodException;
import com.maiia.pro.exception.OverlappingTimeSlotsException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Computes the availabilities of a practitioner from their time slots and appointments.
 * Pure computation: no database, no Spring; the inputs are only read, never modified.
 * <ul>
 *     <li>A time slot or an appointment that does not end after it starts is rejected with
 *     {@link InvalidPeriodException}.</li>
 *     <li>Overlapping time slots are rejected with {@link OverlappingTimeSlotsException}.</li>
 *     <li>Each time slot is split into availabilities of the given duration. Every availability starts
 *     inside its time slot and lasts the full duration, so the last one may end after the time slot.</li>
 *     <li>A time slot starts no earlier than the end of the previous availability, so availabilities
 *     never overlap each other, even when time slots are adjacent or close.</li>
 *     <li>An availability never overlaps an appointment; the split resumes at the end
 *     of the appointment rather than at the next quarter hour.</li>
 * </ul>
 * All periods are half-open: {@code [start, end)}.
 * <p>
 * The split uses a single cursor that never goes back in time, across all time slots. It always
 * terminates: each step either keeps an availability (the cursor moves forward by a positive duration,
 * towards the end of the time slot) or consumes a busy period, of which there are finitely many.
 * Cost: sorting, then one pass over time slots and appointments.
 */
public final class AvailabilityCalculator {

    private final Duration availabilityDuration;

    public AvailabilityCalculator(Duration availabilityDuration) {
        if (availabilityDuration.isZero() || availabilityDuration.isNegative()) {
            throw new IllegalArgumentException("Availability duration must be positive: " + availabilityDuration);
        }
        this.availabilityDuration = availabilityDuration;
    }

    /**
     * @return the availabilities, sorted by start, not stored
     * @throws InvalidPeriodException if a time slot or an appointment does not end after it starts
     * @throws OverlappingTimeSlotsException if two time slots overlap
     */
    public List<Availability> compute(Integer practitionerId, List<TimeSlot> timeSlots,
                                      List<Appointment> appointments) {
        rejectInvalidPeriods(practitionerId, timeSlots, appointments);
        List<TimeSlot> sortedTimeSlots = sortByStart(timeSlots);
        rejectOverlaps(practitionerId, sortedTimeSlots);
        BusyPeriods busyPeriods = new BusyPeriods(appointments);

        List<Availability> availabilities = new ArrayList<>();
        Optional<LocalDateTime> previousStop = Optional.empty();
        for (TimeSlot timeSlot : sortedTimeSlots) {
            Split split = splitTimeSlot(practitionerId, timeSlot, splitStart(timeSlot, previousStop), busyPeriods);
            availabilities.addAll(split.availabilities());
            previousStop = Optional.of(split.stoppedAt());
        }
        return availabilities;
    }

    // --- invalid periods (BR-07) ---

    private static void rejectInvalidPeriods(Integer practitionerId, List<TimeSlot> timeSlots,
                                             List<Appointment> appointments) {
        for (TimeSlot timeSlot : timeSlots) {
            if (!endsAfterStart(timeSlot.getStartDate(), timeSlot.getEndDate())) {
                throw new InvalidPeriodException(practitionerId, "time slot", timeSlot.getId(),
                        timeSlot.getStartDate(), timeSlot.getEndDate());
            }
        }
        for (Appointment appointment : appointments) {
            if (!endsAfterStart(appointment.getStartDate(), appointment.getEndDate())) {
                throw new InvalidPeriodException(practitionerId, "appointment", appointment.getId(),
                        appointment.getStartDate(), appointment.getEndDate());
            }
        }
    }

    private static boolean endsAfterStart(LocalDateTime start, LocalDateTime end) {
        return end.isAfter(start);
    }

    // --- time slots (BR-06) ---

    private static List<TimeSlot> sortByStart(List<TimeSlot> timeSlots) {
        return timeSlots.stream()
                .sorted(Comparator.comparing(TimeSlot::getStartDate))
                .toList();
    }

    /**
     * Fails if two time slots overlap. The time slots must be sorted by start: then comparing each
     * one with the previous one is enough, since any overlap implies one between consecutive time slots.
     */
    private static void rejectOverlaps(Integer practitionerId, List<TimeSlot> sortedTimeSlots) {
        for (int i = 1; i < sortedTimeSlots.size(); i++) {
            TimeSlot previous = sortedTimeSlots.get(i - 1);
            TimeSlot current = sortedTimeSlots.get(i);
            if (overlap(previous, current)) {
                throw new OverlappingTimeSlotsException(practitionerId, previous, current);
            }
        }
    }

    /** Two time slots sorted by start overlap if the second starts before the first ends; adjacent ones do not. */
    private static boolean overlap(TimeSlot first, TimeSlot second) {
        return second.getStartDate().isBefore(first.getEndDate());
    }

    // --- splitting (BR-01, BR-03, BR-04) ---

    /**
     * Where the split of a time slot starts: its own start, or where the split of the previous time slot
     * stopped if that is later. The split never goes back in time: the previous one may have stopped after
     * its own time slot, at the end of an availability (BR-04) or of an appointment it jumped over (BR-03).
     */
    private static LocalDateTime splitStart(TimeSlot timeSlot, Optional<LocalDateTime> previousStop) {
        return previousStop
                .filter(stop -> stop.isAfter(timeSlot.getStartDate()))
                .orElse(timeSlot.getStartDate());
    }

    /** The availabilities of one time slot, and where its split stopped (at or after the end of the time slot). */
    private record Split(List<Availability> availabilities, LocalDateTime stoppedAt) {
    }

    /**
     * Splits a time slot from {@code from}: availabilities start before the end of the time slot
     * and always last {@link #availabilityDuration}. When a candidate overlaps a busy period,
     * the split jumps to the end of that period (BR-03).
     */
    private Split splitTimeSlot(Integer practitionerId, TimeSlot timeSlot, LocalDateTime from,
                                BusyPeriods busyPeriods) {
        List<Availability> availabilities = new ArrayList<>();
        LocalDateTime cursor = from;
        while (cursor.isBefore(timeSlot.getEndDate())) {
            LocalDateTime start = cursor;
            LocalDateTime end = start.plus(availabilityDuration);

            Optional<LocalDateTime> busyUntil = busyPeriods.takeOverlapping(start, end);
            if (busyUntil.isPresent()) {
                cursor = busyUntil.get();
            } else {
                availabilities.add(availability(practitionerId, start, end));
                cursor = end;
            }
        }
        return new Split(availabilities, cursor);
    }

    private static Availability availability(Integer practitionerId, LocalDateTime start, LocalDateTime end) {
        return Availability.builder()
                .practitionerId(practitionerId)
                .startDate(start)
                .endDate(end)
                .build();
    }

    // --- appointments (BR-02, BR-03) ---

    /** A half-open period {@code [start, end)}. */
    private record Period(LocalDateTime start, LocalDateTime end) {

        /** Half-open intervals: a period ending at {@code from} does not overlap. */
        boolean overlaps(LocalDateTime from, LocalDateTime to) {
            return start.isBefore(to) && end.isAfter(from);
        }
    }

    /**
     * The practitioner's busy periods: appointments sorted by start, with overlapping or touching ones
     * merged. They are read once, from the earliest to the latest, because the split never goes back in
     * time: a period that is over, or that the split has jumped over, is never looked at again.
     */
    private static final class BusyPeriods {

        private final List<Period> periods;
        private int next;

        BusyPeriods(List<Appointment> appointments) {
            this.periods = merge(appointments);
        }

        /**
         * @return the end of the busy period overlapping {@code [start, end)}, if any;
         * that period is consumed, so each one causes at most one jump
         */
        Optional<LocalDateTime> takeOverlapping(LocalDateTime start, LocalDateTime end) {
            while (next < periods.size() && !periods.get(next).end().isAfter(start)) {
                next++; // over before start: cannot overlap this candidate nor any later one
            }
            if (next < periods.size() && periods.get(next).overlaps(start, end)) {
                return Optional.of(periods.get(next++).end());
            }
            return Optional.empty();
        }

        private static List<Period> merge(List<Appointment> appointments) {
            List<Period> merged = new ArrayList<>();
            appointments.stream()
                    .sorted(Comparator.comparing(Appointment::getStartDate))
                    .forEach(appointment -> {
                        int last = merged.size() - 1;
                        if (last >= 0 && !appointment.getStartDate().isAfter(merged.get(last).end())) {
                            Period previous = merged.get(last);
                            merged.set(last, new Period(previous.start(), latest(previous.end(), appointment.getEndDate())));
                        } else {
                            merged.add(new Period(appointment.getStartDate(), appointment.getEndDate()));
                        }
                    });
            return merged;
        }
    }

    private static LocalDateTime latest(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }
}

package com.exam.util;

import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Utility for formatting and sequencing candidate Roll Numbers, Hall Ticket Numbers, and Rooms.
 */
public final class HallTicketGenerator {

    public static final String DEFAULT_ROLL_PREFIX = "BSF26";
    public static final String DEFAULT_HALL_TICKET_PREFIX = "HT26";

    private HallTicketGenerator() {
    }

    /**
     * Generates a random room label from Room-101 to Room-110.
     */
    public static String randomRoomNumber() {
        return "Room-" + (101 + ThreadLocalRandom.current().nextInt(10));
    }

    /**
     * Returns the candidate's assigned room number, or picks a stable room fallback.
     */
    public static String resolveRoomNumber(String roomNumber, String seed) {
        if (roomNumber != null && !roomNumber.isBlank()) {
            return roomNumber.trim();
        }
        int idx = (seed != null && !seed.isBlank()) ? Math.abs(seed.hashCode() % 10) : 0;
        return "Room-" + (101 + idx);
    }

    /**
     * Formats a sequential roll number such as BSF260001.
     */
    public static String formatRollNumber(String prefix, int sequence) {
        String cleanPrefix = (prefix == null || prefix.isBlank()) ? DEFAULT_ROLL_PREFIX : prefix.trim().toUpperCase();
        return String.format("%s%04d", cleanPrefix, sequence);
    }

    /**
     * Formats a sequential hall ticket number such as HT260001.
     */
    public static String formatHallTicketNumber(String prefix, int sequence) {
        String cleanPrefix = (prefix == null || prefix.isBlank()) ? DEFAULT_HALL_TICKET_PREFIX : prefix.trim().toUpperCase();
        return String.format("%s%04d", cleanPrefix, sequence);
    }

    /**
     * Finds the next unused sequence number for the given roll prefix across existing rolls.
     */
    public static int nextSequenceForPrefix(Collection<String> existingRolls, String prefix) {
        String cleanPrefix = (prefix == null || prefix.isBlank()) ? DEFAULT_ROLL_PREFIX : prefix.trim().toUpperCase();
        int maxSeq = 0;
        if (existingRolls != null) {
            for (String roll : existingRolls) {
                if (roll == null) continue;
                String upper = roll.trim().toUpperCase();
                if (upper.startsWith(cleanPrefix)) {
                    String suffix = upper.substring(cleanPrefix.length()).replaceAll("\\D+", "");
                    if (!suffix.isEmpty()) {
                        try {
                            int val = Integer.parseInt(suffix);
                            if (val > maxSeq) {
                                maxSeq = val;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return maxSeq + 1;
    }
}

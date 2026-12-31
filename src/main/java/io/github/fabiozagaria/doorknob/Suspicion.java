package io.github.fabiozagaria.doorknob;

/**
 * What is known about a visitor at the moment their level rises.
 *
 * @param readBy the address that read the bait password, or {@code null} if unknown or not relevant
 */
record Suspicion(String ip, SuspicionLevel level, int trapVisits, int failedLogins, String readBy) {
}

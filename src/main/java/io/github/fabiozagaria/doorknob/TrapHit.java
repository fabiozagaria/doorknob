package io.github.fabiozagaria.doorknob;

/**
 * A single visit to a trap.
 *
 * @param ip the client address as seen by the application
 * @param bait the id of the bait password given to this visitor
 * @param userAgent the raw header sent by the client, or {@code null} if missing
 */
record TrapHit(String ip, String method, String path, String bait, String userAgent) {
}

package io.github.fabiozagaria.doorknob;

/** How worrying a visitor is, from the least to the most. */
enum SuspicionLevel {

    /** Opened a trap, as automated scans do. */
    SCANNER,

    /** Opened a trap, then kept trying wrong passwords. */
    PERSISTENT,

    /** Used a bait password. */
    ATTACKER

}

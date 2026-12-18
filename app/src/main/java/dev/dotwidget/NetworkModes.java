package dev.dotwidget;

/**
 * Network types are a bitmask: bit (TelephonyManager.NETWORK_TYPE_X - 1) is set when X is allowed.
 * NR (5G) is NETWORK_TYPE_NR = 20, so its bit is 1 << 19.
 */
final class NetworkModes {
    private NetworkModes() {}

    static final long NR_BIT = 1L << 19;   // NETWORK_TYPE_BITMASK_NR
    static final long LTE_BIT = 1L << 12;  // NETWORK_TYPE_BITMASK_LTE

    static boolean is5gAllowed(long mask) {
        return (mask & NR_BIT) != 0;
    }

    /**
     * Given the current allowed-types bitmask, return the bitmask to write so the phone
     * switches to 5G (want5g = true) or 4G (want5g = false).
     */
    static long nextMask(long current, boolean want5g) {
        // Touch only the NR bit so 3G/2G fallback and other bits stay as the carrier set them.
        // When enabling 5G, also make sure LTE is on so NSA 5G always has a 4G anchor/fallback.
        return want5g ? (current | NR_BIT | LTE_BIT) : (current & ~NR_BIT);
    }
}

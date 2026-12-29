
package my.umt.tms.service;

import java.util.UUID;

// Utility class for generating unique IDs used by different entities in UMT-TMS.
// final prevents this class from being extended.
final class Ids {

    // Generates an ID using the specified prefix and a random UUID value.
    static String next(String prefix) {

        // Generates a random UUID, removes hyphens,
        // takes the first 9 characters and converts them to uppercase.
        // Adds the specified prefix to create the final ID.
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 9).toUpperCase();
    }
}

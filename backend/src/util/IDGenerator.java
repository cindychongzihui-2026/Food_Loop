package util;

import java.util.UUID;

/** Generates identifiers for system records. */
public class IDGenerator {

    public static String generateId() {

        return UUID.randomUUID().toString();

    }

}

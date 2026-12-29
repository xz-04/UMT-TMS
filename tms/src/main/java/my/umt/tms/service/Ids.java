package my.umt.tms.service;

import java.util.UUID;

final class Ids {
    static String next(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 9).toUpperCase();
    }
}
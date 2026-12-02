package com.oxipro.cmu.versionsupport;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TabSkins {

    private static final ConcurrentHashMap<UUID, String[]> SKINS = new ConcurrentHashMap<UUID, String[]>();

    private TabSkins() {
    }

    public static void put(UUID id, String value, String signature) {
        if (id == null) {
            return;
        }
        if (value == null || value.isEmpty()) {
            SKINS.remove(id);
            return;
        }
        SKINS.put(id, new String[]{value, signature});
    }

    public static void clear(UUID id) {
        if (id != null) {
            SKINS.remove(id);
        }
    }

    public static String[] get(UUID id) {
        return id == null ? null : SKINS.get(id);
    }
}

package com.oxipro.cmu.versionsupport;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.UUID;

final class TabLists {

    static final String OBJECTIVE = "TAB-PlayerList";
    static final int NAME_LIMIT = 16;
    static final int TEAM_LIMIT_LEGACY = 16;
    static final int TEAM_LIMIT = 32767;

    private TabLists() {
    }

    static boolean shown(Player viewer, UUID id, String name) {
        return viewer != null && id != null && name != null && !name.isEmpty();
    }

    static boolean scored(Player viewer, String name) {
        return viewer != null && name != null && !name.isEmpty();
    }

    static String entry(String name) {
        return cut(name, NAME_LIMIT);
    }

    static String clip(String value, int limit) {
        return cut(value, limit);
    }

    static String teamId(String team, String name, int limit) {
        String raw = team != null && !team.isEmpty() ? team : "c" + Integer.toHexString(name.hashCode());
        return cut(raw, limit);
    }

    static Component line(Component text, Component prefix, Component suffix) {
        Component line = text == null ? Component.empty() : text;
        if (prefix != null && !Component.empty().equals(prefix)) {
            line = prefix.append(line);
        }
        if (suffix != null && !Component.empty().equals(suffix)) {
            line = line.append(suffix);
        }
        return line;
    }

    static boolean blank(Component component) {
        return component == null || Component.empty().equals(component);
    }

    private static String cut(String value, int limit) {
        if (value == null || value.length() <= limit) {
            return value == null ? "" : value;
        }
        return value.substring(0, limit);
    }
}

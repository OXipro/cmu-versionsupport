package com.oxipro.cmu.versionsupport;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.UUID;

public interface TabListSupport {

    void show(Player viewer, UUID id, String name, Component text, Component prefix, Component suffix, String team, TabObjective objective, int score, Component scoreText);

    void hide(Player viewer, UUID id, String name, String team);

    void score(Player viewer, String name, int score, Component scoreText);

    void hold(Player viewer, TabObjective objective);

    TabObjective held(Player viewer);

    void forget(Player viewer);

    void skin(UUID id, String value, String signature);

    void clearSkin(UUID id);

    String[] skin(Player player);

    class SupportBuilder {

        public static TabListSupport load() {
            return VersionMapping.load(
                    TabListSupport.class,
                    "com.oxipro.cmu.versionsupport.TabList_"
            );
        }
    }
}

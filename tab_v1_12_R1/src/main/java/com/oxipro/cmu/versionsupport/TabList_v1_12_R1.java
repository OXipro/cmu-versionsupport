package com.oxipro.cmu.versionsupport;

import com.mojang.authlib.GameProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.server.v1_12_R1.IChatBaseComponent;
import net.minecraft.server.v1_12_R1.IScoreboardCriteria;
import net.minecraft.server.v1_12_R1.PacketPlayOutPlayerInfo;
import net.minecraft.server.v1_12_R1.PacketPlayOutScoreboardDisplayObjective;
import net.minecraft.server.v1_12_R1.PacketPlayOutScoreboardObjective;
import net.minecraft.server.v1_12_R1.PacketPlayOutScoreboardScore;
import net.minecraft.server.v1_12_R1.PacketPlayOutScoreboardTeam;
import net.minecraft.server.v1_12_R1.Scoreboard;
import net.minecraft.server.v1_12_R1.ScoreboardBaseCriteria;
import net.minecraft.server.v1_12_R1.ScoreboardObjective;
import net.minecraft.server.v1_12_R1.ScoreboardScore;
import net.minecraft.server.v1_12_R1.ScoreboardTeam;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_12_R1.util.CraftChatMessage;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TabList_v1_12_R1 extends TabListBase {

    private static final Field ACTION = field("a");
    private static final Field ENTRIES = field("b");

    @Override
    public void show(Player viewer, UUID id, String name, Component text, Component prefix, Component suffix, String team, TabObjective objective, int score, Component scoreText) {
        if (!TabLists.shown(viewer, id, name)) {
            return;
        }
        String entry = TabLists.entry(name);
        String teamId = teamId(team, entry);
        boolean create = teamNeeded(viewer, teamId);
        Component line = TabLists.line(text, prefix, suffix);
        IChatBaseComponent display = text(line);
        String formatted = CraftChatMessage.fromComponent(display);
        String teamPrefix = "";
        String teamSuffix = "";
        int at = formatted == null || entry.isEmpty() ? -1 : formatted.indexOf(entry);
        if (at >= 0) {
            teamPrefix = TabLists.clip(formatted.substring(0, at), 16);
            teamSuffix = TabLists.clip(formatted.substring(at + entry.length()), 16);
            display = null;
        }
        send(viewer, teamPacket(teamId, create ? 0 : 2, teamPrefix, teamSuffix));
        send(viewer, teamPlayers(teamId, entry, 3));
        track(viewer, teamId, entry);
        send(viewer, info(id, entry, PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER, display));
        score(viewer, entry, score, false, objective);
        if (display != null && formatted != null && !formatted.isEmpty() && !formatted.equals(entry)) {
            score(viewer, TabLists.clip(formatted, 40), score, false, objective);
        }
    }

    @Override
    public void hide(Player viewer, UUID id, String name, String team) {
        if (viewer == null || id == null) {
            return;
        }
        String entry = name == null || name.isEmpty() ? "" : TabLists.entry(name);
        send(viewer, info(id, entry.isEmpty() ? " " : entry, PacketPlayOutPlayerInfo.EnumPlayerInfoAction.REMOVE_PLAYER, text(null)));
        if (entry.isEmpty()) {
            return;
        }
        String teamId = teamId(team, entry);
        send(viewer, teamPlayers(teamId, entry, 4));
        if (release(viewer, teamId, entry)) {
            send(viewer, teamPacket(teamId, 1));
        }
        score(viewer, entry, 0, true, heldObjective(viewer));
    }

    @Override
    public void score(Player viewer, String name, int score, Component scoreText) {
        if (!TabLists.scored(viewer, name)) {
            return;
        }
        score(viewer, TabLists.entry(name), score, false, heldObjective(viewer));
    }

    private void score(Player viewer, String name, int value, boolean remove, TabObjective kind) {
        Scoreboard board = new Scoreboard();
        ScoreboardObjective objective = board.registerObjective(TabLists.OBJECTIVE, criteria(kind));
        objective.setDisplayName(" ");
        objective.a(render(kind));
        if (remove) {
            send(viewer, new PacketPlayOutScoreboardScore(name, objective));
            return;
        }
        ScoreboardScore row = new ScoreboardScore(board, objective, name);
        row.setScore(Math.max(0, value));
        send(viewer, new PacketPlayOutScoreboardScore(row));
    }

    private static PacketPlayOutScoreboardTeam teamPacket(String teamId, int mode) {
        return teamPacket(teamId, mode, "", "");
    }

    private static PacketPlayOutScoreboardTeam teamPacket(String teamId, int mode, String prefix, String suffix) {
        ScoreboardTeam team = new ScoreboardTeam(new Scoreboard(), teamId);
        team.setPrefix(prefix == null ? "" : prefix);
        team.setSuffix(suffix == null ? "" : suffix);
        team.setNameTagVisibility(net.minecraft.server.v1_12_R1.ScoreboardTeamBase.EnumNameTagVisibility.NEVER);
        team.setCollisionRule(net.minecraft.server.v1_12_R1.ScoreboardTeamBase.EnumTeamPush.NEVER);
        return new PacketPlayOutScoreboardTeam(team, mode);
    }

    private static PacketPlayOutScoreboardTeam teamPlayers(String teamId, String name, int mode) {
        ScoreboardTeam team = new ScoreboardTeam(new Scoreboard(), teamId);
        return new PacketPlayOutScoreboardTeam(team, Collections.singletonList(name), mode);
    }

    private static PacketPlayOutPlayerInfo info(UUID id, String name, PacketPlayOutPlayerInfo.EnumPlayerInfoAction action, IChatBaseComponent display) {
        PacketPlayOutPlayerInfo packet = new PacketPlayOutPlayerInfo();
        if (ACTION == null || ENTRIES == null) {
            return packet;
        }
        try {
            ACTION.set(packet, action);
            List entries = (List) ENTRIES.get(packet);
            entries.add(packet.new PlayerInfoData(
                    profile(id, name),
                    1,
                    net.minecraft.server.v1_12_R1.EnumGamemode.SURVIVAL,
                    display
            ));
        } catch (IllegalAccessException ignored) {
        }
        return packet;
    }


    private static IChatBaseComponent text(Component component) {
        Component value = component == null ? Component.empty() : component;
        return IChatBaseComponent.ChatSerializer.a(GsonComponentSerializer.gson().serialize(value));
    }

    private static void send(Player viewer, net.minecraft.server.v1_12_R1.Packet packet) {
        if (packet == null) {
            return;
        }
        ((CraftPlayer) viewer).getHandle().playerConnection.sendPacket(packet);
    }

    private static Field field(String name) {
        try {
            Field field = PacketPlayOutPlayerInfo.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException ignored) {
            return null;
        }
    }

    private static IScoreboardCriteria.EnumScoreboardHealthDisplay render(TabObjective kind) {
        return kind == TabObjective.HEARTS
                ? IScoreboardCriteria.EnumScoreboardHealthDisplay.HEARTS
                : IScoreboardCriteria.EnumScoreboardHealthDisplay.INTEGER;
    }

    private static IScoreboardCriteria criteria(TabObjective kind) {
        return kind == TabObjective.HEARTS ? HEARTS : IScoreboardCriteria.b;
    }

    private static final class HeartsCriteria extends ScoreboardBaseCriteria {

        private HeartsCriteria() {
            super("cme-hearts");
        }

        @Override
        public IScoreboardCriteria.EnumScoreboardHealthDisplay c() {
            return IScoreboardCriteria.EnumScoreboardHealthDisplay.HEARTS;
        }
    }

    private static final IScoreboardCriteria HEARTS = new HeartsCriteria();

    private static GameProfile profile(UUID id, String name) {
        GameProfile profile = new GameProfile(id, name);
        String[] skin = TabSkins.get(id);
        if (skin == null || skin.length == 0 || skin[0] == null || skin[0].isEmpty()) {
            return profile;
        }
        com.mojang.authlib.properties.Property property = skin.length < 2 || skin[1] == null || skin[1].isEmpty()
                ? new com.mojang.authlib.properties.Property("textures", skin[0])
                : new com.mojang.authlib.properties.Property("textures", skin[0], skin[1]);
        profile.getProperties().put("textures", property);
        return profile;
    }

    @Override
    public String[] skin(Player player) {
        if (player == null) {
            return null;
        }
        GameProfile profile = ((CraftPlayer) player).getProfile();
        if (profile == null || profile.getProperties() == null || profile.getProperties().get("textures") == null) {
            return null;
        }
        for (com.mojang.authlib.properties.Property property : profile.getProperties().get("textures")) {
            if (property == null || property.getValue() == null) {
                continue;
            }
            return new String[]{property.getValue(), property.getSignature()};
        }
        return null;
    }

}

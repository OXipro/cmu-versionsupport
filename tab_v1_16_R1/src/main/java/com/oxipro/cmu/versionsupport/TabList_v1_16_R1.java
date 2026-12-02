package com.oxipro.cmu.versionsupport;

import com.mojang.authlib.GameProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.server.v1_16_R1.ChatComponentText;
import net.minecraft.server.v1_16_R1.EnumGamemode;
import net.minecraft.server.v1_16_R1.IChatBaseComponent;
import net.minecraft.server.v1_16_R1.IScoreboardCriteria;
import net.minecraft.server.v1_16_R1.PacketPlayOutPlayerInfo;
import net.minecraft.server.v1_16_R1.PacketPlayOutScoreboardDisplayObjective;
import net.minecraft.server.v1_16_R1.PacketPlayOutScoreboardObjective;
import net.minecraft.server.v1_16_R1.PacketPlayOutScoreboardScore;
import net.minecraft.server.v1_16_R1.PacketPlayOutScoreboardTeam;
import net.minecraft.server.v1_16_R1.Scoreboard;
import net.minecraft.server.v1_16_R1.ScoreboardObjective;
import net.minecraft.server.v1_16_R1.ScoreboardServer;
import net.minecraft.server.v1_16_R1.ScoreboardTeam;
import org.bukkit.craftbukkit.v1_16_R1.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_16_R1.util.CraftChatMessage;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TabList_v1_16_R1 extends TabListBase {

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
        send(viewer, teamPacket(teamId, prefix, suffix, create ? 0 : 2));
        send(viewer, teamPlayers(teamId, entry, 3));
        track(viewer, teamId, entry);
        send(viewer, info(id, entry, PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER, text(text)));
        send(viewer, new PacketPlayOutScoreboardScore(ScoreboardServer.Action.CHANGE, TabLists.OBJECTIVE, entry, Math.max(0, score)));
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
            send(viewer, teamPacket(teamId, null, null, 1));
        }
        send(viewer, new PacketPlayOutScoreboardScore(ScoreboardServer.Action.REMOVE, TabLists.OBJECTIVE, entry, 0));
    }

    @Override
    public void score(Player viewer, String name, int score, Component scoreText) {
        if (!TabLists.scored(viewer, name)) {
            return;
        }
        send(viewer, new PacketPlayOutScoreboardScore(ScoreboardServer.Action.CHANGE, TabLists.OBJECTIVE, TabLists.entry(name), Math.max(0, score)));
    }

    private void ensure(Player viewer, TabObjective kind) {
        int action = objectiveAction(viewer, kind);
        if (action == 0) {
            return;
        }
        ScoreboardObjective objective = new ScoreboardObjective(
                new Scoreboard(),
                TabLists.OBJECTIVE,
                IScoreboardCriteria.DUMMY,
                text(Component.empty()),
                render(kind)
        );
        send(viewer, new PacketPlayOutScoreboardObjective(objective, 2));
        send(viewer, new PacketPlayOutScoreboardDisplayObjective(0, objective));
    }

    private static PacketPlayOutScoreboardTeam teamPacket(String teamId, Component prefix, Component suffix, int mode) {
        ScoreboardTeam team = new ScoreboardTeam(new Scoreboard(), teamId);
        team.setPrefix(text(prefix));
        team.setSuffix(text(suffix));
        team.setNameTagVisibility(net.minecraft.server.v1_16_R1.ScoreboardTeamBase.EnumNameTagVisibility.NEVER);
        team.setCollisionRule(net.minecraft.server.v1_16_R1.ScoreboardTeamBase.EnumTeamPush.NEVER);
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
                    EnumGamemode.SURVIVAL,
                    display
            ));
        } catch (IllegalAccessException ignored) {
        }
        return packet;
    }

    private static IChatBaseComponent text(Component component) {
        try {
            return net.minecraft.server.v1_16_R1.IChatBaseComponent.ChatSerializer.a(GsonComponentSerializer.gson().serialize(component == null ? Component.empty() : component));
        } catch (RuntimeException ignored) {
            return net.minecraft.server.v1_16_R1.IChatBaseComponent.ChatSerializer.a("{\"text\":\"\"}");
        }
    }

    private static void send(Player viewer, net.minecraft.server.v1_16_R1.Packet packet) {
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

package com.oxipro.cmu.versionsupport;

import com.mojang.authlib.GameProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.PacketPlayOutScoreboardDisplayObjective;
import net.minecraft.network.protocol.game.PacketPlayOutScoreboardObjective;
import net.minecraft.network.protocol.game.PacketPlayOutScoreboardScore;
import net.minecraft.network.protocol.game.PacketPlayOutScoreboardTeam;
import net.minecraft.server.ScoreboardServer;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.ScoreboardTeam;
import net.minecraft.world.scores.ScoreboardTeamBase;
import net.minecraft.world.scores.ScoreboardObjective;
import net.minecraft.world.scores.criteria.IScoreboardCriteria;
import org.bukkit.craftbukkit.v1_19_R1.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_19_R1.util.CraftChatMessage;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TabList_v1_19_R1 extends TabListBase {

    @Override
    protected int teamLimit() {
        return TabLists.TEAM_LIMIT;
    }

    @Override
    public void show(Player viewer, UUID id, String name, Component text, Component prefix, Component suffix, String team, TabObjective objective, int score, Component scoreText) {
        if (!TabLists.shown(viewer, id, name)) {
            return;
        }
        String entry = TabLists.entry(name);
        String teamId = teamId(team, entry);
        ScoreboardTeam nmsTeam = team(teamId, prefix, suffix);
        send(viewer, PacketPlayOutScoreboardTeam.a(nmsTeam, teamNeeded(viewer, teamId)));
        send(viewer, PacketPlayOutScoreboardTeam.a(nmsTeam, entry, PacketPlayOutScoreboardTeam.a.a));
        track(viewer, teamId, entry);
        send(viewer, info(id, entry, true, text(text)));
        ensure(viewer, objective);
        send(viewer, new PacketPlayOutScoreboardScore(ScoreboardServer.Action.a, TabLists.OBJECTIVE, entry, Math.max(0, score)));
    }

    @Override
    public void hide(Player viewer, UUID id, String name, String team) {
        if (viewer == null || id == null) {
            return;
        }
        String entry = name == null || name.isEmpty() ? "" : TabLists.entry(name);
        send(viewer, info(id, entry.isEmpty() ? " " : entry, false, text(null)));
        if (entry.isEmpty()) {
            return;
        }
        String teamId = teamId(team, entry);
        ScoreboardTeam nmsTeam = team(teamId, null, null);
        send(viewer, PacketPlayOutScoreboardTeam.a(nmsTeam, entry, PacketPlayOutScoreboardTeam.a.b));
        if (release(viewer, teamId, entry)) {
            send(viewer, PacketPlayOutScoreboardTeam.a(nmsTeam));
        }
        send(viewer, new PacketPlayOutScoreboardScore(ScoreboardServer.Action.b, TabLists.OBJECTIVE, entry, 0));
    }

    @Override
    public void score(Player viewer, String name, int score, Component scoreText) {
        if (!TabLists.scored(viewer, name)) {
            return;
        }
        String entry = TabLists.entry(name);
        ensure(viewer, heldObjective(viewer));
        send(viewer, new PacketPlayOutScoreboardScore(ScoreboardServer.Action.a, TabLists.OBJECTIVE, entry, Math.max(0, score)));
    }

    private void ensure(Player viewer, TabObjective kind) {
        int action = objectiveAction(viewer, kind);
        if (action == 0) {
            return;
        }
        ScoreboardObjective objective = new ScoreboardObjective(
                new Scoreboard(),
                TabLists.OBJECTIVE,
                IScoreboardCriteria.a,
                text(Component.empty()),
                render(kind)
        );
        if (action == 2) {
            send(viewer, new PacketPlayOutScoreboardObjective(objective, 1));
        }
        send(viewer, new PacketPlayOutScoreboardObjective(objective, 0));
        send(viewer, new PacketPlayOutScoreboardDisplayObjective(0, objective));
    }

    private static ScoreboardTeam team(String teamId, Component prefix, Component suffix) {
        ScoreboardTeam team = new ScoreboardTeam(new Scoreboard(), teamId);
                team.b(text(prefix));
        team.c(text(suffix));
        team.a(ScoreboardTeamBase.EnumNameTagVisibility.b);
        team.a(ScoreboardTeamBase.EnumTeamPush.b);
        return team;
    }

    private static IChatBaseComponent text(Component component) {
        IChatBaseComponent parsed = CraftChatMessage.fromJSONOrNull(GsonComponentSerializer.gson().serialize(component == null ? Component.empty() : component));
        return parsed == null ? CraftChatMessage.fromStringOrNull("") : parsed;
    }

    private static net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo info(UUID id, String name, boolean add, IChatBaseComponent display) {
        net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo packet = new net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo(
                add ? net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo.EnumPlayerInfoAction.a
                        : net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo.EnumPlayerInfoAction.e,
                Collections.<net.minecraft.server.level.EntityPlayer>emptyList());
        if (ENTRIES == null) {
            return packet;
        }
        try {
            List entries = (List) ENTRIES.get(packet);
            entries.add(new net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo.PlayerInfoData(
                    new GameProfile(id, name),
                    1,
                    net.minecraft.world.level.EnumGamemode.a,
                    display, null
            ));
        } catch (IllegalAccessException ignored) {
        }
        return packet;
    }

    private static final Field ENTRIES = field();

    private static Field field() {
        try {
            Field field = net.minecraft.network.protocol.game.PacketPlayOutPlayerInfo.class.getDeclaredField("b");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException ignored) {
            return null;
        }
    }


    private static void send(Player viewer, Packet<?> packet) {
        if (packet == null) {
            return;
        }
        ((CraftPlayer) viewer).getHandle().b.a(packet);
    }

    private static IScoreboardCriteria.EnumScoreboardHealthDisplay render(TabObjective kind) {
        return kind == TabObjective.HEARTS
                ? IScoreboardCriteria.EnumScoreboardHealthDisplay.b
                : IScoreboardCriteria.EnumScoreboardHealthDisplay.a;
    }
}

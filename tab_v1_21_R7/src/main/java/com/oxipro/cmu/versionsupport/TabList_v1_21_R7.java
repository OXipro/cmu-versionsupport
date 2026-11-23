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
import org.bukkit.craftbukkit.v1_21_R7.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_21_R7.util.CraftChatMessage;
import org.bukkit.entity.Player;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TabList_v1_21_R7 extends TabListBase {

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
        send(viewer, players(nmsTeam, entry, "ADD"));
        track(viewer, teamId, entry);
        send(viewer, info(id, entry, text(text)));
        ensure(viewer, objective);
        send(viewer, new PacketPlayOutScoreboardScore(entry, TabLists.OBJECTIVE, Math.max(0, score), java.util.Optional.empty(), format(objective, scoreText)));
    }

    @Override
    public void hide(Player viewer, UUID id, String name, String team) {
        if (viewer == null || id == null) {
            return;
        }
        String entry = name == null || name.isEmpty() ? "" : TabLists.entry(name);
        send(viewer, new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(Collections.singletonList(id)));
        if (entry.isEmpty()) {
            return;
        }
        String teamId = teamId(team, entry);
        ScoreboardTeam nmsTeam = team(teamId, null, null);
        send(viewer, players(nmsTeam, entry, "REMOVE"));
        if (release(viewer, teamId, entry)) {
            send(viewer, PacketPlayOutScoreboardTeam.a(nmsTeam));
        }
        send(viewer, new net.minecraft.network.protocol.game.ClientboundResetScorePacket(entry, TabLists.OBJECTIVE));
    }

    @Override
    public void score(Player viewer, String name, int score, Component scoreText) {
        if (!TabLists.scored(viewer, name)) {
            return;
        }
        String entry = TabLists.entry(name);
        ensure(viewer, heldObjective(viewer));
        send(viewer, new PacketPlayOutScoreboardScore(entry, TabLists.OBJECTIVE, Math.max(0, score), java.util.Optional.empty(), format(heldObjective(viewer), scoreText)));
    }

    private void ensure(Player viewer, TabObjective kind) {
        int action = objectiveAction(viewer, kind);
        if (action == 0) {
            return;
        }
        ScoreboardObjective objective = new ScoreboardObjective(
                new Scoreboard(),
                TabLists.OBJECTIVE,
                IScoreboardCriteria.c,
                text(Component.empty()),
                render(kind), false, null
        );
        if (action == 2) {
            send(viewer, new PacketPlayOutScoreboardObjective(objective, 1));
        }
        send(viewer, new PacketPlayOutScoreboardObjective(objective, 0));
        send(viewer, new PacketPlayOutScoreboardDisplayObjective(net.minecraft.world.scores.DisplaySlot.a, objective));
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

    private static net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket info(UUID id, String name, IChatBaseComponent display) {
        net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket packet =
                net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.a(Collections.<net.minecraft.server.level.EntityPlayer>emptyList());
        if (ENTRIES != null) {
            ENTRIES.set(packet, Collections.singletonList(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.b(
                    id,
                    new GameProfile(id, name),
                    true,
                    1,
                    net.minecraft.world.level.EnumGamemode.a,
                    display, true, 0, null
            )));
        }
        return packet;
    }

    private static final VarHandle ENTRIES = entries();

    private static VarHandle entries() {
        try {
            return MethodHandles.privateLookupIn(
                    net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.class,
                    MethodHandles.lookup()
            ).findVarHandle(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.class, "c", List.class);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }


    private static PacketPlayOutScoreboardTeam players(ScoreboardTeam team, String name, String action) {
        try {
            Class<?> type = Class.forName("net.minecraft.network.protocol.game.PacketPlayOutScoreboardTeam$a");
            Object value = Enum.valueOf(type.asSubclass(Enum.class), action);
            java.lang.reflect.Method method = PacketPlayOutScoreboardTeam.class.getMethod("a", ScoreboardTeam.class, String.class, type);
            return (PacketPlayOutScoreboardTeam) method.invoke(null, team, name, value);
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    private static void send(Player viewer, Packet<?> packet) {
        if (packet == null) {
            return;
        }
        ((CraftPlayer) viewer).getHandle().g.sendPacket(packet);
    }

    private static java.util.Optional<net.minecraft.network.chat.numbers.NumberFormat> format(TabObjective kind, Component scoreText) {
        if (kind != TabObjective.TEXT || TabLists.blank(scoreText)) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(new net.minecraft.network.chat.numbers.FixedFormat(text(scoreText)));
    }

    private static IScoreboardCriteria.EnumScoreboardHealthDisplay render(TabObjective kind) {
        return kind == TabObjective.HEARTS
                ? IScoreboardCriteria.EnumScoreboardHealthDisplay.b
                : IScoreboardCriteria.EnumScoreboardHealthDisplay.a;
    }
}

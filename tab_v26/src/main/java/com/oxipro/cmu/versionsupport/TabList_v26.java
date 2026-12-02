package com.oxipro.cmu.versionsupport;

import com.mojang.authlib.GameProfile;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.util.CraftChatMessage;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

public class TabList_v26 extends TabListBase {

    @Override
    protected int teamLimit() {
        return TabLists.TEAM_LIMIT;
    }

    @Override
    public void show(Player viewer, UUID id, String name, net.kyori.adventure.text.Component text, net.kyori.adventure.text.Component prefix, net.kyori.adventure.text.Component suffix, String team, TabObjective objective, int score, net.kyori.adventure.text.Component scoreText) {
        if (!TabLists.shown(viewer, id, name)) {
            return;
        }
        String entry = TabLists.entry(name);
        String teamId = teamId(team, entry);
        PlayerTeam nmsTeam = team(teamId, prefix, suffix);
        send(viewer, ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(nmsTeam, teamNeeded(viewer, teamId)));
        send(viewer, ClientboundSetPlayerTeamPacket.createPlayerPacket(nmsTeam, entry, ClientboundSetPlayerTeamPacket.Action.ADD));
        track(viewer, teamId, entry);
        send(viewer, info(id, entry, text(text)));
        send(viewer, score(entry, score, objective, scoreText));
    }

    @Override
    public void hide(Player viewer, UUID id, String name, String team) {
        if (viewer == null || id == null) {
            return;
        }
        send(viewer, new ClientboundPlayerInfoRemovePacket(Collections.singletonList(id)));
        if (name == null || name.isEmpty()) {
            return;
        }
        String entry = TabLists.entry(name);
        String teamId = teamId(team, entry);
        PlayerTeam nmsTeam = team(teamId, null, null);
        send(viewer, ClientboundSetPlayerTeamPacket.createPlayerPacket(nmsTeam, entry, ClientboundSetPlayerTeamPacket.Action.REMOVE));
        if (release(viewer, teamId, entry)) {
            send(viewer, ClientboundSetPlayerTeamPacket.createRemovePacket(nmsTeam));
        }
        send(viewer, new ClientboundResetScorePacket(entry, TabLists.OBJECTIVE));
    }

    @Override
    public void score(Player viewer, String name, int score, net.kyori.adventure.text.Component scoreText) {
        if (!TabLists.scored(viewer, name)) {
            return;
        }
        TabObjective kind = heldObjective(viewer);
        send(viewer, score(TabLists.entry(name), score, kind, scoreText));
    }

    private void ensure(Player viewer, TabObjective kind) {
        int action = objectiveAction(viewer, kind);
        if (action == 0) {
            return;
        }
        Objective objective = new Objective(
                new Scoreboard(),
                TabLists.OBJECTIVE,
                ObjectiveCriteria.DUMMY,
                Component.empty(),
                render(kind),
                false,
                null
        );
        send(viewer, new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_CHANGE));
        send(viewer, new ClientboundSetDisplayObjectivePacket(DisplaySlot.LIST, objective));
    }

    private static ClientboundSetScorePacket score(String name, int value, TabObjective kind, net.kyori.adventure.text.Component scoreText) {
        return new ClientboundSetScorePacket(name, TabLists.OBJECTIVE, Math.max(0, value), Optional.empty(), format(kind, scoreText));
    }

    private static PlayerTeam team(String teamId, net.kyori.adventure.text.Component prefix, net.kyori.adventure.text.Component suffix) {
        PlayerTeam team = new PlayerTeam(new Scoreboard(), teamId);
        team.setPlayerPrefix(text(prefix));
        team.setPlayerSuffix(text(suffix));
        team.setNameTagVisibility(Team.Visibility.NEVER);
        team.setCollisionRule(Team.CollisionRule.NEVER);
        return team;
    }

    private static ClientboundPlayerInfoUpdatePacket info(UUID id, String name, Component display) {
        ClientboundPlayerInfoUpdatePacket packet = ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(Collections.emptyList());
        return PacketEntries.fill(packet, Collections.singletonList(new ClientboundPlayerInfoUpdatePacket.Entry(
                    id,
                    profile(id, name),
                    true,
                    1,
                    GameType.SURVIVAL,
                    display,
                    true,
                    0,
                    null
            )));
    }

    private static Component text(net.kyori.adventure.text.Component component) {
        Component parsed = CraftChatMessage.fromJSONOrNull(GsonComponentSerializer.gson().serialize(component == null ? net.kyori.adventure.text.Component.empty() : component));
        return parsed == null ? Component.empty() : parsed;
    }

    private static void send(Player viewer, Packet<?> packet) {
        if (packet == null) {
            return;
        }
        ((CraftPlayer) viewer).getHandle().connection.send(packet);
    }


    private static java.util.Optional<net.minecraft.network.chat.numbers.NumberFormat> format(TabObjective kind, net.kyori.adventure.text.Component scoreText) {
        if (kind != TabObjective.TEXT || TabLists.blank(scoreText)) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(new net.minecraft.network.chat.numbers.FixedFormat(text(scoreText)));
    }

    private static ObjectiveCriteria.RenderType render(TabObjective kind) {
        return kind == TabObjective.HEARTS ? ObjectiveCriteria.RenderType.HEARTS : ObjectiveCriteria.RenderType.INTEGER;
    }

    private static GameProfile profile(UUID id, String name) {
        String[] skin = TabSkins.get(id);
        if (skin == null || skin.length == 0 || skin[0] == null || skin[0].isEmpty()) {
            return new GameProfile(id, name);
        }
        com.mojang.authlib.properties.Property property = skin.length < 2 || skin[1] == null || skin[1].isEmpty()
                ? new com.mojang.authlib.properties.Property("textures", skin[0])
                : new com.mojang.authlib.properties.Property("textures", skin[0], skin[1]);
        return new GameProfile(id, name, new com.mojang.authlib.properties.PropertyMap(
                com.google.common.collect.ImmutableMultimap.of("textures", property)));
    }

    @Override
    public String[] skin(Player player) {
        if (player == null) {
            return null;
        }
        GameProfile profile = ((CraftPlayer) player).getProfile();
        if (profile == null || profile.properties() == null || profile.properties().get("textures") == null) {
            return null;
        }
        for (com.mojang.authlib.properties.Property property : profile.properties().get("textures")) {
            if (property == null || property.value() == null) {
                continue;
            }
            return new String[]{property.value(), property.signature()};
        }
        return null;
    }

}

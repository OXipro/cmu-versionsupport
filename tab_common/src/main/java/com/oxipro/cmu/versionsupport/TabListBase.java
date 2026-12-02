package com.oxipro.cmu.versionsupport;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

abstract class TabListBase implements TabListSupport {

    private final Map<UUID, Viewer> viewers = new HashMap<UUID, Viewer>();

    protected int teamLimit() {
        return TabLists.TEAM_LIMIT_LEGACY;
    }

    protected final String teamId(String team, String entry) {
        return TabLists.teamId(team, entry, teamLimit());
    }

    protected final int objectiveAction(Player viewer, TabObjective objective) {
        Viewer state = state(viewer);
        TabObjective next = objective == null ? TabObjective.HEARTS : objective;
        state.objective = next;
        if (next == state.sent) {
            return 0;
        }
        state.sent = next;
        return 2;
    }

    protected final TabObjective heldObjective(Player viewer) {
        Viewer state = viewers.get(viewer.getUniqueId());
        if (state == null || state.entityId != viewer.getEntityId() || state.objective == null) {
            return TabObjective.INTEGER;
        }
        return state.objective;
    }

    protected final boolean teamNeeded(Player viewer, String team) {
        return state(viewer).teams.add(team);
    }

    protected final void track(Player viewer, String team, String entry) {
        Set<String> members = state(viewer).members.get(team);
        if (members == null) {
            members = new HashSet<String>();
            state(viewer).members.put(team, members);
        }
        members.add(entry);
    }

    protected final boolean release(Player viewer, String team, String entry) {
        Viewer state = viewers.get(viewer.getUniqueId());
        if (state == null || state.entityId != viewer.getEntityId()) {
            return true;
        }
        Set<String> members = state.members.get(team);
        if (members != null) {
            members.remove(entry);
            if (!members.isEmpty()) {
                return false;
            }
            state.members.remove(team);
        }
        state.teams.remove(team);
        return true;
    }

    @Override
    public void hold(Player viewer, TabObjective objective) {
        if (viewer == null) {
            return;
        }
        state(viewer).objective = objective == null ? TabObjective.INTEGER : objective;
    }

    @Override
    public TabObjective held(Player viewer) {
        if (viewer == null) {
            return TabObjective.INTEGER;
        }
        return heldObjective(viewer);
    }

    @Override
    public void forget(Player viewer) {
        if (viewer == null) {
            return;
        }
        viewers.remove(viewer.getUniqueId());
    }

    @Override
    public void skin(UUID id, String value, String signature) {
        TabSkins.put(id, value, signature);
    }

    @Override
    public void clearSkin(UUID id) {
        TabSkins.clear(id);
    }

    public abstract String[] skin(Player player);

    private Viewer state(Player viewer) {
        UUID id = viewer.getUniqueId();
        Viewer state = viewers.get(id);
        if (state == null || state.entityId != viewer.getEntityId()) {
            state = new Viewer(viewer.getEntityId());
            viewers.put(id, state);
        }
        return state;
    }

    private static final class Viewer {
        private final int entityId;
        private final Set<String> teams = new HashSet<String>();
        private final Map<String, Set<String>> members = new HashMap<String, Set<String>>();
        private TabObjective objective;
        private TabObjective sent;

        private Viewer(int entityId) {
            this.entityId = entityId;
        }
    }
}

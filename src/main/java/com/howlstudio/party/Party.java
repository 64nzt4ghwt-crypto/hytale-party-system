package com.howlstudio.party;

import java.util.*;

public class Party {
    private final UUID id;
    private UUID leader;
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Set<UUID> pendingInvites = new HashSet<>();

    public Party(UUID leader) {
        this.id = UUID.randomUUID();
        this.leader = leader;
        members.add(leader);
    }

    public UUID getId() { return id; }
    public UUID getLeader() { return leader; }
    public Set<UUID> getMembers() { return Collections.unmodifiableSet(members); }
    public int getSize() { return members.size(); }

    public void addMember(UUID uuid) { members.add(uuid); pendingInvites.remove(uuid); }
    public void removeMember(UUID uuid) { members.remove(uuid); }
    public boolean isMember(UUID uuid) { return members.contains(uuid); }
    public boolean isLeader(UUID uuid) { return leader.equals(uuid); }

    public void invite(UUID uuid) { pendingInvites.add(uuid); }
    public boolean hasPendingInvite(UUID uuid) { return pendingInvites.contains(uuid); }
    public void removeInvite(UUID uuid) { pendingInvites.remove(uuid); }

    /** Transfer leadership to next member, or null if empty after removal. */
    public boolean transferLeadershipIfNeeded(UUID departingUuid) {
        if (!leader.equals(departingUuid)) return false;
        for (UUID m : members) {
            if (!m.equals(departingUuid)) {
                leader = m;
                return true;
            }
        }
        return false;
    }
}

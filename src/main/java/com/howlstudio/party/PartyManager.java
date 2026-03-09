package com.howlstudio.party;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PartyManager {
    // UUID → Party (for members)
    private final Map<UUID, Party> partyByMember = new ConcurrentHashMap<>();
    // Party ID → Party
    private final Map<UUID, Party> parties = new ConcurrentHashMap<>();
    // UUID → display name cache
    private final Map<UUID, String> names = new ConcurrentHashMap<>();

    public void trackName(UUID uuid, String name) { names.put(uuid, name); }
    public String getName(UUID uuid) { return names.getOrDefault(uuid, uuid.toString().substring(0, 8)); }

    public Party getParty(UUID memberUuid) { return partyByMember.get(memberUuid); }

    public Party createParty(UUID leader) {
        Party p = new Party(leader);
        parties.put(p.getId(), p);
        partyByMember.put(leader, p);
        return p;
    }

    public void disbandParty(Party party) {
        for (UUID m : party.getMembers()) partyByMember.remove(m);
        parties.remove(party.getId());
    }

    public void addMember(Party party, UUID uuid) {
        party.addMember(uuid);
        partyByMember.put(uuid, party);
    }

    /** Remove member; returns true if party should be disbanded (empty after removal). */
    public boolean removeMember(Party party, UUID uuid) {
        party.transferLeadershipIfNeeded(uuid);
        party.removeMember(uuid);
        partyByMember.remove(uuid);
        if (party.getSize() == 0) {
            parties.remove(party.getId());
            return true;
        }
        return false;
    }

    public void onLeave(UUID uuid) {
        Party p = partyByMember.get(uuid);
        if (p != null) removeMember(p, uuid);
    }

    /** Find a UUID by display name (case-insensitive). */
    public UUID findByName(String name) {
        for (Map.Entry<UUID, String> e : names.entrySet()) {
            if (e.getValue().equalsIgnoreCase(name)) return e.getKey();
        }
        return null;
    }
}

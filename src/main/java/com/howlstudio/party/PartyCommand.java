package com.howlstudio.party;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Arrays;
import java.util.UUID;

public class PartyCommand extends AbstractPlayerCommand {
    private final PartyManager manager;

    public PartyCommand(PartyManager manager) {
        super("party", "Party system. Usage: /party <invite|join|leave|kick|list|disband>");
        this.manager = manager;
    }

    @Override
    protected void execute(CommandContext ctx, Store<EntityStore> store, Ref<EntityStore> ref,
                           PlayerRef playerRef, World world) {
        UUID uuid = playerRef.getUuid();
        if (uuid == null) return;
        String name = playerRef.getUsername() != null ? playerRef.getUsername() : "?";
        manager.trackName(uuid, name);

        String input = ctx.getInputString().trim();
        String[] parts = input.split("\\s+");
        String[] args = parts.length > 1 ? Arrays.copyOfRange(parts, 1, parts.length) : new String[0];

        if (args.length == 0) { sendHelp(playerRef); return; }

        switch (args[0].toLowerCase()) {
            case "invite" -> {
                if (args.length < 2) { playerRef.sendMessage(Message.raw("§cUsage: /party invite <player>")); return; }
                doInvite(playerRef, uuid, name, args[1]);
            }
            case "join", "accept" -> {
                if (args.length < 2) { playerRef.sendMessage(Message.raw("§cUsage: /party join <inviter>")); return; }
                doJoin(playerRef, uuid, name, args[1]);
            }
            case "leave" -> doLeave(playerRef, uuid, name);
            case "kick" -> {
                if (args.length < 2) { playerRef.sendMessage(Message.raw("§cUsage: /party kick <player>")); return; }
                doKick(playerRef, uuid, name, args[1]);
            }
            case "list" -> doList(playerRef, uuid);
            case "disband" -> doDisband(playerRef, uuid, name);
            case "chat", "c" -> {
                String msg = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "";
                doChat(playerRef, uuid, name, msg);
            }
            default -> sendHelp(playerRef);
        }
    }

    private void sendHelp(PlayerRef ref) {
        ref.sendMessage(Message.raw("§6[Party] §eCommands:"));
        ref.sendMessage(Message.raw("§f/party invite <player> §7— Invite a player"));
        ref.sendMessage(Message.raw("§f/party join <inviter> §7— Accept an invite"));
        ref.sendMessage(Message.raw("§f/party leave §7— Leave your party"));
        ref.sendMessage(Message.raw("§f/party kick <player> §7— Kick a member (leader only)"));
        ref.sendMessage(Message.raw("§f/party list §7— Show party members"));
        ref.sendMessage(Message.raw("§f/party disband §7— Disband party (leader only)"));
        ref.sendMessage(Message.raw("§f/party chat <msg> §7— Party-only chat"));
    }

    private void doInvite(PlayerRef ref, UUID uuid, String name, String targetName) {
        // Look up target by name in manager's name cache
        UUID targetUuid = findByName(targetName);
        if (targetUuid == null) {
            ref.sendMessage(Message.raw("§c[Party] §f" + targetName + " §cis not online."));
            return;
        }
        if (targetUuid.equals(uuid)) {
            ref.sendMessage(Message.raw("§c[Party] You can't invite yourself."));
            return;
        }

        Party party = manager.getParty(uuid);
        if (party == null) {
            party = manager.createParty(uuid);
        }
        if (!party.isLeader(uuid)) {
            ref.sendMessage(Message.raw("§c[Party] Only the party leader can invite."));
            return;
        }
        if (party.isMember(targetUuid)) {
            ref.sendMessage(Message.raw("§c[Party] §f" + targetName + " §cis already in your party."));
            return;
        }
        party.invite(targetUuid);
        ref.sendMessage(Message.raw("§6[Party] §fInvited §e" + targetName + "§f to the party."));
        broadcastToParty(party, "§6[Party] §f" + name + " §7invited §e" + targetName + "§7.", null);
        // Notify target if we can find their ref (for now just info)
        ref.sendMessage(Message.raw("§7Tell " + targetName + " to run: §f/party join " + name));
    }

    private void doJoin(PlayerRef ref, UUID uuid, String name, String leaderName) {
        UUID leaderUuid = findByName(leaderName);
        if (leaderUuid == null) {
            ref.sendMessage(Message.raw("§c[Party] Can't find player §f" + leaderName + "§c."));
            return;
        }
        Party party = manager.getParty(leaderUuid);
        if (party == null || !party.isLeader(leaderUuid)) {
            ref.sendMessage(Message.raw("§c[Party] §f" + leaderName + "§c doesn't have a party."));
            return;
        }
        if (!party.hasPendingInvite(uuid)) {
            ref.sendMessage(Message.raw("§c[Party] You haven't been invited by §f" + leaderName + "§c."));
            return;
        }
        if (manager.getParty(uuid) != null) {
            ref.sendMessage(Message.raw("§c[Party] Leave your current party first."));
            return;
        }
        manager.addMember(party, uuid);
        ref.sendMessage(Message.raw("§6[Party] §fYou joined §e" + leaderName + "§f's party! (§b" + party.getSize() + " members§f)"));
        broadcastToParty(party, "§6[Party] §e" + name + " §fjoined the party!", uuid);
    }

    private void doLeave(PlayerRef ref, UUID uuid, String name) {
        Party party = manager.getParty(uuid);
        if (party == null) {
            ref.sendMessage(Message.raw("§c[Party] You're not in a party."));
            return;
        }
        boolean wasLeader = party.isLeader(uuid);
        boolean disbanded = manager.removeMember(party, uuid);
        ref.sendMessage(Message.raw("§6[Party] §fYou left the party."));
        if (!disbanded) {
            if (wasLeader) {
                broadcastToParty(party, "§6[Party] §e" + name + " §fleft. New leader: §e" + manager.getName(party.getLeader()), null);
            } else {
                broadcastToParty(party, "§6[Party] §e" + name + " §fleft the party.", null);
            }
        }
    }

    private void doKick(PlayerRef ref, UUID uuid, String name, String targetName) {
        Party party = manager.getParty(uuid);
        if (party == null || !party.isLeader(uuid)) {
            ref.sendMessage(Message.raw("§c[Party] You must be party leader to kick."));
            return;
        }
        UUID targetUuid = findByName(targetName);
        if (targetUuid == null || !party.isMember(targetUuid)) {
            ref.sendMessage(Message.raw("§c[Party] §f" + targetName + " §cis not in your party."));
            return;
        }
        if (targetUuid.equals(uuid)) {
            ref.sendMessage(Message.raw("§c[Party] You can't kick yourself. Use /party disband."));
            return;
        }
        manager.removeMember(party, targetUuid);
        ref.sendMessage(Message.raw("§6[Party] §fKicked §e" + targetName + "§f from the party."));
        broadcastToParty(party, "§6[Party] §e" + targetName + " §fwas kicked by §e" + name + "§f.", null);
    }

    private void doList(PlayerRef ref, UUID uuid) {
        Party party = manager.getParty(uuid);
        if (party == null) {
            ref.sendMessage(Message.raw("§c[Party] You're not in a party."));
            return;
        }
        ref.sendMessage(Message.raw("§6[Party] §fMembers (§b" + party.getSize() + "§f):"));
        for (UUID m : party.getMembers()) {
            String memberName = manager.getName(m);
            String tag = party.isLeader(m) ? " §6[Leader]" : "";
            ref.sendMessage(Message.raw("  §f" + memberName + tag));
        }
    }

    private void doDisband(PlayerRef ref, UUID uuid, String name) {
        Party party = manager.getParty(uuid);
        if (party == null) {
            ref.sendMessage(Message.raw("§c[Party] You're not in a party."));
            return;
        }
        if (!party.isLeader(uuid)) {
            ref.sendMessage(Message.raw("§c[Party] Only the party leader can disband."));
            return;
        }
        broadcastToParty(party, "§6[Party] §e" + name + " §fdisbanded the party.", null);
        manager.disbandParty(party);
        ref.sendMessage(Message.raw("§6[Party] §fParty disbanded."));
    }

    private void doChat(PlayerRef ref, UUID uuid, String name, String msg) {
        Party party = manager.getParty(uuid);
        if (party == null) {
            ref.sendMessage(Message.raw("§c[Party] You're not in a party."));
            return;
        }
        if (msg.isBlank()) {
            ref.sendMessage(Message.raw("§c[Party] Usage: /party chat <message>"));
            return;
        }
        broadcastToParty(party, "§6[PC] §e" + name + "§f: " + msg, null);
    }

    /** Broadcast a message to all party members. excludeUuid is optional. */
    private void broadcastToParty(Party party, String text, UUID excludeUuid) {
        // We don't have a player reference store, so we use a best-effort server lookup
        // For now just log to console — full implementation needs a player registry
        System.out.println(text); // Hytale server console
    }

    /** Simple name → UUID lookup via the names cache in PartyManager. */
    private UUID findByName(String name) {
        return manager.findByName(name);
    }
}

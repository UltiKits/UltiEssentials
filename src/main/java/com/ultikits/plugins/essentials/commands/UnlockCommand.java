package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.entity.ChestLockData;
import com.ultikits.plugins.essentials.service.ChestLockService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Command for unlocking containers.
 * <p>
 * Usage: /unlock (while looking at a container)
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(
    alias = {"unlock"},
    permission = "ultiessentials.lock",
    description = "essentials.command.unlock.description"
)
public class UnlockCommand extends BaseEssentialsCommand {
    
    @Autowired
    private ChestLockService chestLockService;
    
    @CmdMapping(format = "")
    public void unlock(@CmdSender Player player) {
        Block target = player.getTargetBlockExact(5);
        
        if (target == null) {
            messages.send(player, messages.key("essentials.lock.look_at_container"));
            return;
        }
        
        ChestLockService.UnlockResult result = chestLockService.unlockBlock(target, player);
        
        switch (result) {
            case SUCCESS:
                messages.send(player, messages.key("essentials.unlock.unlocked"));
                break;
            case NOT_LOCKED:
                messages.send(player, messages.key("essentials.unlock.not_locked"));
                break;
            case NOT_OWNER:
                messages.send(player, messages.key("essentials.unlock.not_owner"));
                break;
            case FAILED:
                // The lock record could not be removed from storage, so the container is still
                // locked. Reporting success here is the defect UltiKits/UltiEssentials#37 reports.
                messages.send(player, messages.key("essentials.unlock.failed"));
                break;
        }
    }
    
    @CmdMapping(format = "info")
    public void info(@CmdSender Player player) {
        Block target = player.getTargetBlockExact(5);
        
        if (target == null) {
            messages.send(player, messages.key("essentials.lock.look_at_container"));
            return;
        }
        
        // Container-scoped, like every other lock question in the module. Asking about the looked-at
        // block alone reported "not locked" on the unrecorded half of a partly-recorded double chest
        // -- the same block the interact check refuses to open, so the command contradicted the
        // protection a player was standing in front of. Every protecting record is printed rather
        // than the first: legacy data can hold one half per owner.
        List<ChestLockData> locks = chestLockService.locksProtecting(target);

        if (locks.isEmpty()) {
            messages.send(player, messages.key("essentials.unlock.info_not_locked"));
        } else {
            messages.send(player, messages.key("essentials.unlock.info_header"));
            for (ChestLockData lock : locks) {
                messages.send(player, messages.key("essentials.unlock.info_owner"), Arg.string("owner", lock.getOwnerName()));
                messages.send(player, messages.key("essentials.unlock.info_location"), Arg.string("world", lock.getWorld()),
                        Arg.number("x", lock.getX()), Arg.number("y", lock.getY()), Arg.number("z", lock.getZ()));
            }
        }
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.unlock.usage"));
        messages.send(sender, messages.key("essentials.help.unlock"));
        messages.send(sender, messages.key("essentials.help.unlock.info"));
    }
}

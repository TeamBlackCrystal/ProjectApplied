package xyz.akirin.projectapplied.tile;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public interface IMachineTile {

    /** Server side only. */
    default boolean onActivated(EntityPlayer player) {
        return false;
    }

    /** Contents to drop when the block is broken. */
    void addDrops(List<ItemStack> drops);
}

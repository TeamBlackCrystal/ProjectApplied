package xyz.akirin.projectapplied.tile;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Executes transmutation jobs pushed by an adjacent Transmutation Interface. The EMC is already paid when the job
 * arrives; after a short delay the result is handed back to an adjacent interface for injection into the ME network.
 */
public class TileTransmutationAssembler extends TileEntity implements IMachineTile {

    static final int CRAFT_TICKS = 4;

    private ItemStack buffer;
    private int progress;

    /** @param output the job's output, or null to ask whether there is any room at all. */
    public boolean canAccept(ItemStack output) {
        if (buffer == null) return true;
        if (buffer.stackSize >= buffer.getMaxStackSize()) return false;
        return output == null || ItemStack.areItemStacksEqual(withSize(buffer, 1), withSize(output, 1));
    }

    public void accept(ItemStack output) {
        if (buffer == null) {
            buffer = output.copy();
            progress = 0;
        } else {
            buffer.stackSize += output.stackSize;
        }
        markDirty();
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote || buffer == null || ++progress < CRAFT_TICKS) return;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ);
            if (te instanceof TileTransmutationInterface iface) {
                buffer = iface.inject(buffer);
                if (buffer == null) break;
            }
        }
        progress = 0; // retry later if the network was full
        markDirty();
    }

    private static ItemStack withSize(ItemStack s, int size) {
        ItemStack c = s.copy();
        c.stackSize = size;
        return c;
    }

    @Override
    public void addDrops(List<ItemStack> drops) {
        if (buffer != null) drops.add(buffer);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (buffer != null) tag.setTag("buffer", buffer.writeToNBT(new NBTTagCompound()));
        tag.setInteger("progress", progress);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        buffer = tag.hasKey("buffer") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("buffer")) : null;
        progress = tag.getInteger("progress");
    }
}

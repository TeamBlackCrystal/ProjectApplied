package xyz.akirin.projectapplied.tile;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.security.MachineSource;
import appeng.api.storage.data.IAEItemStack;
import appeng.me.GridAccessException;
import appeng.tile.TileEvent;
import appeng.tile.events.TileEventType;
import appeng.tile.grid.AENetworkTile;
import appeng.util.item.AEItemStack;
import moze_intel.projecte.api.ProjectEAPI;
import xyz.akirin.projectapplied.ProjectApplied;

/**
 * Turns inserted items (hopper, pipe, export bus or right-click) into EMC and pushes it into the ME network as EMC
 * crystals, which EMC cells store. Items stay in the slots while the network cannot take more EMC.
 */
public class TileEmcCondenser extends AENetworkTile implements ISidedInventory, IMachineTile {

    private static final int SLOTS = 9;
    private static final int[] ALL_SLOTS = { 0, 1, 2, 3, 4, 5, 6, 7, 8 };
    private static final int WORK_TICKS = 10;

    private final ItemStack[] inv = new ItemStack[SLOTS];
    /** EMC already taken from items but not yet accepted by the network. */
    private long pending;
    private int ticks;

    public TileEmcCondenser() {
        getProxy().setFlags(GridFlags.REQUIRE_CHANNEL);
        getProxy().setIdlePowerUsage(2.0);
    }

    @Override
    public void onReady() {
        getProxy().setVisualRepresentation(new ItemStack(getBlockType()));
        super.onReady();
    }

    static long emcOf(ItemStack s) {
        return s == null ? 0
            : ProjectEAPI.getEMCProxy()
                .getValue(s);
    }

    @TileEvent(TileEventType.TICK)
    public void tick() {
        if (worldObj.isRemote || ++ticks % WORK_TICKS != 0 || !getProxy().isActive()) return;
        if (pending == 0) {
            for (int i = 0; i < SLOTS; i++) {
                long each = emcOf(inv[i]);
                if (each <= 0 || each > (Long.MAX_VALUE - pending) / inv[i].stackSize) continue;
                pending += each * inv[i].stackSize;
                inv[i] = null;
            }
        }
        if (pending == 0) return;
        try {
            IAEItemStack left = getProxy().getStorage()
                .getItemInventory()
                .injectItems(
                    AEItemStack.create(new ItemStack(ProjectApplied.emcCrystal))
                        .setStackSize(pending),
                    Actionable.MODULATE,
                    new MachineSource(this));
            pending = left == null ? 0 : left.getStackSize();
        } catch (GridAccessException ignored) {
            // keep pending; retried next cycle
        }
        markDirty();
    }

    @Override
    public boolean onActivated(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (!isItemValidForSlot(0, held)) return false;
        for (int i = 0; i < SLOTS; i++) {
            if (inv[i] == null) {
                inv[i] = held;
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                markDirty();
                return true;
            }
        }
        return false;
    }

    @Override
    public void addDrops(List<ItemStack> drops) {
        // shortcut: EMC in `pending` (only non-zero while the network is full) is lost when the block is broken.
        for (ItemStack s : inv) if (s != null) drops.add(s);
    }

    @TileEvent(TileEventType.WORLD_NBT_WRITE)
    public void writeInv(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOTS; i++) {
            if (inv[i] == null) continue;
            NBTTagCompound t = inv[i].writeToNBT(new NBTTagCompound());
            t.setByte("slot", (byte) i);
            list.appendTag(t);
        }
        tag.setTag("inv", list);
        tag.setLong("pending", pending);
    }

    @TileEvent(TileEventType.WORLD_NBT_READ)
    public void readInv(NBTTagCompound tag) {
        NBTTagList list = tag.getTagList("inv", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            int slot = t.getByte("slot");
            if (slot >= 0 && slot < SLOTS) inv[slot] = ItemStack.loadItemStackFromNBT(t);
        }
        pending = tag.getLong("pending");
    }

    // --- ISidedInventory: insert-only, and only items that have EMC ---

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return emcOf(stack) > 0;
    }

    @Override
    public int getSizeInventory() {
        return SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inv[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        if (inv[slot] == null) return null;
        ItemStack out = inv[slot].splitStack(count);
        if (inv[slot].stackSize <= 0) inv[slot] = null;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        inv[slot] = stack;
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "tile.projectapplied.emc_condenser.name";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return false;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}
}

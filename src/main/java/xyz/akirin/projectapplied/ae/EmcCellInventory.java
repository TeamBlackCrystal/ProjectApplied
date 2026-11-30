package xyz.akirin.projectapplied.ae;

import net.minecraft.item.ItemStack;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.ISaveProvider;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;
import appeng.util.item.AEItemStack;
import xyz.akirin.projectapplied.ProjectApplied;
import xyz.akirin.projectapplied.item.ItemEmcCell;

/** Shows an EMC cell's stored EMC to the ME network as EMC crystals (1 crystal = 1 EMC). Accepts nothing else. */
public class EmcCellInventory implements IMEInventoryHandler<IAEItemStack> {

    private final ItemStack cell;
    private final ISaveProvider host;

    public EmcCellInventory(ItemStack cell, ISaveProvider host) {
        this.cell = cell;
        this.host = host;
    }

    public static boolean isCrystal(IAEItemStack s) {
        return s != null && s.getItem() == ProjectApplied.emcCrystal && s.getItemDamage() == 0 && !s.hasTagCompound();
    }

    public long getEmc() {
        return ItemEmcCell.getEmc(cell);
    }

    public long getCapacity() {
        return ItemEmcCell.capacity(cell);
    }

    private void setEmc(long emc) {
        ItemEmcCell.setEmc(cell, emc);
        if (host != null) host.saveChanges(this);
    }

    @Override
    public IAEItemStack injectItems(IAEItemStack input, Actionable type, BaseActionSource src) {
        if (!isCrystal(input)) return input;
        long accepted = Math.min(getCapacity() - getEmc(), input.getStackSize());
        if (accepted <= 0) return input;
        if (type == Actionable.MODULATE) setEmc(getEmc() + accepted);
        return accepted == input.getStackSize() ? null
            : input.copy()
                .setStackSize(input.getStackSize() - accepted);
    }

    @Override
    public IAEItemStack extractItems(IAEItemStack request, Actionable mode, BaseActionSource src) {
        if (!isCrystal(request)) return null;
        long taken = Math.min(getEmc(), request.getStackSize());
        if (taken <= 0) return null;
        if (mode == Actionable.MODULATE) setEmc(getEmc() - taken);
        return request.copy()
            .setStackSize(taken);
    }

    @Override
    public IItemList<IAEItemStack> getAvailableItems(IItemList<IAEItemStack> out, int iteration) {
        long emc = getEmc();
        if (emc > 0) out.add(
            AEItemStack.create(new ItemStack(ProjectApplied.emcCrystal))
                .setStackSize(emc));
        return out;
    }

    @Override
    public StorageChannel getChannel() {
        return StorageChannel.ITEMS;
    }

    @Override
    public AccessRestriction getAccess() {
        return AccessRestriction.READ_WRITE;
    }

    @Override
    public boolean isPrioritized(IAEItemStack input) {
        return isCrystal(input);
    }

    @Override
    public boolean canAccept(IAEItemStack input) {
        return isCrystal(input);
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public int getSlot() {
        return 0;
    }

    @Override
    public boolean validForPass(int pass) {
        return true;
    }
}

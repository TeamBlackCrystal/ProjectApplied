package xyz.akirin.projectapplied.ae;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.storage.data.IAEItemStack;
import appeng.util.item.AEItemStack;
import xyz.akirin.projectapplied.ProjectApplied;
import xyz.akirin.projectapplied.item.ItemKnowledgePaper;

/** Processing pattern: {@code emc} EMC crystals -> one {@code output}. */
public final class TransmutationPattern implements ICraftingPatternDetails {

    private final IAEItemStack output;
    private final long emc;
    private int priority;

    public TransmutationPattern(ItemStack output, long emc) {
        ItemStack one = output.copy();
        one.stackSize = 1;
        this.output = AEItemStack.create(one);
        this.emc = emc;
    }

    public ItemStack getOutputStack() {
        return output.getItemStack();
    }

    @Override
    public ItemStack getPattern() {
        // AE rebuilds patterns from this stack when a crafting CPU is saved or a plan is sent to clients.
        return ItemKnowledgePaper.encodePattern(output.getItemStack(), emc);
    }

    @Override
    public boolean isValidItemForSlot(int slotIndex, ItemStack itemStack, World world) {
        return false;
    }

    @Override
    public boolean isCraftable() {
        return false;
    }

    @Override
    public IAEItemStack[] getInputs() {
        return new IAEItemStack[] { AEItemStack.create(new ItemStack(ProjectApplied.emcCrystal))
            .setStackSize(emc) };
    }

    @Override
    public IAEItemStack[] getCondensedInputs() {
        return getInputs();
    }

    @Override
    public IAEItemStack[] getCondensedOutputs() {
        return getOutputs();
    }

    @Override
    public IAEItemStack[] getOutputs() {
        return new IAEItemStack[] { output.copy() };
    }

    @Override
    public boolean canSubstitute() {
        return false;
    }

    @Override
    public ItemStack getOutput(InventoryCrafting craftingInv, World world) {
        return null;
    }

    @Override
    public int getPriority() {
        return priority;
    }

    @Override
    public void setPriority(int priority) {
        this.priority = priority;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TransmutationPattern p && p.emc == emc && p.output.equals(output);
    }

    @Override
    public int hashCode() {
        return output.hashCode() * 31 + Long.hashCode(emc);
    }
}

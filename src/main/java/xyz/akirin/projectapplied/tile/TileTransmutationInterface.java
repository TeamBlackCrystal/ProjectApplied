package xyz.akirin.projectapplied.tile;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;

import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingProviderHelper;
import appeng.api.networking.events.MENetworkChannelsChanged;
import appeng.api.networking.events.MENetworkCraftingPatternChange;
import appeng.api.networking.events.MENetworkEventSubscribe;
import appeng.api.networking.events.MENetworkPowerStatusChange;
import appeng.api.networking.security.MachineSource;
import appeng.api.storage.data.IAEItemStack;
import appeng.me.GridAccessException;
import appeng.tile.TileEvent;
import appeng.tile.events.TileEventType;
import appeng.tile.grid.AENetworkTile;
import appeng.util.item.AEItemStack;
import moze_intel.projecte.api.ProjectEAPI;
import xyz.akirin.projectapplied.ae.TransmutationPattern;
import xyz.akirin.projectapplied.item.ItemKnowledgePaper;

/**
 * Holds a bound Knowledge Paper and offers every item its owner has learned as an EMC -> item crafting pattern. Jobs
 * are executed by adjacent Transmutation Assemblers.
 */
public class TileTransmutationInterface extends AENetworkTile implements ICraftingProvider, IMachineTile {

    private static final int KNOWLEDGE_POLL_TICKS = 100;

    private ItemStack paper;
    private int ticks;
    private int knownCount = -1;

    public TileTransmutationInterface() {
        getProxy().setFlags(GridFlags.REQUIRE_CHANNEL);
        getProxy().setIdlePowerUsage(1.0);
    }

    @Override
    public void onReady() {
        getProxy().setVisualRepresentation(new ItemStack(getBlockType()));
        super.onReady();
    }

    private List<ItemStack> knowledge() {
        UUID owner = ItemKnowledgePaper.getOwner(paper);
        if (owner == null) return Collections.emptyList();
        List<ItemStack> known = ProjectEAPI.getTransmutationProxy()
            .getKnowledge(owner);
        return known == null ? Collections.emptyList() : known;
    }

    @TileEvent(TileEventType.TICK)
    public void tick() {
        if (worldObj.isRemote || ++ticks % KNOWLEDGE_POLL_TICKS != 0) return;
        // shortcut: only notices learn/forget via the knowledge count; listen to PlayerKnowledgeChangeEvent if
        // same-size swaps ever matter.
        int count = knowledge().size();
        if (count != knownCount) {
            knownCount = count;
            postPatternChange();
        }
    }

    private void postPatternChange() {
        try {
            getProxy().getGrid()
                .postEvent(new MENetworkCraftingPatternChange(this, getProxy().getNode()));
        } catch (GridAccessException ignored) {
            // not connected yet; AE asks for patterns when the node joins a grid
        }
    }

    @MENetworkEventSubscribe
    public void onPowerChange(MENetworkPowerStatusChange e) {
        postPatternChange();
    }

    @MENetworkEventSubscribe
    public void onChannelsChange(MENetworkChannelsChanged e) {
        postPatternChange();
    }

    @Override
    public void provideCrafting(ICraftingProviderHelper helper) {
        if (!getProxy().isActive()) return;
        for (ItemStack known : knowledge()) {
            long emc = ProjectEAPI.getEMCProxy()
                .getValue(known);
            if (emc > 0) helper.addCraftingOption(this, new TransmutationPattern(known, emc));
        }
    }

    @Override
    public boolean pushPattern(ICraftingPatternDetails details, InventoryCrafting table) {
        if (!(details instanceof TransmutationPattern p)) return false;
        ItemStack output = p.getOutputStack();
        TileTransmutationAssembler assembler = findAssembler(output);
        if (assembler == null) return false;
        // The EMC crystals in the table were already pulled from the network; dropping them here is the payment.
        assembler.accept(output);
        return true;
    }

    @Override
    public boolean isBusy() {
        return findAssembler(null) == null;
    }

    private TileTransmutationAssembler findAssembler(ItemStack output) {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ);
            if (te instanceof TileTransmutationAssembler a && a.canAccept(output)) return a;
        }
        return null;
    }

    /** @return what the network could not take. */
    public ItemStack inject(ItemStack stack) {
        try {
            IAEItemStack left = getProxy().getStorage()
                .getItemInventory()
                .injectItems(AEItemStack.create(stack), Actionable.MODULATE, new MachineSource(this));
            return left == null ? null : left.getItemStack();
        } catch (GridAccessException e) {
            return stack;
        }
    }

    @Override
    public boolean onActivated(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (paper == null && held != null
            && held.getItem() instanceof ItemKnowledgePaper
            && ItemKnowledgePaper.getOwner(held) != null) {
            paper = held.splitStack(1);
            if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            player.addChatMessage(new ChatComponentTranslation("chat.projectapplied.paper_inserted"));
        } else if (paper != null && held == null) {
            if (!player.inventory.addItemStackToInventory(paper)) player.dropPlayerItemWithRandomChoice(paper, false);
            paper = null;
            player.addChatMessage(new ChatComponentTranslation("chat.projectapplied.paper_removed"));
        } else {
            return false;
        }
        knownCount = -1;
        markDirty();
        postPatternChange();
        return true;
    }

    @Override
    public void addDrops(List<ItemStack> drops) {
        if (paper != null) drops.add(paper);
    }

    @TileEvent(TileEventType.WORLD_NBT_WRITE)
    public void writePaper(NBTTagCompound tag) {
        if (paper != null) tag.setTag("paper", paper.writeToNBT(new NBTTagCompound()));
    }

    @TileEvent(TileEventType.WORLD_NBT_READ)
    public void readPaper(NBTTagCompound tag) {
        paper = tag.hasKey("paper") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("paper")) : null;
    }
}

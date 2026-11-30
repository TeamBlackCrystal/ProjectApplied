package xyz.akirin.projectapplied.item;

import java.util.List;
import java.util.UUID;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import appeng.api.implementations.ICraftingPatternItem;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import xyz.akirin.projectapplied.ProjectApplied;
import xyz.akirin.projectapplied.ae.TransmutationPattern;

/**
 * Right-click binds the paper to the player; a Transmutation Interface then crafts what that player has learned. A
 * paper carrying a "pattern" tag is also how AE stores a {@link TransmutationPattern} (see getPattern()).
 */
public class ItemKnowledgePaper extends Item implements ICraftingPatternItem {

    private static final String TAG_UUID = "owner";
    private static final String TAG_NAME = "ownerName";
    private static final String TAG_PATTERN = "pattern";
    private static final String TAG_EMC = "emc";

    public static ItemStack encodePattern(ItemStack output, long emc) {
        NBTTagCompound pattern = output.writeToNBT(new NBTTagCompound());
        pattern.setLong(TAG_EMC, emc);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(TAG_PATTERN, pattern);
        ItemStack stack = new ItemStack(ProjectApplied.knowledgePaper);
        stack.setTagCompound(tag);
        return stack;
    }

    @Override
    public ICraftingPatternDetails getPatternForItem(ItemStack is, World w) {
        if (is == null || !is.hasTagCompound()
            || !is.getTagCompound()
                .hasKey(TAG_PATTERN))
            return null;
        NBTTagCompound pattern = is.getTagCompound()
            .getCompoundTag(TAG_PATTERN);
        ItemStack output = ItemStack.loadItemStackFromNBT(pattern);
        long emc = pattern.getLong(TAG_EMC);
        return output == null || emc <= 0 ? null : new TransmutationPattern(output, emc);
    }

    private IIcon boundIcon;

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(
                TAG_UUID,
                player.getUniqueID()
                    .toString());
            tag.setString(TAG_NAME, player.getCommandSenderName());
            stack.setTagCompound(tag);
            player.addChatMessage(
                new ChatComponentTranslation("chat.projectapplied.paper_bound", player.getCommandSenderName()));
        }
        return stack;
    }

    /** @return the bound player's UUID, or null if unbound or corrupt. */
    public static UUID getOwner(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return null;
        try {
            return UUID.fromString(
                stack.getTagCompound()
                    .getString(TAG_UUID));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        if (getOwner(stack) == null) {
            tooltip.add(StatCollector.translateToLocal("tooltip.projectapplied.paper_unbound"));
        } else {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "tooltip.projectapplied.paper_bound",
                    stack.getTagCompound()
                        .getString(TAG_NAME)));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        super.registerIcons(reg);
        boundIcon = reg.registerIcon(getIconString() + "_bound");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return getOwner(stack) == null ? itemIcon : boundIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }
}

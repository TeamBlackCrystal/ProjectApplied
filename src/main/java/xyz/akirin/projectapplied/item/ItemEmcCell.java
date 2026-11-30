package xyz.akirin.projectapplied.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Storage cell that only holds EMC (as a long in NBT). Ten tiers from 100M EMC (above ProjectE's largest item store,
 * the
 * Klein Star Omega at 51.2M) up to 100P EMC, x10 per tier.
 */
public class ItemEmcCell extends Item {

    public static final int TIERS = 10;
    private static final String[] LABELS = { "100M", "1G", "10G", "100G", "1T", "10T", "100T", "1P", "10P", "100P" };
    private static final String TAG_EMC = "emc";

    private final IIcon[] icons = new IIcon[TIERS];

    public ItemEmcCell() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    public static int tier(ItemStack stack) {
        return Math.max(0, Math.min(TIERS - 1, stack.getItemDamage()));
    }

    public static long capacity(ItemStack stack) {
        // shortcut: AE sums stack sizes without overflow checks, so the network total must stay under Long.MAX_VALUE
        // (about 92 full top-tier cells); add a saturating guard if anyone gets there.
        long cap = 100_000_000L;
        for (int i = tier(stack); i > 0; i--) cap *= 10;
        return cap;
    }

    public static long getEmc(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound()
            .getLong(TAG_EMC) : 0;
    }

    public static void setEmc(ItemStack stack, long emc) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        stack.getTagCompound()
            .setLong(TAG_EMC, emc);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return StatCollector.translateToLocalFormatted(getUnlocalizedName() + ".name", LABELS[tier(stack)]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.projectapplied.emc_cell",
                String.format("%,d", getEmc(stack)),
                String.format("%,d", capacity(stack))));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < TIERS; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        for (int i = 0; i < TIERS; i++) icons[i] = reg.registerIcon(getIconString() + "_" + (i + 1));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[Math.max(0, Math.min(TIERS - 1, meta))];
    }
}

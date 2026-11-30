package xyz.akirin.projectapplied.ae;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import appeng.api.implementations.tiles.IChestOrDrive;
import appeng.api.storage.ICellHandler;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.ISaveProvider;
import appeng.api.storage.StorageChannel;
import appeng.client.texture.ExtraBlockTextures;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import xyz.akirin.projectapplied.item.ItemEmcCell;

public class EmcCellHandler implements ICellHandler {

    @Override
    public boolean isCell(ItemStack is) {
        return is != null && is.getItem() instanceof ItemEmcCell;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public IMEInventoryHandler getCellInventory(ItemStack is, ISaveProvider host, StorageChannel channel) {
        return channel == StorageChannel.ITEMS && isCell(is) ? new EmcCellInventory(is, host) : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getTopTexture_Light() {
        return ExtraBlockTextures.BlockMEChestItems_Light.getIcon();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getTopTexture_Medium() {
        return ExtraBlockTextures.BlockMEChestItems_Medium.getIcon();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getTopTexture_Dark() {
        return ExtraBlockTextures.BlockMEChestItems_Dark.getIcon();
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void openChestGui(EntityPlayer player, IChestOrDrive chest, ICellHandler cellHandler,
        IMEInventoryHandler inv, ItemStack is, StorageChannel chan) {}

    @Override
    @SuppressWarnings("rawtypes")
    public int getStatusForCell(ItemStack is, IMEInventory handler) {
        // 1 = green (has room), 3 = red (full)
        return ItemEmcCell.getEmc(is) >= ItemEmcCell.capacity(is) ? 3 : 1;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public double cellIdleDrain(ItemStack is, IMEInventory handler) {
        return 0.5;
    }
}

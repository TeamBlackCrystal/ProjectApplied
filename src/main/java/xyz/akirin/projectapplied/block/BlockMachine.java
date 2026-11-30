package xyz.akirin.projectapplied.block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import appeng.tile.grid.AENetworkTile;
import xyz.akirin.projectapplied.tile.IMachineTile;

/** One block class for every machine; behaviour lives in the tile entity. */
public class BlockMachine extends BlockContainer {

    private final Supplier<TileEntity> tile;
    private final boolean translucent;

    public BlockMachine(Supplier<TileEntity> tile) {
        this(tile, false);
    }

    /** @param translucent see-through glass like AE2's Molecular Assembler. */
    public BlockMachine(Supplier<TileEntity> tile, boolean translucent) {
        super(Material.iron);
        this.tile = tile;
        this.translucent = translucent;
        if (translucent) setLightOpacity(1);
        setHardness(2.2F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
    }

    @Override
    public boolean isOpaqueCube() {
        return !translucent;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return !translucent;
    }

    @Override
    public int getRenderBlockPass() {
        return translucent ? 1 : 0;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return tile.get();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!(world.getTileEntity(x, y, z) instanceof IMachineTile m)) return false;
        return world.isRemote || m.onActivated(player);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (placer instanceof EntityPlayer p && world.getTileEntity(x, y, z) instanceof AENetworkTile t) {
            t.getProxy()
                .setOwner(p);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (world.getTileEntity(x, y, z) instanceof IMachineTile m) {
            List<ItemStack> drops = new ArrayList<>();
            m.addDrops(drops);
            for (ItemStack s : drops) dropBlockAsItem(world, x, y, z, s);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}

package xyz.akirin.projectapplied;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import appeng.api.AEApi;
import appeng.api.definitions.IBlocks;
import appeng.api.definitions.IMaterials;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.gameObjs.ObjHandler;
import xyz.akirin.projectapplied.ae.EmcCellHandler;
import xyz.akirin.projectapplied.block.BlockMachine;
import xyz.akirin.projectapplied.item.EmptyCellRecipe;
import xyz.akirin.projectapplied.item.ItemEmcCell;
import xyz.akirin.projectapplied.item.ItemKnowledgePaper;
import xyz.akirin.projectapplied.tile.TileEmcCondenser;
import xyz.akirin.projectapplied.tile.TileTransmutationAssembler;
import xyz.akirin.projectapplied.tile.TileTransmutationInterface;

@Mod(
    modid = ProjectApplied.MODID,
    version = Tags.VERSION,
    name = "ProjectApplied",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:appliedenergistics2;required-after:ProjectE")
public class ProjectApplied {

    public static final String MODID = "projectapplied";

    public static final CreativeTabs TAB = new CreativeTabs(MODID) {

        @Override
        public Item getTabIconItem() {
            return emcCell;
        }
    };

    public static Item knowledgePaper;
    /** 1 crystal = 1 EMC. EMC cells expose their stored EMC to the ME network as these. */
    public static Item emcCrystal;
    public static Item emcCell;
    public static Block transmutationInterface;
    public static Block transmutationAssembler;
    public static Block emcCondenser;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        knowledgePaper = register(new ItemKnowledgePaper(), "knowledge_paper");
        emcCrystal = register(new Item(), "emc_crystal");
        emcCell = register(new ItemEmcCell(), "emc_cell");

        transmutationInterface = register(
            new BlockMachine(TileTransmutationInterface::new),
            "transmutation_interface",
            TileTransmutationInterface.class);
        transmutationAssembler = register(
            new BlockMachine(TileTransmutationAssembler::new, true),
            "transmutation_assembler",
            TileTransmutationAssembler.class);
        emcCondenser = register(new BlockMachine(TileEmcCondenser::new), "emc_condenser", TileEmcCondenser.class);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        AEApi.instance()
            .registries()
            .cell()
            .addCellHandler(new EmcCellHandler());
        // Keeps crystals pulled out of the ME network worth exactly what they cost.
        ProjectEAPI.getEMCProxy()
            .registerCustomEMC(new ItemStack(emcCrystal), 1);
        addRecipes();
    }

    private static void addRecipes() {
        IMaterials m = AEApi.instance()
            .definitions()
            .materials();
        IBlocks b = AEApi.instance()
            .definitions()
            .blocks();
        ItemStack darkMatter = new ItemStack(ObjHandler.matter, 1, 0);

        GameRegistry
            .addShapelessRecipe(new ItemStack(knowledgePaper), Items.paper, new ItemStack(ObjHandler.covalence, 1, 0));
        GameRegistry.addShapelessRecipe(
            new ItemStack(transmutationInterface),
            b.iface()
                .maybeStack(1)
                .get(),
            ObjHandler.transmuteStone,
            darkMatter);
        GameRegistry.addShapelessRecipe(
            new ItemStack(transmutationAssembler),
            b.molecularAssembler()
                .maybeStack(1)
                .get(),
            darkMatter);
        GameRegistry.addShapelessRecipe(
            new ItemStack(emcCondenser),
            ObjHandler.condenser,
            m.engProcessor()
                .maybeStack(1)
                .get());

        // Tier 1 from AE parts, each further tier from four of the previous one.
        GameRegistry.addShapelessRecipe(
            new ItemStack(emcCell, 1, 0),
            m.emptyStorageCell()
                .maybeStack(1)
                .get(),
            m.cell16kPart()
                .maybeStack(1)
                .get(),
            darkMatter);
        for (int tier = 1; tier < ItemEmcCell.TIERS; tier++) {
            ItemStack prev = new ItemStack(emcCell, 1, tier - 1);
            GameRegistry.addRecipe(new EmptyCellRecipe(new ItemStack(emcCell, 1, tier), prev, prev, prev, prev));
        }
    }

    private static Item register(Item item, String name) {
        item.setUnlocalizedName(MODID + "." + name)
            .setTextureName(MODID + ":" + name)
            .setCreativeTab(TAB);
        GameRegistry.registerItem(item, name);
        return item;
    }

    private static Block register(Block block, String name, Class<? extends net.minecraft.tileentity.TileEntity> tile) {
        block.setBlockName(MODID + "." + name)
            .setBlockTextureName(MODID + ":" + name)
            .setCreativeTab(TAB);
        GameRegistry.registerBlock(block, name);
        GameRegistry.registerTileEntity(tile, MODID + "." + name);
        return block;
    }
}

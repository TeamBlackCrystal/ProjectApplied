package xyz.akirin.projectapplied.item;

import java.util.Arrays;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.world.World;

/** Tier-up recipe that refuses cells still holding EMC, so crafting never destroys stored EMC. */
public class EmptyCellRecipe extends ShapelessRecipes {

    public EmptyCellRecipe(ItemStack output, ItemStack... inputs) {
        super(output, Arrays.asList(inputs));
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        if (!super.matches(inv, world)) return false;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() instanceof ItemEmcCell && ItemEmcCell.getEmc(s) > 0) return false;
        }
        return true;
    }
}

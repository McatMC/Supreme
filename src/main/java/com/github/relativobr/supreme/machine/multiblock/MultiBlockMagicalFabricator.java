package com.github.relativobr.supreme.machine.multiblock;

import com.github.relativobr.supreme.Supreme;
import com.github.relativobr.supreme.util.ItemGroups;
import com.github.relativobr.supreme.util.MachineInventory;
import io.github.thebusybiscuit.slimefun4.api.events.MultiBlockCraftEvent;
import com.github.relativobr.supreme.util.SupremeItemStack;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.NotPlaceable;
import io.github.thebusybiscuit.slimefun4.core.multiblocks.MultiBlockMachine;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.utils.SlimefunUtils;
import java.util.List;
import javax.annotation.ParametersAreNonnullByDefault;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class MultiBlockMagicalFabricator extends MultiBlockMachine implements NotPlaceable {

  public static final SlimefunItemStack MAGICAL_FABRICATOR = new SupremeItemStack("SUPREME_MULTIBLOCK_MAGICAL",
      Material.CRYING_OBSIDIAN, "&e魔法工厂", "", "&7&o你可以在这里制造魔法物品!", "",
      "&a多方块机器");
  public static final RecipeType MACHINE_MAGICAL_FABRICATOR = new RecipeType(
      new NamespacedKey(Supreme.inst(), "SUPREME_MULTIBLOCK_MAGICAL_KEY"), MAGICAL_FABRICATOR);

  @ParametersAreNonnullByDefault
  public MultiBlockMagicalFabricator() {
    super(ItemGroups.MACHINES_CATEGORY, MAGICAL_FABRICATOR,
        new ItemStack[]{new ItemStack(Material.CRYING_OBSIDIAN), new ItemStack(Material.PURPLE_STAINED_GLASS),
            new ItemStack(Material.CRYING_OBSIDIAN), new ItemStack(Material.IRON_BARS),
            new ItemStack(Material.IRON_TRAPDOOR), new ItemStack(Material.IRON_BARS),
            new ItemStack(Material.NETHERITE_BLOCK), new ItemStack(Material.DISPENSER),
            new ItemStack(Material.NETHERITE_BLOCK)}, new ItemStack[0], BlockFace.SELF);
  }

  public static RecipeType getMachine() {
    return MACHINE_MAGICAL_FABRICATOR;
  }

  @Override
  public void onInteract(Player p, Block b) {

    Block dispenser = b.getRelative(BlockFace.DOWN);
    if (!dispenser.isEmpty()) {

      Inventory inv = ((Dispenser) dispenser.getState()).getInventory();
      List<ItemStack[]> inputs = RecipeType.getRecipeInputList(this);

      recipe:
      for (ItemStack[] input : inputs) {
        for (int i = 0; i < inv.getContents().length; i++) {
          if (!SlimefunUtils.isItemSimilar(inv.getContents()[i], input[i], false, true)) {
            continue recipe;
          }
        }

        ItemStack output = RecipeType.getRecipeOutputList(this, input);
        SlimefunItem outputItem = SlimefunItem.getByItem(output);

        if (outputItem == null || outputItem.canUse(p, true)) {

          MultiBlockCraftEvent event = new MultiBlockCraftEvent(p, this,
              MachineInventory.copy(input), output.clone());
          Bukkit.getPluginManager().callEvent(event);
          if (event.isCancelled() || event.getOutput() == null || event.getOutput().getType().isAir()
              || event.getOutput().getAmount() <= 0) {
            return;
          }
          output = event.getOutput().clone();

          // Calculate the dispenser after consuming the recipe, without touching its real stacks.
          ItemStack[] remaining = MachineInventory.copy(inv.getContents());
          for (int i = 0; i < remaining.length; i++) {
            if (!SlimefunUtils.isItemSimilar(remaining[i], input[i], false, true)) {
              return;
            }
            if (input[i] != null) {
              int amount = remaining[i].getAmount() - input[i].getAmount();
              if (amount <= 0) {
                remaining[i] = null;
              } else {
                remaining[i].setAmount(amount);
              }
            }
          }
          Inventory outputInv = findOutputInventory(output, dispenser, inv);
          if (outputInv == null) {
            outputInv = inv;
          }
          ItemStack[] outputContents = outputInv == inv ? remaining : outputInv.getStorageContents();
          if (!MachineInventory.fits(outputContents, outputInv.getMaxStackSize(), output)) {
            Slimefun.getLocalization().sendMessage(p, "machines.full-inventory", true);
            return;
          }
          inv.setContents(remaining);
          outputInv.addItem(output);

          Bukkit.getScheduler().runTaskLater(Supreme.inst(),
              () -> p.getWorld().playSound(dispenser.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1F, 1F), 55L);
          for (int i = 1; i < 7; i++) {
            Bukkit.getScheduler().runTaskLater(Supreme.inst(),
                () -> p.getWorld().playSound(dispenser.getLocation(), Sound.BLOCK_METAL_PLACE, 7F, 1F), i * 5L);
          }
        }

        return;
      }
    }

    Slimefun.getLocalization().sendMessage(p, "machines.pattern-not-found", true);
  }
}

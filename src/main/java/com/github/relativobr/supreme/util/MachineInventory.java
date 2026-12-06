package com.github.relativobr.supreme.util;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.utils.SlimefunUtils;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.inventory.ItemStack;

/** Capacity checks for a complete machine result, without changing the real inventory. */
public final class MachineInventory {

  private MachineInventory() {
  }

  public static boolean fits(BlockMenu menu, int[] slots, ItemStack... result) {
    ItemStack[] contents = new ItemStack[slots.length];
    for (int i = 0; i < slots.length; i++) {
      contents[i] = menu.getItemInSlot(slots[i]);
    }
    return fits(contents, menu.toInventory().getMaxStackSize(), true, result);
  }

  public static boolean fits(ItemStack[] contents, int maxStackSize, ItemStack... result) {
    return fits(contents, maxStackSize, false, result);
  }

  private static boolean fits(ItemStack[] contents, int maxStackSize, boolean slimefunMenu, ItemStack... result) {
    ItemStack[] remaining = copy(contents);
    for (ItemStack item : result) {
      if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
        continue;
      }
      int amount = item.getAmount();
      int limit = Math.min(maxStackSize, item.getMaxStackSize());
      for (ItemStack stack : remaining) {
        boolean similar = stack != null && (slimefunMenu && SlimefunItem.getByItem(item) != null
            ? SlimefunUtils.isItemSimilar(stack, item, true, false) : stack.isSimilar(item));
        if (similar) {
          int added = Math.min(amount, Math.max(0, limit - stack.getAmount()));
          stack.setAmount(stack.getAmount() + added);
          amount -= added;
        }
      }
      for (int i = 0; i < remaining.length && amount > 0; i++) {
        if (remaining[i] == null || remaining[i].getType().isAir() || remaining[i].getAmount() <= 0) {
          int added = Math.min(amount, limit);
          remaining[i] = item.clone();
          remaining[i].setAmount(added);
          amount -= added;
        }
      }
      if (amount > 0) {
        return false;
      }
    }
    return true;
  }

  public static ItemStack[] copy(ItemStack[] contents) {
    ItemStack[] result = new ItemStack[contents.length];
    for (int i = 0; i < contents.length; i++) {
      result[i] = contents[i] == null ? null : contents[i].clone();
    }
    return result;
  }
}

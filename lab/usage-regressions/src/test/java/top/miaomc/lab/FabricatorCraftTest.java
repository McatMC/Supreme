package top.miaomc.lab;

import static org.junit.jupiter.api.Assertions.*;

import com.github.relativobr.supreme.machine.multiblock.MultiBlockCoreFabricator;
import com.github.relativobr.supreme.machine.multiblock.MultiBlockMagicalFabricator;
import com.github.relativobr.supreme.util.MachineInventory;
import io.github.thebusybiscuit.slimefun4.api.events.MultiBlockCraftEvent;
import io.github.thebusybiscuit.slimefun4.core.multiblocks.MultiBlockMachine;
import java.util.Arrays;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Dispenser;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FabricatorCraftTest extends SupremeTestEnvironment {
    Block trigger;
    Inventory input;
    MultiBlockMachine machine(boolean magical,ItemStack[] recipe,ItemStack output) {
        var m=magical?new MultiBlockMagicalFabricator():new MultiBlockCoreFabricator();
        m.addRecipe(recipe,output);
        trigger=world.getBlockAt(0,65,0);trigger.setType(Material.IRON_TRAPDOOR);
        var dispenser=world.getBlockAt(0,64,0);dispenser.setType(Material.DISPENSER);
        input=((Dispenser)dispenser.getState()).getInventory();return m;
    }
    ItemStack[] recipe() {
        ItemStack[] recipe=new ItemStack[9];Arrays.setAll(recipe,i->new ItemStack(Material.IRON_INGOT));return recipe;
    }
    void fillInputs() {for(int i=0;i<9;i++)input.setItem(i,new ItemStack(Material.IRON_INGOT,64));}

    @ParameterizedTest @ValueSource(booleans={false,true}) void noSpaceAfterConsumptionKeepsAllIngredients(boolean magical) {
        var m=machine(magical,recipe(),new ItemStack(Material.DIAMOND));fillInputs();
        ItemStack[] before=MachineInventory.copy(input.getContents());m.onInteract(server.addPlayer(),trigger);
        assertArrayEquals(before,input.getContents());
    }
    @ParameterizedTest @ValueSource(booleans={false,true}) void consumedSlotBecomesAvailableForOutput(boolean magical) {
        var m=machine(magical,recipe(),new ItemStack(Material.DIAMOND));fillInputs();input.setItem(0,new ItemStack(Material.IRON_INGOT));
        m.onInteract(server.addPlayer(),trigger);
        assertEquals(Material.DIAMOND,input.getItem(0).getType());
        for(int i=1;i<9;i++)assertEquals(63,input.getItem(i).getAmount());
    }
    @ParameterizedTest @ValueSource(booleans={false,true}) void emptyRecipeSlotsAreSafeAndNotConsumed(boolean magical) {
        ItemStack[] recipe=new ItemStack[9];recipe[0]=new ItemStack(Material.IRON_INGOT);
        var m=machine(magical,recipe,new ItemStack(Material.DIAMOND));input.setItem(0,new ItemStack(Material.IRON_INGOT,2));
        m.onInteract(server.addPlayer(),trigger);
        assertEquals(1,input.getItem(0).getAmount());assertEquals(Material.DIAMOND,input.getItem(1).getType());
    }
    @ParameterizedTest @ValueSource(booleans={false,true}) void cancelledCraftKeepsInputAndProducesNothing(boolean magical) {
        var m=machine(magical,recipe(),new ItemStack(Material.DIAMOND));fillInputs();input.setItem(0,new ItemStack(Material.IRON_INGOT));
        var before=MachineInventory.copy(input.getContents());
        server.getPluginManager().registerEvents(new Listener(){
            @EventHandler public void cancel(MultiBlockCraftEvent e){e.setCancelled(true);}
        },plugin);
        m.onInteract(server.addPlayer(),trigger);assertArrayEquals(before,input.getContents());
    }
    @ParameterizedTest @ValueSource(booleans={false,true}) void eventChangedOutputIsRecheckedBeforeCommit(boolean magical) {
        var m=machine(magical,recipe(),new ItemStack(Material.DIAMOND));fillInputs();input.setItem(0,new ItemStack(Material.IRON_INGOT));
        var before=MachineInventory.copy(input.getContents());
        server.getPluginManager().registerEvents(new Listener(){
            @EventHandler public void change(MultiBlockCraftEvent e){e.setOutput(new ItemStack(Material.WATER_BUCKET,2));}
        },plugin);
        m.onInteract(server.addPlayer(),trigger);assertArrayEquals(before,input.getContents());
    }
    @ParameterizedTest @ValueSource(booleans={false,true}) void listenerRemovedIngredientPreventsCommit(boolean magical) {
        var m=machine(magical,recipe(),new ItemStack(Material.DIAMOND));fillInputs();input.setItem(0,new ItemStack(Material.IRON_INGOT));
        server.getPluginManager().registerEvents(new Listener(){
            @EventHandler public void change(MultiBlockCraftEvent e){input.setItem(0,null);}
        },plugin);
        m.onInteract(server.addPlayer(),trigger);assertNull(input.getItem(0));
        for(int i=1;i<9;i++)assertEquals(64,input.getItem(i).getAmount());
    }
}

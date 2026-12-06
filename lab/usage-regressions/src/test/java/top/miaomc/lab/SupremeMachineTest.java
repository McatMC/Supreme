package top.miaomc.lab;

import static org.junit.jupiter.api.Assertions.*;

import com.github.relativobr.supreme.generic.machine.MediumContainerMachine;
import com.github.relativobr.supreme.generic.recipe.AbstractItemRecipe;
import com.github.relativobr.supreme.machine.MobCollector;
import com.github.relativobr.supreme.machine.VirtualAquarium;
import com.github.relativobr.supreme.machine.VirtualGarden;
import com.github.relativobr.supreme.machine.recipe.MobCollectorMachineRecipe;
import com.github.relativobr.supreme.machine.recipe.VirtualAquariumMachineRecipe;
import com.github.relativobr.supreme.machine.recipe.VirtualGardenMachineRecipe;
import com.github.relativobr.supreme.machine.tech.MobTechMutationGeneric;
import com.github.relativobr.supreme.machine.tech.TechMutation;
import com.github.relativobr.supreme.machine.tech.TechRobotic;
import com.github.relativobr.supreme.util.MachineInventory;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.ItemHandler;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.EnergyNetComponent;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import org.bukkit.Material;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SupremeMachineTest extends SupremeTestEnvironment {
    int sequence;
    ItemGroup group() { return new ItemGroup(new NamespacedKey(plugin,"machines"),new ItemStack(Material.PAPER)); }
    SlimefunItemStack stack(String kind) { return new SlimefunItemStack("SUP_TEST_"+kind+"_"+(sequence++),Material.IRON_BLOCK,kind); }
    <T extends ItemHandler> T handler(SlimefunItem item,Class<T> type) {
        return item.getHandlers().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }
    Block place(MediumContainerMachine item) {
        item.setCapacity(2000).setEnergyConsumption(20).setProcessingSpeed(1);
        item.register(plugin);item.postRegister();
        Block b=world.getBlockAt(sequence++,64,0);b.setType(Material.IRON_BLOCK);
        storage.record(b.getLocation(),item.getId(),1);
        storage.menu(b.getLocation(),new BlockMenu(BlockMenuPreset.getPreset(item.getId()),b.getLocation()));
        charge(item,b,2000);return b;
    }
    BlockMenu menu(Block b) { return BlockStorage.getInventory(b); }
    void charge(MediumContainerMachine item,Block b,int n) { item.setCharge(b.getLocation(),n); }
    void tick(MediumContainerMachine item,Block b) {
        handler(item,BlockTicker.class).tick(b,item,storage.getBlockDataController().getBlockData(b.getLocation()));
    }
    void fillOutputs(MediumContainerMachine item,Block b) {
        for(int slot:item.getOutputSlots()) menu(b).replaceExistingItem(slot,new ItemStack(Material.COBBLESTONE,64));
    }
    void clearOutputs(MediumContainerMachine item,Block b) {
        for(int slot:item.getOutputSlots()) menu(b).replaceExistingItem(slot,null);
    }
    int amount(BlockMenu menu,int[] slots,Material type) {
        int n=0;for(int slot:slots) {var item=menu.getItemInSlot(slot);if(item!=null&&item.getType()==type)n+=item.getAmount();}return n;
    }
    void assertEmpty(ItemStack item) { assertTrue(item==null||item.getType().isAir()||item.getAmount()<=0); }
    @SuppressWarnings("unchecked") <V> Map<Block,V> state(Object target,Class<?> owner,String name) {
        try {Field f=owner.getDeclaredField(name);f.setAccessible(true);return (Map<Block,V>)f.get(target);}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    void breakMachine(MediumContainerMachine item,Block b) {
        // Native inventories expose consumed zero-sized stacks as empty; MockBukkit keeps mirrors.
        for(int slot:item.getInputSlots()) {var i=menu(b).getItemInSlot(slot);if(i!=null&&i.getAmount()<=0)menu(b).replaceExistingItem(slot,null);}
        handler(item,BlockBreakHandler.class).onPlayerBreak(new BlockBreakEvent(b,server.addPlayer()),null,new ArrayList<>());
    }
    int dropped(Material type) {
        return world.getEntitiesByClass(Item.class).stream().map(Item::getItemStack)
            .filter(i->i.getType()==type).mapToInt(ItemStack::getAmount).sum();
    }

    @Test void aggregateCapacityDoesNotReserveSameSlotTwice() {
        ItemStack[] contents={new ItemStack(Material.IRON_INGOT,63)};
        assertFalse(MachineInventory.fits(contents,64,new ItemStack(Material.IRON_INGOT),new ItemStack(Material.IRON_INGOT)));
        assertEquals(63,contents[0].getAmount());
        assertTrue(MachineInventory.fits(contents,64,new ItemStack(Material.IRON_INGOT)));
    }
    @Test void capacityUsesMaximumStackSizeAndMetadata() {
        var named=new ItemStack(Material.IRON_INGOT);var meta=named.getItemMeta();meta.setDisplayName("named");named.setItemMeta(meta);
        assertFalse(MachineInventory.fits(new ItemStack[]{new ItemStack(Material.IRON_INGOT,1)},64,named));
        assertFalse(MachineInventory.fits(new ItemStack[1],64,new ItemStack(Material.WATER_BUCKET,2)));
        assertTrue(MachineInventory.fits(new ItemStack[2],64,new ItemStack(Material.WATER_BUCKET,2)));
    }
    @Test void menuCapacityPreservesSlimefunIdStackingButVanillaInventoryUsesMetadata() {
        var result=stack("STACK_RESULT");new SlimefunItem(group(),result,RecipeType.NULL,new ItemStack[9]).register(plugin);
        var machine=medium(new ItemStack[]{new ItemStack(Material.GLASS)},result);var b=place(machine);var m=menu(b);
        var renamed=result.clone();renamed.setAmount(63);var meta=renamed.getItemMeta();meta.setDisplayName("renamed");renamed.setItemMeta(meta);
        m.replaceExistingItem(machine.getOutputSlots()[0],renamed);
        assertTrue(MachineInventory.fits(m,machine.getOutputSlots(),result));
        assertFalse(MachineInventory.fits(new ItemStack[]{renamed},64,result));
    }
    TestMedium medium(ItemStack[] input,ItemStack... output) {
        var m=new TestMedium(group(),stack("MEDIUM"));
        m.setMachineRecipes(List.of(new AbstractItemRecipe(input,output))).setTimeProcess(1);return m;
    }
    @Test void repeatedIngredientNeedsTotalQuantityBeforeStarting() {
        var machine=medium(new ItemStack[]{new ItemStack(Material.GLASS),new ItemStack(Material.GLASS),new ItemStack(Material.GLASS)},new ItemStack(Material.GLASS_BOTTLE,3));
        var b=place(machine);var m=menu(b);m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.GLASS,2));
        tick(machine,b);assertFalse(machine.isProcessing(b));assertEquals(2,m.getItemInSlot(machine.getInputSlots()[0]).getAmount());
        m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.GLASS,3));tick(machine,b);assertTrue(machine.isProcessing(b));
        for(int i=0;i<8;i++)tick(machine,b);
        assertEquals(3,amount(m,machine.getOutputSlots(),Material.GLASS_BOTTLE));assertEmpty(m.getItemInSlot(machine.getInputSlots()[0]));
    }
    @Test void missingEarlierIngredientCannotBeSkippedByLaterIngredient() {
        var machine=medium(new ItemStack[]{new ItemStack(Material.IRON_INGOT),new ItemStack(Material.GOLD_INGOT)},new ItemStack(Material.DIAMOND));
        var b=place(machine);var m=menu(b);int[] in=machine.getInputSlots();
        m.replaceExistingItem(in[0],new ItemStack(Material.IRON_INGOT));m.replaceExistingItem(in[1],new ItemStack(Material.GOLD_INGOT));
        tick(machine,b);m.replaceExistingItem(in[0],null);
        for(int i=0;i<6;i++)tick(machine,b);
        assertEquals(0,machine.getProgressItem(b));assertEquals(1,m.getItemInSlot(in[1]).getAmount());assertEmpty(m.getItemInSlot(machine.getOutputSlots()[0]));
        m.replaceExistingItem(in[0],new ItemStack(Material.IRON_INGOT));for(int i=0;i<3;i++)tick(machine,b);
        assertEquals(1,amount(m,machine.getOutputSlots(),Material.DIAMOND));
    }
    @Test void nullRecipeSlotsAdvanceWithoutNeedingExtraIngredients() {
        var machine=medium(new ItemStack[]{new ItemStack(Material.BLAZE_ROD),null,null},new ItemStack(Material.BLAZE_POWDER,2));
        var b=place(machine);menu(b).replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.BLAZE_ROD));
        for(int i=0;i<8;i++)tick(machine,b);
        assertEquals(2,amount(menu(b),machine.getOutputSlots(),Material.BLAZE_POWDER));
    }
    @Test void mediumOutputSpaceMustFitWholeResult() {
        var machine=medium(new ItemStack[]{new ItemStack(Material.GLASS)},new ItemStack(Material.IRON_INGOT),new ItemStack(Material.IRON_INGOT));
        var b=place(machine);var m=menu(b);m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.GLASS));
        m.replaceExistingItem(machine.getOutputSlots()[0],new ItemStack(Material.IRON_INGOT,63));
        for(int i=0;i<6;i++)tick(machine,b);
        assertEquals(1,m.getItemInSlot(machine.getInputSlots()[0]).getAmount());assertEquals(63,m.getItemInSlot(machine.getOutputSlots()[0]).getAmount());
        m.replaceExistingItem(machine.getOutputSlots()[0],new ItemStack(Material.IRON_INGOT,62));
        for(int i=0;i<6;i++)tick(machine,b);assertEquals(64,m.getItemInSlot(machine.getOutputSlots()[0]).getAmount());
    }
    @Test void mediumInventoryTransactionRunsOnServerThread() {
        var machine=medium(new ItemStack[]{new ItemStack(Material.GLASS)},new ItemStack(Material.GLASS_BOTTLE));
        place(machine);assertTrue(handler(machine,BlockTicker.class).isSynchronized());
    }
    TechRobotic robotic(int amount) {
        TechRobotic.recipes.clear();TechRobotic.addRecipe(new ItemStack(Material.IRON_INGOT),new ItemStack(Material.GOLD_INGOT));
        var machine=new TechRobotic(stack("ROBOT"),new ItemStack[9]);machine.setAmountUpgrade(amount).setTimeProcess(1);return machine;
    }
    @ParameterizedTest @ValueSource(ints={64,32,16}) void roboticFullOutputPreservesInputAndShowsCorrectRecipe(int required) {
        var machine=robotic(required);var b=place(machine);var m=menu(b);fillOutputs(machine,b);
        m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.IRON_INGOT,required));tick(machine,b);
        assertEquals(required,m.getItemInSlot(machine.getInputSlots()[0]).getAmount());
        var display=machine.getDisplayRecipes();assertEquals(Material.IRON_INGOT,display.getFirst().getType());assertEquals(required,display.getFirst().getAmount());
        assertEquals(1,TechRobotic.recipes.getFirst().getFirstItemInput().getAmount());
    }
    @ParameterizedTest @ValueSource(ints={64,32,16}) void roboticCompletionWaitsThenDeliversExactlyOnce(int required) {
        var machine=robotic(required);var b=place(machine);var m=menu(b);
        m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.IRON_INGOT,required));tick(machine,b);
        tick(machine,b);tick(machine,b);assertEquals(0,machine.getProgressTime(b));fillOutputs(machine,b);
        int charge=machine.getCharge(b.getLocation());tick(machine,b);tick(machine,b);assertEquals(charge,machine.getCharge(b.getLocation()));
        clearOutputs(machine,b);tick(machine,b);tick(machine,b);
        assertEquals(1,amount(m,machine.getOutputSlots(),Material.GOLD_INGOT));assertEmpty(m.getItemInSlot(machine.getInputSlots()[0]));
    }
    TechMutation mutation(int chance) {
        TechMutation.recipes.clear();
        var first=new SlimefunItemStack("TEST_MUTATION_INPUT_A",Material.IRON_INGOT,"A");
        var second=new SlimefunItemStack("TEST_MUTATION_INPUT_B",Material.GOLD_INGOT,"B");
        var result=new SlimefunItemStack("TEST_MUTATION_OUTPUT",Material.DIAMOND,"Result");
        TechMutation.addRecipeTechMutation(first,second,chance,result);
        var m=new TechMutation(stack("MUTATION"),new ItemStack[9]);m.setTimeProcess(1);return m;
    }
    void mutationInputs(TechMutation machine,Block b) {
        var recipe=TechMutation.recipes.getFirst();var m=menu(b);
        m.replaceExistingItem(machine.getInputSlots()[0],recipe.getInput1().clone());m.replaceExistingItem(machine.getInputSlots()[1],recipe.getInput2().clone());
    }
    @Test void mutationFullOutputDoesNotConsumeEitherInput() {
        var machine=mutation(100);var b=place(machine);mutationInputs(machine,b);fillOutputs(machine,b);tick(machine,b);
        for(int slot:machine.getInputSlots())assertEquals(1,menu(b).getItemInSlot(slot).getAmount());
        assertTrue(state(machine,TechMutation.class,"processing").isEmpty());
    }
    @ParameterizedTest @ValueSource(ints={0,100}) void mutationRetainsOriginalChanceAfterWaiting(int chance) {
        var machine=mutation(chance);var b=place(machine);mutationInputs(machine,b);tick(machine,b);tick(machine,b);tick(machine,b);
        fillOutputs(machine,b);tick(machine,b);assertNotNull(state(machine,TechMutation.class,"processing").get(b));
        clearOutputs(machine,b);tick(machine,b);
        assertEquals(chance==100?1:0,amount(menu(b),machine.getOutputSlots(),Material.DIAMOND));assertNull(state(machine,TechMutation.class,"processing").get(b));
    }
    @Test void breakingCompletedRoboticDropsPendingResultAndClearsJob() {
        var machine=robotic(16);var b=place(machine);menu(b).replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.IRON_INGOT,16));
        tick(machine,b);tick(machine,b);tick(machine,b);fillOutputs(machine,b);breakMachine(machine,b);
        assertEquals(1,dropped(Material.GOLD_INGOT));assertTrue(state(machine,TechRobotic.class,"processing").isEmpty());
    }
    @Test void breakingCompletedMutationDropsSuccessfulPendingResultOnce() {
        var machine=mutation(100);var b=place(machine);mutationInputs(machine,b);tick(machine,b);tick(machine,b);tick(machine,b);
        fillOutputs(machine,b);breakMachine(machine,b);
        assertEquals(1,dropped(Material.DIAMOND));assertTrue(state(machine,TechMutation.class,"processing").isEmpty());
    }
    TestGarden garden() {return new TestGarden(group(),stack("GARDEN"));}
    @Test void gardenRequiresRoomForBothLogAndLeaves() {
        var machine=garden();var b=place(machine);var m=menu(b);fillOutputs(machine,b);
        m.replaceExistingItem(machine.getOutputSlots()[0],null);m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.OAK_SAPLING));
        tick(machine,b);assertFalse(machine.isProcessing(b));
        m.replaceExistingItem(machine.getOutputSlots()[1],null);tick(machine,b);assertTrue(machine.isProcessing(b));
    }
    @Test void gardenFinishedBatchWaitsForBothOutputs() {
        var machine=garden();var b=place(machine);var m=menu(b);m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.OAK_SAPLING));
        tick(machine,b);VirtualGarden.progress.put(b,0);fillOutputs(machine,b);tick(machine,b);assertTrue(machine.isProcessing(b));
        clearOutputs(machine,b);tick(machine,b);
        assertEquals(1,amount(m,machine.getOutputSlots(),Material.OAK_LOG));assertEquals(1,amount(m,machine.getOutputSlots(),Material.OAK_LEAVES));
        assertEquals(1,m.getItemInSlot(machine.getInputSlots()[0]).getAmount());
    }
    @Test void aquariumKeepsChosenCatchWhileFullInsteadOfRerolling() {
        var machine=new TestAquarium(group(),stack("AQUARIUM"));var b=place(machine);var m=menu(b);
        m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.FISHING_ROD));tick(machine,b);
        assertEquals(2,((Damageable)m.getItemInSlot(machine.getInputSlots()[0]).getItemMeta()).getDamage());
        VirtualAquarium.progress.put(b,0);fillOutputs(machine,b);tick(machine,b);
        var pending=state(machine,VirtualAquarium.class,"pendingOutput");ItemStack selected=((ItemStack)pending.get(b)).clone();
        for(int i=0;i<5;i++)tick(machine,b);assertEquals(selected,pending.get(b));
        clearOutputs(machine,b);tick(machine,b);assertEquals(1,amount(m,machine.getOutputSlots(),selected.getType()));assertFalse(machine.isProcessing(b));
    }
    @ParameterizedTest @ValueSource(ints={1,5,15}) void mobBottleInputAndOutputKeepDeclaredBatchAmount(int batch) {
        var machine=new TestCollector(group(),stack("COLLECTOR"));var b=place(machine);var m=menu(b);
        machine.addProduce(new MobCollectorMachineRecipe(new ItemStack(Material.GLASS_BOTTLE,batch),new ItemStack(Material.HONEY_BOTTLE,batch),e->true));
        world.spawnEntity(b.getLocation().clone().add(1,0,0),EntityType.COW);
        if(batch>1) {m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.GLASS_BOTTLE,batch-1));tick(machine,b);assertFalse(machine.isProcessing(b));}
        m.replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.GLASS_BOTTLE,batch));tick(machine,b);assertTrue(machine.isProcessing(b));
        MobCollector.progress.put(b,0);fillOutputs(machine,b);tick(machine,b);assertTrue(machine.isProcessing(b));
        clearOutputs(machine,b);tick(machine,b);assertEquals(batch,amount(m,machine.getOutputSlots(),Material.HONEY_BOTTLE));
        assertEmpty(m.getItemInSlot(machine.getInputSlots()[0]));
    }
    @Test void goldIngotRecipeConsumesOneWithoutDamageableCast() {
        var machine=new TestCollector(group(),stack("GOLD_COLLECTOR"));var b=place(machine);
        var m=new GoldMenu(BlockMenuPreset.getPreset(machine.getId()),b.getLocation());storage.menu(b.getLocation(),m);
        machine.addProduce(new MobCollectorMachineRecipe(new ItemStack(Material.GOLD_INGOT),new ItemStack(Material.SLIME_BALL,5),e->true));
        world.spawnEntity(b.getLocation().clone().add(1,0,0),EntityType.COW);
        assertFalse(m.getItemInSlot(10).getItemMeta() instanceof Damageable);
        tick(machine,b);
        assertTrue(machine.isProcessing(b));assertEquals(1,m.getItemInSlot(machine.getInputSlots()[0]).getAmount());
    }
    @Test void gardenBreakDropsCompletedPairAndClearsBothMaps() {
        var machine=garden();var b=place(machine);menu(b).replaceExistingItem(machine.getInputSlots()[0],new ItemStack(Material.OAK_SAPLING));
        tick(machine,b);VirtualGarden.progress.put(b,0);fillOutputs(machine,b);breakMachine(machine,b);
        assertEquals(1,dropped(Material.OAK_LOG));assertEquals(1,dropped(Material.OAK_LEAVES));assertFalse(machine.isProcessing(b));assertFalse(VirtualGarden.progress.containsKey(b));
    }

    static class TestMedium extends MediumContainerMachine {
        TestMedium(ItemGroup group,SlimefunItemStack stack) {super(group,stack,RecipeType.NULL,new ItemStack[9]);}
        @Override public int getSizeProcessInput(){return machineRecipes.isEmpty()?9:machineRecipes.getFirst().getInput().length;}
    }
    static class TestGarden extends VirtualGarden {
        TestGarden(ItemGroup group,SlimefunItemStack stack) {super(group,stack,RecipeType.NULL,new ItemStack[9]);}
        @Override protected void registerDefaultRecipes() {addProduce(new VirtualGardenMachineRecipe(VirtualGardenMachineRecipe.RECIPE_GARDEN_OAK_SAPLING));}
    }
    static class TestAquarium extends VirtualAquarium {
        TestAquarium(ItemGroup group,SlimefunItemStack stack) {super(group,stack,RecipeType.NULL,new ItemStack[9]);}
        @Override protected void registerDefaultRecipes() {addProduce(new VirtualAquariumMachineRecipe(new ItemStack(Material.FISHING_ROD),new ItemStack[]{new ItemStack(Material.COD,50),new ItemStack(Material.SALMON,50)}));}
    }
    static class TestCollector extends MobCollector {
        TestCollector(ItemGroup group,SlimefunItemStack stack) {super(group,stack,RecipeType.NULL,new ItemStack[9]);setMobRange(4);}
        // Recipes are added explicitly to avoid unrelated legacy entity enum constants in MockBukkit 1.21.11.
        @Override protected void registerDefaultRecipes() {}
    }
    static class GoldMenu extends BlockMenu {
        // MockBukkit's generic ItemMetaMock implements Damageable even for gold ingots.
        // Keep the real ItemMeta-only API boundary for this input; the machine and other slots are unchanged.
        private ItemStack gold;
        GoldMenu(BlockMenuPreset preset,Location at) {
            super(preset,at);
            gold=new ItemStack(Material.GOLD_INGOT,2) {
                @Override public ItemMeta getItemMeta() {
                    ItemMeta delegate=super.getItemMeta();
                    return (ItemMeta)Proxy.newProxyInstance(ItemMeta.class.getClassLoader(),new Class<?>[]{ItemMeta.class},
                        (proxy,method,args)->method.invoke(delegate,args));
                }
            };
        }
        @Override public ItemStack getItemInSlot(int slot) {return slot==10&&gold!=null?gold:super.getItemInSlot(slot);}
    }
}

package top.miaomc.lab;

import static org.junit.jupiter.api.Assertions.*;

import com.github.relativobr.supreme.generators.GeneratorMob;
import com.github.relativobr.supreme.machine.CheckInventory;
import com.github.relativobr.supreme.tools.MobCollectorTools;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.blocks.BlockPosition;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.ProtectionModule;
import java.util.function.Consumer;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class SupremeStateSafetyTest extends SupremeTestEnvironment {
    int sequence;

    @BeforeEach void startProtection() throws Exception {
        var integrations=Slimefun.getIntegrations();
        var start=integrations.getClass().getDeclaredMethod("onServerStart");
        start.setAccessible(true);start.invoke(integrations);
    }

    ItemGroup group() {
        return new ItemGroup(new NamespacedKey(plugin,"state_safety"),new ItemStack(Material.PAPER));
    }
    SlimefunItemStack item(String kind,Material material) {
        return new SlimefunItemStack("SUP_STATE_"+kind+"_"+(sequence++),material,kind);
    }
    CheckInventory detector() {
        var detector=new CheckInventory(group(),item("DETECTOR",Material.REDSTONE_LAMP),
            RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9]);
        detector.register(plugin);detector.postRegister();return detector;
    }
    Block place(CheckInventory detector,int x) {
        var block=world.getBlockAt(x,64,0);block.setType(Material.REDSTONE_LAMP);
        storage.record(block.getLocation(),detector.getId(),1);
        storage.menu(block.getLocation(),new BlockMenu(BlockMenuPreset.getPreset(detector.getId()),block.getLocation()));
        sample(block,16);return block;
    }
    void sample(Block block,int count) {
        BlockStorage.getInventory(block).replaceExistingItem(13,count==0?null:new ItemStack(Material.IRON_INGOT,count));
    }
    Block container(Block detector,BlockFace face,int amount) {
        Block target=detector.getRelative(face);target.setType(Material.BARREL);
        var inventory=((InventoryHolder)target.getState()).getInventory();
        inventory.clear();if(amount>0)inventory.addItem(new ItemStack(Material.IRON_INGOT,amount));return target;
    }
    boolean lit(Block block) {return ((Lightable)block.getBlockData()).isLit();}
    void cycle(CheckInventory detector,Block... blocks) {
        BlockTicker ticker=detector.getBlockTicker();ticker.startNewTick();ticker.update();
        for(Block block:blocks) ticker.tick(block,detector,storage.getBlockDataController().getBlockData(block.getLocation()));
        server.getScheduler().performTicks(2);
    }
    void scan(CheckInventory detector,Block... blocks) {for(int i=0;i<9;i++)cycle(detector,blocks);}

    @Test void detectorReadsAndWritesWorldOnSynchronizedTicker() {assertTrue(detector().getBlockTicker().isSynchronized());}
    @Test void detectorCadenceDoesNotAccelerateOrSkipWithTwoBlocks() {
        var detector=detector();var a=place(detector,0);var b=place(detector,10);
        container(a,BlockFace.DOWN,16);container(b,BlockFace.DOWN,16);
        for(int i=0;i<8;i++){cycle(detector,a,b);assertFalse(lit(a));assertFalse(lit(b));}
        cycle(detector,a,b);assertTrue(lit(a));assertTrue(lit(b));
    }
    @Test void removingOneSampleClearsItsOwnLightRegardlessOfOtherDetector() {
        var detector=detector();var a=place(detector,0);var b=place(detector,10);
        var targetA=container(a,BlockFace.DOWN,16);var targetB=container(b,BlockFace.DOWN,0);
        CheckInventory.checkItemInInventory(new ItemStack(Material.IRON_INGOT,16),a,targetA);
        CheckInventory.checkItemInInventory(new ItemStack(Material.IRON_INGOT,16),b,targetB);
        server.getScheduler().performTicks(2);assertTrue(lit(a));assertFalse(lit(b));
        sample(a,0);scan(detector,a);assertFalse(lit(a));assertFalse(lit(b));
    }
    @Test void removingTargetContainerTurnsThePreviouslyLitDetectorOff() {
        var detector=detector();var block=place(detector,0);var target=container(block,BlockFace.DOWN,16);
        scan(detector,block);assertTrue(lit(block));target.setType(Material.AIR);
        scan(detector,block);assertFalse(lit(block));
    }
    @Test void thresholdRechecksCurrentContentsAndPreservesSample() {
        var detector=detector();var block=place(detector,0);container(block,BlockFace.DOWN,15);
        scan(detector,block);assertFalse(lit(block));container(block,BlockFace.DOWN,16);
        scan(detector,block);assertTrue(lit(block));container(block,BlockFace.DOWN,15);
        scan(detector,block);assertFalse(lit(block));assertEquals(16,BlockStorage.getInventory(block).getItemInSlot(13).getAmount());
    }
    @Test void firstSupportedContainerPriorityRemainsDownBeforeUp() {
        var detector=detector();var block=place(detector,0);var down=container(block,BlockFace.DOWN,0);
        container(block,BlockFace.UP,16);scan(detector,block);assertFalse(lit(block));
        down.setType(Material.AIR);scan(detector,block);assertTrue(lit(block));
    }

    TestGenerator generator(int range) {
        TestGenerator.clearCache();var generator=new TestGenerator(item("GENERATOR",Material.COMPOSTER));
        generator.setMobRange(range).setEnergy(range==3?50:range==6?200:800).setBuffer(range==3?1000:range==6?4000:16000);
        return generator;
    }
    int output(GeneratorMob generator,Location at) {
        return generator.getGeneratedOutput(at,new Config(directory.resolve("generator.yml").toFile(),new org.bukkit.configuration.file.YamlConfiguration()));
    }
    @ParameterizedTest @ValueSource(ints={3,6,9}) void generatorRequiresLivingAnimalInSameWorldAndRadius(int range) {
        var generator=generator(range);var at=new Location(world,0,64,0);
        // MockBukkit's nearby query treats the maximum box edge as exclusive.
        // Populate the cache inside the box, then test the exact spherical boundary.
        var cow=world.spawnEntity(at.clone().add(range-0.01,0,0),EntityType.COW);
        assertEquals(generator.getEnergyProduction(),output(generator,at));
        cow.teleport(at.clone().add(range,0,0));assertEquals(generator.getEnergyProduction(),output(generator,at));
        cow.teleport(at.clone().add(range+0.01,0,0));assertEquals(0,output(generator,at));
        cow.teleport(at.clone().add(1,0,0));assertEquals(generator.getEnergyProduction(),output(generator,at));
        cow.teleport(new Location(server.addSimpleWorld("elsewhere"),1,64,0));
        assertEquals(0,assertDoesNotThrow(()->output(generator,at)));assertFalse(TestGenerator.hasCache(at));
    }
    @Test void generatorReplacesCrossWorldCachedAnimalWithoutAnExtraFailureCycle() {
        var generator=generator(3);var at=new Location(world,0,64,0);
        var first=world.spawnEntity(at.clone().add(1,0,0),EntityType.COW);assertEquals(50,output(generator,at));
        first.teleport(new Location(server.addSimpleWorld("other"),1,64,0));
        var replacement=world.spawnEntity(at.clone().add(0,0,1),EntityType.SHEEP);
        assertEquals(50,assertDoesNotThrow(()->output(generator,at)));assertEquals(replacement.getUniqueId(),TestGenerator.cached(at));
    }
    @Test void generatorIgnoresRemovedAnimalsAndNonAnimalEntities() {
        var generator=generator(3);var at=new Location(world,0,64,0);
        var pig=world.spawnEntity(at.clone().add(1,0,0),EntityType.PIG);assertEquals(50,output(generator,at));pig.remove();
        world.spawnEntity(at.clone().add(1,0,0),EntityType.ZOMBIE);assertEquals(0,output(generator,at));assertFalse(TestGenerator.hasCache(at));
    }
    @Test void generatorSkipsCornerOutsideSphericalRangeAndFindsAnotherAnimal() {
        var generator=generator(3);var at=new Location(world,0,64,0);
        world.spawnEntity(at.clone().add(2.9,0,2.9),EntityType.COW);
        var pig=world.spawnEntity(at.clone().add(1,0,0),EntityType.PIG);
        assertEquals(50,output(generator,at));assertEquals(pig.getUniqueId(),TestGenerator.cached(at));
    }
    @Test void generatorCachesRemainSpecificToEachLocation() {
        var generator=generator(3);var a=new Location(world,0,64,0);var b=new Location(world,20,64,0);
        world.spawnEntity(a.clone().add(1,0,0),EntityType.COW);assertEquals(50,output(generator,a));assertEquals(0,output(generator,b));
        assertTrue(TestGenerator.hasCache(a));assertFalse(TestGenerator.hasCache(b));
    }

    MobCollectorTools tool() {
        var tool=new MobCollectorTools(group(),item("CAPTURE",Material.IRON_SHOVEL),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9]);
        tool.setCharge(50).setMaxCharge(500);tool.register(plugin);return tool;
    }
    ItemStack charged(MobCollectorTools tool,int charge) {var item=tool.getItem().clone();tool.setItemCharge(item,charge);return item;}
    PlayerInteractEntityEvent click(Entity entity) {var player=server.addPlayer();player.teleport(entity.getLocation());return new PlayerInteractEntityEvent(player,entity);}
    long drops() {return world.getEntities().stream().filter(Item.class::isInstance).filter(Entity::isValid).count();}
    void onDrop(Consumer<ItemSpawnEvent> handler) {
        server.getPluginManager().registerEvents(new Listener(){@EventHandler public void spawn(ItemSpawnEvent event){handler.accept(event);}},plugin);
    }
    void denyOutsideWorld() {
        Slimefun.getProtectionManager().registerModule(server.getPluginManager(),plugin.getName(),ignored->new ProtectionModule(){
            @Override public void load(){}
            @Override public String getName(){return "capture-test";}
            @Override public Plugin getPlugin(){return plugin;}
            @Override public boolean hasPermission(OfflinePlayer player,Location at,Interaction action){return world.equals(at.getWorld());}
        });
    }
    @ParameterizedTest @EnumSource(value=EntityType.class,names={"BEE","IRON_GOLEM","ZOMBIE"})
    void cancelledDropPreservesTheAnimalAndCharge(EntityType type) {
        var tool=tool();var item=charged(tool,50);var entity=world.spawnEntity(new Location(world,0,64,0),type);
        onDrop(event->event.setCancelled(true));tool.getItemHandler().onInteract(click(entity),item,false);
        assertTrue(entity.isValid());assertEquals(50,tool.getItemCharge(item));assertEquals(0,drops());
    }
    @ParameterizedTest @EnumSource(value=EntityType.class,names={"BEE","IRON_GOLEM","ZOMBIE"})
    void successfulCaptureConsumesExactlyOnceEvenIfSameEntityClickedAgain(EntityType type) {
        var tool=tool();var item=charged(tool,100);var entity=world.spawnEntity(new Location(world,0,64,0),type);var event=click(entity);
        tool.getItemHandler().onInteract(event,item,false);assertFalse(entity.isValid());assertEquals(50,tool.getItemCharge(item));assertEquals(1,drops());
        tool.getItemHandler().onInteract(event,item,false);assertEquals(50,tool.getItemCharge(item));assertEquals(1,drops());
        var drop=world.getEntities().stream().filter(Item.class::isInstance).map(Item.class::cast).findFirst().orElseThrow();
        assertEquals(1,drop.getItemStack().getAmount());
        String id=drop.getItemStack().getItemMeta().getPersistentDataContainer().get(new NamespacedKey("slimefun","slimefun_item"),org.bukkit.persistence.PersistentDataType.STRING);
        assertEquals(type==EntityType.BEE?"SUPREME_SIMPLE_BEE_0":type==EntityType.IRON_GOLEM?"SUPREME_SIMPLE_GOLEM_0":"SUPREME_SIMPLE_ZOMBIE_0",id);
    }
    @Test void dropRemovedBySpawnListenerDoesNotDeleteSourceOrCharge() {
        var tool=tool();var item=charged(tool,50);var entity=world.spawnEntity(new Location(world,0,64,0),EntityType.BEE);
        onDrop(event->event.getEntity().remove());tool.getItemHandler().onInteract(click(entity),item,false);
        assertTrue(entity.isValid());assertEquals(50,tool.getItemCharge(item));assertEquals(0,drops());
    }
    @Test void listenerDrainingChargeRollsBackUndeliveredCapture() {
        var tool=tool();var item=charged(tool,50);var entity=world.spawnEntity(new Location(world,0,64,0),EntityType.BEE);
        onDrop(event->tool.setItemCharge(item,49));tool.getItemHandler().onInteract(click(entity),item,false);
        assertTrue(entity.isValid());assertEquals(49,tool.getItemCharge(item));assertEquals(0,drops());
    }
    @Test void listenerMovingSourceIntoDeniedWorldRollsBackCapture() {
        var tool=tool();var item=charged(tool,50);var entity=world.spawnEntity(new Location(world,0,64,0),EntityType.BEE);var event=click(entity);
        var other=server.addSimpleWorld("protected_elsewhere");denyOutsideWorld();
        onDrop(spawn->entity.teleport(new Location(other,0,64,0)));tool.getItemHandler().onInteract(event,item,false);
        assertTrue(entity.isValid());assertEquals(other,entity.getWorld());assertEquals(50,tool.getItemCharge(item));assertEquals(0,drops());
    }
    @Test void cancelledInteractionIsUntouched() {
        var tool=tool();var item=charged(tool,50);var entity=world.spawnEntity(new Location(world,0,64,0),EntityType.BEE);var event=click(entity);event.setCancelled(true);
        tool.getItemHandler().onInteract(event,item,false);assertTrue(entity.isValid());assertEquals(50,tool.getItemCharge(item));assertEquals(0,drops());
    }
    @Test void insufficientChargeIsUntouched() {
        var tool=tool();var item=charged(tool,49);var entity=world.spawnEntity(new Location(world,0,64,0),EntityType.BEE);
        tool.getItemHandler().onInteract(click(entity),item,false);assertTrue(entity.isValid());assertEquals(49,tool.getItemCharge(item));assertEquals(0,drops());
    }
    @Test void exactChargeCanCapture() {
        var tool=tool();var item=charged(tool,50);var entity=world.spawnEntity(new Location(world,0,64,0),EntityType.BEE);
        tool.getItemHandler().onInteract(click(entity),item,false);assertFalse(entity.isValid());assertEquals(0,tool.getItemCharge(item));assertEquals(1,drops());
    }

    static class TestGenerator extends GeneratorMob {
        TestGenerator(SlimefunItemStack item){super(item,new ItemStack[9]);}
        static void clearCache(){cachedMob.clear();}
        static boolean hasCache(Location at){return cachedMob.containsKey(new BlockPosition(at));}
        static java.util.UUID cached(Location at){return cachedMob.get(new BlockPosition(at));}
    }
}

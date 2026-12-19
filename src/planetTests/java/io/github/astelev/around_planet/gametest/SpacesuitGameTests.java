package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.suit.*;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class SpacesuitGameTests {
    private static net.minecraft.server.level.ServerPlayer player(GameTestHelper h){var p=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"SuitTest"));p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getAbilities().invulnerable=false;p.getAbilities().instabuild=false;return p;}
    private static void equip(net.minecraft.world.entity.player.Player p){p.setItemSlot(EquipmentSlot.HEAD,SpacesuitRegistry.HELMET.toStack());p.setItemSlot(EquipmentSlot.CHEST,SpacesuitRegistry.CHEST.toStack());p.setItemSlot(EquipmentSlot.LEGS,SpacesuitRegistry.LEGS.toStack());p.setItemSlot(EquipmentSlot.FEET,SpacesuitRegistry.BOOTS.toStack());}
    @GameTest(template="empty",templateNamespace="around_planet",batch="suitLunarRoom",timeoutTicks=240)
    public static void oxygenatedLunarRoomDoesNotConsumeInventoryOxygen(GameTestHelper h){
        var f=StationaryAirGameTests.room(h,5120,true);
        var p=new net.neoforged.neoforge.common.util.FakePlayer(f.level(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"SuitRoom"));p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);equip(p);p.tickCount=20;p.setPos(f.inside().getX()+.5,f.inside().getY()+.5-p.getEyeHeight(),f.inside().getZ()+.5);
        var cylinder=SpacesuitRegistry.CYLINDER.toStack();OxygenCylinderItem.oxygen(cylinder,39);p.getInventory().setItem(12,cylinder);
        StationaryAirGameTests.readyAir(h,f,40,()->{try{
            h.assertTrue(io.github.astelev.around_planet.lifesupport.VacuumEnvironment.outside(p),"Lunar base incorrectly considered atmosphere");
            var event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(event.canBreathe()&&OxygenCylinderItem.oxygen(cylinder)==39&&io.github.astelev.around_planet.lifesupport.VacuumBreathing.status(p).room(),"Sealed oxygenated room consumed suit reserves");h.succeed();
        }finally{p.discard();f.clean();}});
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="spacesuit",timeoutTicks=80)
    public static void realSpoutApiRefillsPartlyUsedCylinderWithoutDuplication(GameTestHelper h){
        var fluid=BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));
        var item=SpacesuitRegistry.CYLINDER.toStack();var cap=item.getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(cap!=null,"Missing native item fluid capability");
        h.assertTrue(cap.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),FluidAction.EXECUTE)==0,"Water accepted as oxygen");
        h.assertTrue(cap.fill(new FluidStack(fluid,400),FluidAction.SIMULATE)==400&&OxygenCylinderItem.oxygen(item)==0,"Simulated fill mutated cylinder");
        h.assertTrue(cap.fill(new FluidStack(fluid,400),FluidAction.EXECUTE)==400,"Partial filling failed");
        var gas=new FluidStack(fluid,1000);
        h.assertTrue(com.simibubi.create.content.fluids.transfer.GenericItemFilling.canItemBeFilled(h.getLevel(),item),"Create spout rejects cylinder");
        int needed=com.simibubi.create.content.fluids.transfer.GenericItemFilling.getRequiredAmountForItem(h.getLevel(),item,gas);
        h.assertTrue(needed==600&&OxygenCylinderItem.oxygen(item)==400,"Spout did not preserve partial oxygen");
        var result=com.simibubi.create.content.fluids.transfer.GenericItemFilling.fillItem(h.getLevel(),needed,item,gas);
        h.assertTrue(OxygenCylinderItem.oxygen(result)==1000&&gas.getAmount()==400,"Spout consumed wrong oxygen amount");
        h.assertTrue(!com.simibubi.create.content.fluids.transfer.GenericItemFilling.canItemBeFilled(h.getLevel(),result),"Full cylinder refillable");
        var saved=result.save(h.getLevel().registryAccess());var loaded=ItemStack.parse(h.getLevel().registryAccess(),saved).orElseThrow();
        h.assertTrue(OxygenCylinderItem.oxygen(loaded)==1000,"Cylinder lost gas on persistence");
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="spacesuit",timeoutTicks=80)
    public static void vacuumBreathingUsesInventoryReservesAndRequiresWholeSuit(GameTestHelper h){
        var p=player(h);var pos=h.absolutePos(new BlockPos(2,3,2));p.setPos(pos.getX()+.5,PlanetConfig.SPACE_ENTRY.get()+100,pos.getZ()+.5);equip(p);
        var main=SpacesuitRegistry.CYLINDER.toStack();OxygenCylinderItem.oxygen(main,1);p.getInventory().setItem(14,main);
        var reserve=SpacesuitRegistry.CYLINDER.toStack();OxygenCylinderItem.oxygen(reserve,10);p.getInventory().offhand.set(0,reserve);
        int y=PlanetConfig.SPACE_ENTRY.get();try{p.tickCount=20;
            var event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(event.canBreathe()&&OxygenCylinderItem.oxygen(main)==0&&OxygenCylinderItem.oxygen(reserve)==10,"Suit did not consume inventory oxygen once");
            p.tickCount=40;event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(event.canBreathe()&&OxygenCylinderItem.oxygen(reserve)==9,"Reserve cylinder not selected");
            p.tickCount=41;
            for(var chest:java.util.List.of(ItemStack.EMPTY,new ItemStack(Items.IRON_CHESTPLATE))){
                p.setItemSlot(EquipmentSlot.CHEST,chest);event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
                h.assertTrue(!SpacesuitRegistry.sealed(p)&&!event.canBreathe()&&OxygenCylinderItem.oxygen(reserve)==9,"Empty or unapproved chest equipment sealed the suit");
            }
            p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:copper_backtank"))));
            event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(SpacesuitRegistry.sealed(p)&&event.canBreathe()&&OxygenCylinderItem.oxygen(reserve)==9,"Default Create backtank replacement failed");
            var replacements=PlanetConfig.SPACESUIT_CHEST_REPLACEMENTS.get();
            try{
                PlanetConfig.SPACESUIT_CHEST_REPLACEMENTS.set(java.util.List.of("minecraft:iron_chestplate","missing_mod:optional_equipment"));
                h.assertTrue(!SpacesuitRegistry.sealed(p),"Removed replacement remained allowed after config update");
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
                event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
                h.assertTrue(SpacesuitRegistry.sealed(p)&&event.canBreathe(),"Configured replacement did not supply a torso seal");
                PlanetConfig.SPACESUIT_CHEST_REPLACEMENTS.set(java.util.List.of());p.setItemSlot(EquipmentSlot.CHEST,SpacesuitRegistry.CHEST.toStack());
                h.assertTrue(SpacesuitRegistry.sealed(p),"Empty replacement list disabled the actual spacesuit chestplate");
            }finally{PlanetConfig.SPACESUIT_CHEST_REPLACEMENTS.set(replacements);}
            p.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);p.tickCount=60;event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(!event.canBreathe()&&OxygenCylinderItem.oxygen(reserve)==9,"Unsealed suit provided air or spent oxygen");
            equip(p);OxygenCylinderItem.oxygen(reserve,0);event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);h.assertTrue(!event.canBreathe(),"Empty cylinder provided infinite air");
            OxygenCylinderItem.oxygen(reserve,9);p.setPos(pos.getX()+.5,100,pos.getZ()+.5);event=new LivingBreatheEvent(p,true,1,4);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);h.assertTrue(event.canBreathe()&&OxygenCylinderItem.oxygen(reserve)==9,"Atmosphere consumed cylinder oxygen");h.succeed();
        }finally{PlanetConfig.SPACE_ENTRY.set(y);p.discard();}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="spacesuit",timeoutTicks=80)
    public static void sneakBindingPrecedesEquipAndSettingsOnlyUseHotkey(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(2,3,2));
        level.setBlockAndUpdate(pos,io.github.astelev.around_planet.sensor.OrbitalSensorRegistry.BLOCK.get().defaultBlockState());
        var p=player(h);var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        var item=SpacesuitRegistry.HELMET.toStack();p.setItemInHand(hand,item);p.setShiftKeyDown(true);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false);
        try{
            var result=p.gameMode.useItemOn(p,level,item,hand,hit);
            h.assertTrue(result.consumesAction()&&HelmetData.targets(item).equals(java.util.List.of(pos))&&p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()&&p.getMainHandItem()==item,"Sneak-click equipped helmet instead of binding sensor");
            result=p.gameMode.useItemOn(p,level,item,hand,hit);
            h.assertTrue(result.consumesAction()&&HelmetData.targets(item).isEmpty()&&p.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),"Repeated sneak-click did not unlink");
            var use=item.getItem().use(level,p,hand);
            h.assertTrue(use.getResult()==net.minecraft.world.InteractionResult.PASS&&p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()&&p.containerMenu==p.inventoryMenu,"Sneak-click air equipped helmet or opened menu");
            p.setShiftKeyDown(false);p.gameMode.useItemOn(p,level,item,hand,hit);
            h.assertTrue(HelmetData.targets(item).isEmpty(),"Plain block click still binds instruments");
            use=item.getItem().use(level,p,hand);
            h.assertTrue(use.getResult().consumesAction()&&p.getItemBySlot(EquipmentSlot.HEAD).is(SpacesuitRegistry.HELMET.get()),"Plain right-click no longer equips helmet");h.succeed();
        }finally{p.discard();level.removeBlock(pos,false);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="spacesuit",timeoutTicks=80)
    public static void helmetLinksPersistAndSettingsRejectForgedInputs(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlockAndUpdate(pos,io.github.astelev.around_planet.sensor.OrbitalSensorRegistry.BLOCK.get().defaultBlockState());
        var item=SpacesuitRegistry.HELMET.toStack();var be=h.getLevel().getBlockEntity(pos);h.assertTrue(HelmetData.bind(item,be),"Binding failed");
        h.assertTrue(io.github.astelev.around_planet.compat.AeroHelmetBridge.targets(item).equals(java.util.List.of(pos)),"Native helmet bridge needs Aero Engines");
        var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,item);
        h.assertTrue(!new io.github.astelev.around_planet.network.HelmetSettingsPayload(0,true,Float.NaN,0,0,false).apply(p),"NaN accepted");
        h.assertTrue(!new io.github.astelev.around_planet.network.HelmetSettingsPayload(3,true,1,0,0,false).apply(p),"Arbitrary slot accepted");
        h.assertTrue(new io.github.astelev.around_planet.network.HelmetSettingsPayload(0,false,1.5f,-20,30,false).apply(p),"Valid settings rejected");
        var loaded=ItemStack.parse(h.getLevel().registryAccess(),item.save(h.getLevel().registryAccess())).orElseThrow();
        h.assertTrue(!HelmetData.enabled(loaded)&&HelmetData.scale(loaded)==1.5&&HelmetData.offset(loaded,true)==-20&&HelmetData.targets(loaded).equals(java.util.List.of(pos)),"Helmet data not persistent original="+HelmetData.data(item)+" loaded="+HelmetData.data(loaded)+" player="+HelmetData.data(p.getMainHandItem()));
        h.assertTrue(HelmetData.bind(item,be)&&HelmetData.targets(item).isEmpty(),"Second click did not unlink");p.discard();h.getLevel().removeBlock(pos,false);h.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="spacesuit",timeoutTicks=100)
    public static void nativeBacktankTickerCannotFillInVacuumButResumesInAir(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(2,3,2));var pos=new BlockPos(origin.getX(),100,origin.getZ());var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:copper_backtank"));
        h.getLevel().setBlockAndUpdate(pos,block.defaultBlockState());var be=(com.simibubi.create.content.equipment.armor.BacktankBlockEntity)h.getLevel().getBlockEntity(pos);
        var motor=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor"));h.getLevel().setBlockAndUpdate(pos.above(),motor.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,net.minecraft.core.Direction.DOWN));
        int y=PlanetConfig.SPACE_ENTRY.get();PlanetConfig.SPACE_ENTRY.set(pos.getY()-1);
        h.runAfterDelay(25,()->{try{h.assertTrue(be.getAirLevel()==0,"Backtank charged itself in vacuum");PlanetConfig.SPACE_ENTRY.set(y);h.runAfterDelay(25,()->{try{h.assertTrue(be.getAirLevel()>0,"Backtank failed to resume in air speed="+be.getSpeed()+" blocked="+io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(h.getLevel(),pos,be.getBlockState()));h.succeed();}finally{PlanetConfig.SPACE_ENTRY.set(y);h.getLevel().removeBlock(pos.above(),false);h.getLevel().removeBlock(pos,false);}});}catch(Throwable e){PlanetConfig.SPACE_ENTRY.set(y);throw e;}});
    }
}

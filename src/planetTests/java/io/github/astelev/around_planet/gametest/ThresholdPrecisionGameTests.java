package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.precision.*;
import io.github.astelev.around_planet.manufacturing.*;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import com.simibubi.create.content.redstone.thresholdSwitch.*;
import com.simibubi.create.content.redstone.DirectedDirectionalBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class ThresholdPrecisionGameTests {
    public static ThresholdSwitchBlockEntity create(net.minecraft.server.level.ServerLevel level,BlockPos pos){
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:stockpile_switch"));
        level.setBlockAndUpdate(pos,block.defaultBlockState().setValue(DirectedDirectionalBlock.TARGET,AttachFace.WALL).setValue(DirectedDirectionalBlock.FACING,Direction.SOUTH));
        return (ThresholdSwitchBlockEntity)level.getBlockEntity(pos);
    }
    public static ItemStack gear(){return ManufacturingRegistry.part(PartKind.PRECISION_GEAR,new PartData(ResourceLocation.parse("around_planet:iron"),MaterialStats.NONE,"surface",0xcccccc),2);}
    @GameTest(template="empty",templateNamespace="around_planet",batch="thresholdPrecision",timeoutTicks=80)
    public static void upgradePaymentPersistenceAndPickup(GameTestHelper h){
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var be=create(level,p);
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(Vec3.atCenterOf(p.north()));
        var hit=new BlockHitResult(Vec3.atCenterOf(p),Direction.NORTH,p,false);var empty=new ItemStack(ManufacturingRegistry.PARTS.get(PartKind.PRECISION_GEAR).get());player.setItemInHand(InteractionHand.MAIN_HAND,empty);
        PrecisionUpgradeEvents.upgrade(new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,p,hit));h.assertTrue(!((ThresholdPrecision)be).around_planet$precise()&&empty.getCount()==1,"Unfinished gear installed an upgrade");
        var gear=gear();player.setItemInHand(InteractionHand.MAIN_HAND,gear);var event=new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,p,hit);PrecisionUpgradeEvents.upgrade(event);
        h.assertTrue(event.isCanceled()&&((ThresholdPrecision)be).around_planet$precise()&&gear.getCount()==1,"Upgrade was not installed with exactly one gear");
        PrecisionUpgradeEvents.upgrade(new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,p,hit));h.assertTrue(gear.getCount()==1,"Duplicate upgrade consumed another gear");
        be.offWhenBelow=251;be.onWhenAbove=749;
        var saved=be.saveWithFullMetadata(level.registryAccess());var reloaded=(ThresholdSwitchBlockEntity)BlockEntity.loadStatic(p,be.getBlockState(),saved,level.registryAccess());h.assertTrue(((ThresholdPrecision)reloaded).around_planet$precise()&&reloaded.offWhenBelow==251&&reloaded.onWhenAbove==749,"Upgrade or exact thresholds lost on save/load");
        var drops=Block.getDrops(be.getBlockState(),level,p,be,player,new ItemStack(Items.NETHERITE_PICKAXE));var drop=drops.stream().filter(s->s.is(be.getBlockState().getBlock().asItem())).findFirst().orElseThrow();
        var data=drop.get(DataComponents.BLOCK_ENTITY_DATA);h.assertTrue(data!=null&&data.copyTag().getBoolean(ThresholdPrecision.KEY),"Direct Create wrench/mining drop lost upgrade");
        var target=p.east(3);var state=be.getBlockState();level.setBlockAndUpdate(target,state);var placed=(ThresholdSwitchBlockEntity)level.getBlockEntity(target);h.assertTrue(BlockItem.updateCustomBlockEntityTag(level,player,target,drop),"Vanilla item placement rejected upgrade data");h.assertTrue(((ThresholdPrecision)placed).around_planet$precise()&&placed.offWhenBelow==251&&placed.onWhenAbove==749,"Pickup data did not restore exact settings");
        level.removeBlock(p,false);level.removeBlock(target,false);h.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="thresholdDiffuser",timeoutTicks=100)
    public static void actualDiffuserOxygenFilterAndMillibucketHysteresis(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var source=p.south();l.setBlockAndUpdate(source,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());
        var c=((CarbonCycle)l.getBlockEntity(source)).around_planet$carbon();var oxygen=BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));c.oxygen.fill(new FluidStack(oxygen,751),FluidAction.EXECUTE);c.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),3000),FluidAction.EXECUTE);
        var be=create(l,p);be.initialize();be.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(oxygen.getBucket()));((ThresholdPrecision)be).around_planet$precise(true);be.offWhenBelow=250;be.onWhenAbove=750;
        be.updateCurrentLevel();h.assertTrue(be.currentLevel==751&&be.shouldBePowered(),"Filtered O2 did not trigger upper threshold: "+be.currentLevel);h.assertTrue(be.format(751,false).getString().contains("751"),"Millibucket formatting lost precision");
        c.oxygen.drain(251,FluidAction.EXECUTE);be.updateCurrentLevel();h.assertTrue(be.currentLevel==500&&be.shouldBePowered(),"Hysteresis did not hold within fractional-bucket range");
        c.oxygen.drain(250,FluidAction.EXECUTE);be.updateCurrentLevel();h.assertTrue(be.currentLevel==250&&!be.shouldBePowered(),"Pump signal did not stop at oxygen reserve despite CO2");
        c.oxygen.fill(new FluidStack(oxygen,499),FluidAction.EXECUTE);be.updateCurrentLevel();h.assertTrue(!be.shouldBePowered(),"Upper threshold rounded down from 750 to 749");c.oxygen.fill(new FluidStack(oxygen,1),FluidAction.EXECUTE);be.updateCurrentLevel();h.assertTrue(be.shouldBePowered(),"Exact 750 mB upper threshold missed");
        l.removeBlock(p,false);l.removeBlock(source,false);h.succeed();
    }
}

package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import java.util.*;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class CarbonShipGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="carbonShip",timeoutTicks=420)
    public static void nativeShipConsumptionAndPhotosynthesisSurviveAssembly(GameTestHelper h){h.runAfterDelay(3,()->{
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));var blocks=new ArrayList<BlockPos>();
        for(int x=0;x<=4;x++)for(int y=0;y<=4;y++)for(int z=0;z<=4;z++)if(x==0||x==4||y==0||y==4||z==0||z==4){var pos=p.offset(x,y,z);level.setBlockAndUpdate(pos,Blocks.IRON_BLOCK.defaultBlockState());blocks.add(pos);}
        var machine=p.offset(2,1,2);level.setBlockAndUpdate(machine,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());blocks.add(machine);level.setBlockAndUpdate(machine.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());blocks.add(machine.west());
        var plant=machine.east().above();level.setBlockAndUpdate(plant.below(),Blocks.FARMLAND.defaultBlockState());blocks.add(plant.below());level.setBlockAndUpdate(plant,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7));blocks.add(plant);level.setBlockAndUpdate(plant.above(2),Blocks.GLOWSTONE.defaultBlockState());
        var heater=machine.south();level.setBlockAndUpdate(heater,Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,false));blocks.add(heater);
        var initial=(OxygeneDiffuserBlockEntity)level.getBlockEntity(machine);initial.oxygenTank.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen")),1000),FluidAction.EXECUTE);((CarbonCycle)initial).around_planet$carbon().carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),500),FluidAction.EXECUTE);
        var container=SubLevelContainer.getContainer(level);var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,blocks,new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX()+4,p.getY()+4,p.getZ()+4));
        container.physicsSystem().getPipeline().teleport(ship,new org.joml.Vector3d(30000,6144,0),ship.logicalPose().orientation());ship.updateBoundingBox();ship.updateLastPose();container.physicsSystem().getPipeline().resetVelocity(ship);container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
        // Floating laboratory: this fixture has no orbital controller to cancel world gravity.
        h.onEachTick(()->{if(!ship.isRemoved()){container.physicsSystem().getPipeline().resetVelocity(ship);ship.updateBoundingBox();}});
        var moved=ship.getPlot().getLoadedChunks().stream().flatMap(c->c.getChunk().getBlockEntities().values().stream()).filter(be->be instanceof OxygeneDiffuserBlockEntity).map(be->(OxygeneDiffuserBlockEntity)be).findFirst().orElseThrow();var cycle=((CarbonCycle)moved).around_planet$carbon();
        h.runAfterDelay(170,()->{try{h.assertTrue(cycle.volume>0&&cycle.units>=1,"Real physical room plant scan failed volume="+cycle.volume+" units="+cycle.units);h.assertTrue(cycle.consumed>0,"Native physical diffuser drain was not measured");h.assertTrue(cycle.carbon.getFluidAmount()>500,"Native Deep Seas consumption did not create CO2");h.assertTrue(cycle.oxygen.getFluidAmount()+cycle.carbon.getFluidAmount()==1500,"Physical diffuser cycle lost or created gas during assembly/operation");var fire=ship.getPlot().getLoadedChunks().stream().flatMap(c->c.getChunk().getBlockEntities().values().stream()).filter(be->be instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity).findFirst().orElseThrow().getBlockPos();level.setBlockAndUpdate(fire,level.getBlockState(fire).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true));
            h.runAfterDelay(40,()->{try{h.assertTrue(cycle.consumed==60,"Physical active campfire did not add 10 mB/s: "+cycle.consumed+" state="+level.getBlockState(fire)+" blocked="+io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(level,fire,level.getBlockState(fire)));cycle.consume(Integer.MAX_VALUE,FluidAction.EXECUTE);
            h.runAfterDelay(25,()->{try{h.assertTrue(cycle.converted>0&&cycle.volume>0,"Orbital greenhouse did not recover from an empty oxygen tank");h.assertTrue(cycle.oxygen.getFluidAmount()+cycle.carbon.getFluidAmount()==1500,"CO2-only orbital recovery created or lost gas");h.succeed();}finally{container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}});
            }catch(Throwable failure){container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);throw failure;}});
        }catch(Throwable failure){container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);throw failure;}});
    });}
}

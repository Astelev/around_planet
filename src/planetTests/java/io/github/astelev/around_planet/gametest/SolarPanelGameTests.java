package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.solar.SolarPanelEntity;
import io.github.astelev.around_planet.solar.SolarPanelRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@PrefixGameTestTemplate(false)
public final class SolarPanelGameTests {
    @GameTest(template="empty",templateNamespace="around_planet")
    public static void thinPanelsShareEnergyAcrossEdgesAndSplit(GameTestHelper test){
        var level=test.getLevel();
        var origin=test.absolutePos(new BlockPos(1,3,1));
        var middle=origin.east();
        var end=middle.east();
        var stacked=origin.above();
        var folded=origin.west();
        var panel=SolarPanelRegistry.BLOCK.get().defaultBlockState();
        level.setBlockAndUpdate(origin,panel);
        level.setBlockAndUpdate(middle,panel);
        level.setBlockAndUpdate(end,panel);
        level.setBlockAndUpdate(stacked,panel);
        level.setBlockAndUpdate(folded,panel.setValue(BlockStateProperties.ATTACHED,true)
                .setValue(BlockStateProperties.FACING,Direction.WEST));
        var bounds=panel.getCollisionShape(level,origin).bounds();
        test.assertTrue(bounds.maxY-bounds.minY==.125,"Collision must match the two-pixel plate");
        for(var pos:new BlockPos[]{origin,end,stacked}){
            var nbt=new CompoundTag();
            nbt.putInt("Energy",200);
            level.getBlockEntity(pos).loadWithComponents(nbt,level.registryAccess());
        }
        var first=level.getCapability(Capabilities.EnergyStorage.BLOCK,origin,Direction.UP);
        var last=level.getCapability(Capabilities.EnergyStorage.BLOCK,end,Direction.UP);
        var upper=level.getCapability(Capabilities.EnergyStorage.BLOCK,stacked,Direction.UP);
        test.assertTrue(first.getMaxEnergyStored()==16000 && first.getEnergyStored()==400 && last.getEnergyStored()==400,
                "The planar sheet and its folded edge must share a buffer");
        test.assertTrue(upper.getMaxEnergyStored()==4000 && upper.getEnergyStored()==200,
                "Face-to-face folded panels must stay electrically separate");
        test.assertTrue(first.extractEnergy(250,true)==250 && last.getEnergyStored()==400,"Simulation modified the sheet");
        test.assertTrue(first.extractEnergy(250,false)==250 && last.getEnergyStored()==150,"Remote draw duplicated charge");
        level.removeBlock(middle,false);
        test.assertTrue(first.getMaxEnergyStored()==8000 && last.getMaxEnergyStored()==4000
                && first.getEnergyStored()+last.getEnergyStored()==150,"Splitting the sheet changed total charge");
        test.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="solar_generation")
    public static void sunlightChargesOnlyTheIlluminatedSide(GameTestHelper test){
        var level=test.getLevel();
        var pos=new BlockPos(0,200,0);
        var bright=SolarPanelRegistry.BLOCK.get().defaultBlockState();
        level.getChunkAt(pos);
        level.setChunkForced(0,0,true);
        level.setBlockAndUpdate(pos,bright);
        level.setDayTime(6000);
        // Keep the opposite-facing panels electrically separate during the generation check.
        level.setBlockAndUpdate(pos.east(),bright.setValue(BlockStateProperties.FACING,Direction.DOWN)
                .setValue(BlockStateProperties.ATTACHED,true));
        test.succeedWhen(()->{
            var lit=level.getCapability(Capabilities.EnergyStorage.BLOCK,pos,Direction.UP);
            var dark=level.getCapability(Capabilities.EnergyStorage.BLOCK,pos.east(),Direction.DOWN);
            test.assertTrue(lit.getEnergyStored()>0 && dark.getEnergyStored()==0,
                    "At noon only the panel facing the Sun should produce FE");
            var source=(SolarPanelEntity)level.getBlockEntity(pos);
            var clientCopy=new SolarPanelEntity(pos,bright);
            clientCopy.handleUpdateTag(source.getUpdatePacket().getTag(),level.registryAccess());
            test.assertTrue(clientCopy.productionForDisplay()>0
                    && clientCopy.productionForDisplay()==source.productionForDisplay(),
                    "The production update must carry the server's nonzero reading");
            if(net.neoforged.fml.ModList.get().isLoaded("create")){
                var goggles=(com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation)(Object)clientCopy;
                var lines=new java.util.ArrayList<net.minecraft.network.chat.Component>();
                test.assertTrue(goggles.addToGoggleTooltip(lines,false) && lines.size()==1
                        && lines.getFirst().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text
                        && text.getKey().equals("around_planet.solar_panel.production"),
                        "Create goggles must expose the synchronized production reading");
            }
            level.removeBlock(pos,false);
            level.removeBlock(pos.east(),false);
            level.setChunkForced(0,0,false);
        });
    }
}

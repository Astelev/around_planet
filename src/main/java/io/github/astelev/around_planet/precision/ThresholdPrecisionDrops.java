package io.github.astelev.around_planet.precision;

import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

public final class ThresholdPrecisionDrops {
    public static void attach(BlockEntity be,BlockState state,List<ItemStack> drops){
        if(!(be instanceof ThresholdSwitchBlockEntity threshold)||be.getLevel()==null)return;
        var data=new CompoundTag();threshold.writeSafe(data,be.getLevel().registryAccess());
        data.putString("id",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString());
        for(var stack:drops)if(stack.is(state.getBlock().asItem()))stack.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(data));
    }
    private ThresholdPrecisionDrops(){}
}

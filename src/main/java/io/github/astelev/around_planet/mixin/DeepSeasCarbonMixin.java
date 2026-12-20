package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.carbon.*;
import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.*;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets="com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity",remap=false)
public abstract class DeepSeasCarbonMixin implements CarbonCycle {
    @Shadow @Final public FluidTank oxygenTank;
    @Unique private DiffuserCarbon around_planet$cycle;
    public DiffuserCarbon around_planet$carbon(){return around_planet$cycle;}
    @Inject(method="<init>",at=@At("RETURN")) private void around_planet$create(CallbackInfo ci){around_planet$cycle=new DiffuserCarbon((net.minecraft.world.level.block.entity.BlockEntity)(Object)this,oxygenTank);}
    /** In vacuum CO2 can maintain room discovery; terrestrial underwater breathing keeps its native O2 gate. */
    @ModifyExpressionValue(method="tick",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/fluids/capability/templates/FluidTank;getFluidAmount()I",ordinal=0))
    private static int around_planet$roomGas(int amount,@Local(argsOnly=true) OxygeneDiffuserBlockEntity source){return amount>0?amount:io.github.astelev.around_planet.PlanetConfig.CARBON_CYCLE.get()&&((CarbonCycle)source).around_planet$carbon().carbon.getFluidAmount()>0&&io.github.astelev.around_planet.lifesupport.VacuumEnvironment.outside(source.getLevel(),source.getBlockPos())?1:0;}
    @WrapOperation(method="tick",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/fluids/capability/templates/FluidTank;drain(ILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;"))
    private static FluidStack around_planet$exhaust(FluidTank tank,int amount,IFluidHandler.FluidAction action,Operation<FluidStack> original,@Local(argsOnly=true) OxygeneDiffuserBlockEntity source){var used=original.call(tank,amount,action);((CarbonCycle)source).around_planet$carbon().exhaust(used,action);return used;}
    @Inject(method="saveAdditional",at=@At("RETURN")) private void around_planet$save(CompoundTag n,HolderLookup.Provider r,CallbackInfo ci){around_planet$cycle.save(n,r);}
    @Inject(method="loadAdditional",at=@At("RETURN")) private void around_planet$load(CompoundTag n,HolderLookup.Provider r,CallbackInfo ci){around_planet$cycle.load(n,r);}
    @ModifyArg(method="addToGoggleTooltip",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/fluids/FluidStack;<init>(Lnet/minecraft/world/level/material/Fluid;I)V"),index=0)
    private net.minecraft.world.level.material.Fluid around_planet$emptyGasTooltip(net.minecraft.world.level.material.Fluid original){return around_planet$cycle.regeneratedGas();}
    @Inject(method="addToGoggleTooltip",at=@At("RETURN")) private void around_planet$goggles(java.util.List<Component> lines,boolean sneak,CallbackInfoReturnable<Boolean> cir){var c=around_planet$cycle;
        lines.add(Component.translatable("around_planet.carbon.tank",c.carbon.getFluidAmount(),c.carbon.getCapacity()).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.translatable(c.regeneratedGas()==io.github.astelev.around_planet.compat.petrochem.BreathingGases.air()&&io.github.astelev.around_planet.compat.petrochem.BreathingGases.petrochem()?"around_planet.carbon.air_consumption":"around_planet.carbon.consumption",c.consumed).withStyle(net.minecraft.ChatFormatting.GOLD));
        lines.add(Component.translatable("around_planet.carbon.plants",String.format(java.util.Locale.ROOT,"%.2f",c.units),c.converted).withStyle(net.minecraft.ChatFormatting.GREEN));
        lines.add(Component.translatable("around_planet.carbon.light",String.format(java.util.Locale.ROOT,"%.2f",c.litUnits),io.github.astelev.around_planet.PlanetConfig.PHOTO_LIGHT.get()).withStyle(c.units>0&&c.litUnits==0?net.minecraft.ChatFormatting.GOLD:net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.translatable("around_planet.carbon.room",c.volume,String.format(java.util.Locale.ROOT,"%.2f",c.concentration())).withStyle(net.minecraft.ChatFormatting.GRAY));
        if(sneak)lines.add(Component.translatable("around_planet.carbon.ports").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}

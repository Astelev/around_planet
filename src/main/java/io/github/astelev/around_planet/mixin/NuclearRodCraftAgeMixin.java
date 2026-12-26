package io.github.astelev.around_planet.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(net.minecraft.world.item.crafting.ShapedRecipe.class)
public abstract class NuclearRodCraftAgeMixin {
 @Inject(method="assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",at=@At("RETURN"))
 private void stamp(net.minecraft.world.item.crafting.CraftingInput input,net.minecraft.core.HolderLookup.Provider lookup,CallbackInfoReturnable<net.minecraft.world.item.ItemStack> ci){var server=net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();if(server!=null&&server.isSameThread())io.github.astelev.around_planet.nuclear.FuelRodItem.stamp(ci.getReturnValue(),server.overworld().getGameTime());}
}

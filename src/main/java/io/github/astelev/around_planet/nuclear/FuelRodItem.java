package io.github.astelev.around_planet.nuclear;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
public final class FuelRodItem extends BlockItem {
 public FuelRodItem(net.minecraft.world.level.block.Block block,Properties p){super(block,p);}
 public static long born(ItemStack stack){var data=stack.get(DataComponents.BLOCK_ENTITY_DATA);return data==null?-1:data.copyTag().contains("BirthTick")?data.copyTag().getLong("BirthTick"):-1;}
 public static void stamp(ItemStack stack,long now){if(stack.getItem() instanceof FuelRodItem&&born(stack)<0){var n=new net.minecraft.nbt.CompoundTag();n.putLong("BirthTick",now);BlockItem.setBlockEntityData(stack,NuclearRegistry.ROD_TYPE.get(),n);}}
 private static boolean expired(ItemStack stack,net.minecraft.world.level.Level l){return NuclearDecay.fraction(NuclearDecay.now(l),born(stack),io.github.astelev.around_planet.thermal.ThermalConfig.ROD_LIFE.get())>=1;}
 @Override public net.minecraft.world.InteractionResult place(net.minecraft.world.item.context.BlockPlaceContext c){if(!c.getLevel().isClientSide)stamp(c.getItemInHand(),NuclearDecay.now(c.getLevel()));return expired(c.getItemInHand(),c.getLevel())?net.minecraft.world.InteractionResult.FAIL:super.place(c);}
 @Override public void inventoryTick(ItemStack s,net.minecraft.world.level.Level l,net.minecraft.world.entity.Entity e,int slot,boolean selected){super.inventoryTick(s,l,e,slot,selected);if(!l.isClientSide){stamp(s,NuclearDecay.now(l));if(expired(s,l))s.shrink(s.getCount());}}
 @Override public boolean onEntityItemUpdate(ItemStack stack,net.minecraft.world.entity.item.ItemEntity entity){if(!entity.level().isClientSide){stamp(stack,NuclearDecay.now(entity.level()));if(expired(stack,entity.level())){entity.discard();return true;}}return false;}
 @Override public void appendHoverText(ItemStack s,TooltipContext c,java.util.List<net.minecraft.network.chat.Component> lines,TooltipFlag f){super.appendHoverText(s,c,lines,f);if(c.level()!=null&&io.github.astelev.around_planet.thermal.ThermalConfig.SPEC.isLoaded())lines.add(net.minecraft.network.chat.Component.translatable("around_planet.nuclear.decay",String.format(java.util.Locale.ROOT,"%.3f",100*NuclearDecay.fraction(NuclearDecay.now(c.level()),born(s),io.github.astelev.around_planet.thermal.ThermalConfig.ROD_LIFE.get()))));}
}

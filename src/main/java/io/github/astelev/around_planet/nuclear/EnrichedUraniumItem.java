package io.github.astelev.around_planet.nuclear;
public final class EnrichedUraniumItem extends net.minecraft.world.item.Item {
 public EnrichedUraniumItem(Properties p){super(p);}
 @Override public void appendHoverText(net.minecraft.world.item.ItemStack s,TooltipContext c,java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag f){super.appendHoverText(s,c,lines,f);lines.add(net.minecraft.network.chat.Component.translatable("around_planet.nuclear.maximum_mixer"));}
}

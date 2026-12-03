package io.github.astelev.around_planet.suit;

import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;

public final class SpacesuitHelmetItem extends ArmorItem {
    public SpacesuitHelmetItem(Properties p){super(SpacesuitRegistry.MATERIAL,Type.HELMET,p);}
    @Override public InteractionResult useOn(UseOnContext c){var be=c.getLevel().getBlockEntity(c.getClickedPos());if(!HelmetData.supported(be))return InteractionResult.PASS;if(!c.getLevel().isClientSide&&HelmetData.bind(c.getItemInHand(),be)&&c.getPlayer()!=null)c.getPlayer().displayClientMessage(Component.translatable("around_planet.suit.bound",HelmetData.targets(c.getItemInHand()).size()),true);return InteractionResult.sidedSuccess(c.getLevel().isClientSide);}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){if(player.isShiftKeyDown()){if(level.isClientSide)io.github.astelev.around_planet.client.SpacesuitScreen.open(hand==InteractionHand.MAIN_HAND?0:1);return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);}return super.use(level,player,hand);}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,java.util.List<Component> lines,TooltipFlag f){super.appendHoverText(s,c,lines,f);lines.add(Component.translatable("around_planet.suit.bind_hint"));lines.add(Component.translatable("around_planet.suit.settings_hint"));lines.add(Component.translatable("around_planet.suit.bound",HelmetData.targets(s).size()));}
}

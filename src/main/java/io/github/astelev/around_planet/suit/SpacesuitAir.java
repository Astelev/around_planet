package io.github.astelev.around_planet.suit;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Smallest positive cylinder first; reserve cylinders stay untouched. No inventory scans outside breathing. */
public final class SpacesuitAir {
    public static ItemStack cylinder(Player p){ItemStack best=ItemStack.EMPTY;for(var stack:p.getInventory().items)if(OxygenCylinderItem.oxygen(stack)>0&&(best.isEmpty()||OxygenCylinderItem.oxygen(stack)<OxygenCylinderItem.oxygen(best)))best=stack;for(var stack:p.getInventory().offhand)if(OxygenCylinderItem.oxygen(stack)>0&&(best.isEmpty()||OxygenCylinderItem.oxygen(stack)<OxygenCylinderItem.oxygen(best)))best=stack;return best;}
    public static boolean supply(Player p){if(!SpacesuitRegistry.sealed(p))return false;var cylinder=cylinder(p);if(cylinder.isEmpty())return false;if(!p.level().isClientSide&&p.tickCount%20==0){OxygenCylinderItem.oxygen(cylinder,OxygenCylinderItem.oxygen(cylinder)-1);p.getInventory().setChanged();}return true;}
    private SpacesuitAir(){}
}

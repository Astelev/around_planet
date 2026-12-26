package io.github.astelev.around_planet.placement;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
/** Free-standing directional blocks follow the player's view; sneak reverses the direction. */
public final class LookPlacement {
 public static boolean reversed(BlockPlaceContext c){return c.getPlayer()!=null&&c.getPlayer().isShiftKeyDown();}
 public static Direction facing(BlockPlaceContext c){var d=c.getNearestLookingDirection();return reversed(c)?d.getOpposite():d;}
 public static Direction horizontal(BlockPlaceContext c){var d=c.getHorizontalDirection();return reversed(c)?d.getOpposite():d;}
 private LookPlacement(){}
}

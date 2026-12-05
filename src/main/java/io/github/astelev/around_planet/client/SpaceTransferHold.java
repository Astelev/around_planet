package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.network.*;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.*;

/** Only the server-requested standing-player transfer is held; no global collision limits. */
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class SpaceTransferHold {
  private static java.util.UUID ship,nonce;private static long until;private static org.joml.Vector3d source,target;
  public static void prepare(SpaceTransferBarrier.Prepare p){
    if(p.cancel()){if(p.nonce().equals(nonce))release();return;}
    ship=p.ship();nonce=p.nonce();var player=Minecraft.getInstance().player;source=player==null?null:new org.joml.Vector3d(player.getX(),player.getY(),player.getZ());target=null;until=System.nanoTime()+4_000_000_000L;clearMotion();
    PacketDistributor.sendToServer(new SpaceTransferBarrier.Ack(ship,nonce));
  }
  public static boolean active(){if(ship==null)return false;if(System.nanoTime()>until){release();return false;}return true;}
  public static void commit(SpaceTransferPayload p){if(ship==null||source==null)return;for(var m:p.moves())if(m.ship().equals(ship)){target=io.github.astelev.around_planet.compat.SpaceRotation.point(source,new org.joml.Vector3d(m.x(),m.y(),m.z()),new org.joml.Vector3d(m.x()+m.dx(),m.y()+m.dy(),m.z()+m.dz()),new org.joml.Quaterniond(m.qx(),m.qy(),m.qz(),m.qw()));arrived();return;}}
  public static void arrived(){var p=Minecraft.getInstance().player;if(p!=null&&target!=null){var at=new org.joml.Vector3d(p.getX(),p.getY(),p.getZ());if(at.distanceSquared(target)<at.distanceSquared(source))release();}}
  private static void clearMotion(){var p=Minecraft.getInstance().player;if(p==null)return;
    var info=((EntityMovementExtension)p).sable$getCollisionInfo();if(info!=null){info.inheritedMotion=null;if(info.firstCollisions!=null)info.firstCollisions.clear();}
    ((LivingEntityMovementExtension)p).sable$getInheritedVelocity().zero();
  }
  private static void release(){clearMotion();ship=null;nonce=null;source=null;target=null;}
  @net.neoforged.bus.api.SubscribeEvent public static void logout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){ship=null;nonce=null;source=null;target=null;}
  private SpaceTransferHold(){}
}

package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.diagnostics.SeamDiagnostics;
import io.github.astelev.around_planet.network.ShipMiningWatchPayload.*;
import io.github.astelev.around_planet.network.ShipMiningWatchPayload;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;

/** Event-driven, read-only mining telemetry. Never requests a chunk or sends a block update. */
public final class ShipMiningWatch {
    private record Action(String action,int sequence,String result,long tick){}
    private static final Map<ServerPlayer,LinkedHashMap<BlockPos,Action>> ACTIONS=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    public static void action(ServerPlayer player,ServerboundPlayerActionPacket packet){
        if(!SeamDiagnostics.enabled()||!player.serverLevel().getServer().isSameThread())return;
        var action=packet.getAction();
        if(action!=ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK&&action!=ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK&&action!=ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK)return;
        var pos=packet.getPos();if(Sable.HELPER.getContaining(player.level(),pos)==null)return;
        var cache=ACTIONS.computeIfAbsent(player,k->new LinkedHashMap<>());
        cache.remove(pos);cache.put(pos.immutable(),new Action(action.name(),packet.getSequence(),"NOT_OBSERVED",player.level().getGameTime()));
        while(cache.size()>16)cache.remove(cache.keySet().iterator().next());
    }
    public static void use(ServerPlayer player,net.minecraft.network.protocol.game.ServerboundUseItemOnPacket packet){
        if(!SeamDiagnostics.enabled()||!player.serverLevel().getServer().isSameThread())return;
        var pos=packet.getHitResult().getBlockPos();if(Sable.HELPER.getContaining(player.level(),pos)==null)return;
        var cache=ACTIONS.computeIfAbsent(player,k->new LinkedHashMap<>());
        cache.remove(pos);cache.put(pos.immutable(),new Action("USE_ITEM_ON",packet.getSequence(),"NOT_OBSERVED",player.level().getGameTime()));
        while(cache.size()>16)cache.remove(cache.keySet().iterator().next());
    }
    public static void result(ServerPlayer player,BlockPos pos,boolean destroyed){
        if(!SeamDiagnostics.enabled())return;
        var cache=ACTIONS.get(player);if(cache==null)return;var old=cache.get(pos);if(old==null)return;
        cache.put(pos.immutable(),new Action(old.action,old.sequence,destroyed?"DESTROYED":"REJECTED",old.tick));
    }
    public static Sample capture(SubLevel ship,BlockPos pos){
        if(ship==null||ship.isRemoved())return Sample.missing(ShipMiningWatchPayload.NONE);
        for(var holder:ship.getPlot().getLoadedChunks()){
            var chunk=holder.getChunk();if(chunk==null||chunk.getPos().x!=(pos.getX()>>4)||chunk.getPos().z!=(pos.getZ()>>4))continue;
            int index=chunk.getSectionIndex(pos.getY());if(index<0||index>=chunk.getSections().length)break;
            var section=chunk.getSection(index);var fingerprint=ShipSyncProbe.fingerprint(SectionPos.of(pos).asLong(),section);
            return new Sample(ship.getUniqueId(),true,Block.getId(section.getBlockState(pos.getX()&15,pos.getY()&15,pos.getZ()&15)),
                    Block.getId(chunk.getBlockState(pos)),fingerprint.hash(),fingerprint.blocks(),section.hasOnlyAir());
        }
        return Sample.missing(ship.getUniqueId());
    }
    public static void reply(ServerPlayer player,Request request){
        if(!SeamDiagnostics.enabled()||!player.connection.hasChannel(Reply.TYPE))return;
        long now=player.level().getGameTime();var last=LAST.get(player);if(last!=null&&now-last<20)return;LAST.put(player,now);
        var container=SubLevelContainer.getContainer(player.level());if(container==null)return;
        var original=container.getSubLevel(request.ship());
        var actual=Sable.HELPER.getContaining(player.level(),request.pos());
        // A missing old ID may be a genuine split. Only sample a loaded, nearby actual owner.
        // Missing owners return no world data; supplied coordinates never force a chunk load.
        if(actual!=null){
            if(ShipSyncProbe.distance(actual,player.position())>32*32)return;
            var world=actual.logicalPose().transformPosition(new org.joml.Vector3d(request.pos().getX()+.5,request.pos().getY()+.5,request.pos().getZ()+.5));
            if(world.distanceSquared(player.getX(),player.getY(),player.getZ())>32*32)return;
        }else if(original!=null&&ShipSyncProbe.distance(original,player.position())>32*32)return;
        var sample=capture(actual,request.pos());var cache=ACTIONS.get(player);var action=cache==null?null:cache.get(request.pos());
        int age=action==null?-1:(int)Math.clamp(now-action.tick,0,Integer.MAX_VALUE);
        var response=new Reply(request.trace(),request.ship(),request.pos(),request.before(),request.attempt(),sample,
                action==null?"NOT_OBSERVED":action.action,action==null?-1:action.sequence,
                action==null?"NOT_OBSERVED":action.result,age);
        AroundPlanet.LOGGER.info("[AP-SHIP-MINING] side=server trace={} attempt={} player={} dim={} requestedShip={} actualShip={} pos={} action={} sequence={} result={} actionAge={} loaded={} raw={} blocks={} hash={}",
                request.trace(),request.attempt(),player.getUUID(),player.level().dimension().location(),request.ship(),sample.owner(),request.pos(),response.action(),response.sequence(),response.result(),age,sample.loaded(),sample.raw(),sample.blocks(),Long.toUnsignedString(sample.hash(),16));
        PacketDistributor.sendToPlayer(player,response);
    }
    private ShipMiningWatch(){}
}

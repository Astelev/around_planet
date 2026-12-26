package io.github.astelev.around_planet.client;

import dev.ryanhcode.sable.Sable;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.compat.ShipMiningWatch;
import io.github.astelev.around_planet.diagnostics.SeamDiagnostics;
import io.github.astelev.around_planet.network.ShipMiningWatchPayload.*;
import io.github.astelev.around_planet.network.ShipMiningWatchPayload;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ShipMiningWatchClient {
    private static final class Pending {
        final long trace;final UUID ship;final BlockPos pos;final int before;final ResourceLocation dimension;final String kind;Sample firstServer,firstClient;
        long due,sent;int attempt;boolean awaiting,firstMismatch;
        Pending(long trace,UUID ship,BlockPos pos,int before,ResourceLocation dimension,long due,String kind){this.kind=kind;this.trace=trace;this.ship=ship;this.pos=pos.immutable();this.before=before;this.dimension=dimension;this.due=due;}
    }
    private static final Map<Long,Pending> PENDING=new LinkedHashMap<>();
    private static long nextAdmission,counter,ticks;private static Object level;private static boolean unsupported;
    public static long reports,confirmedMismatches;public static String lastState="NONE";
    public static void begin(BlockPos pos){begin(pos,"MINING");}
    public static void begin(BlockPos pos,String kind){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||!SeamDiagnostics.enabled())return;
        if(mc.level!=level)reset(mc.level);
        if(ticks<nextAdmission||PENDING.size()>=8)return;
        var owner=Sable.HELPER.getContaining(mc.level,pos);if(owner==null)return;
        if(mc.getConnection()==null||!mc.getConnection().hasChannel(Request.TYPE)){
            if(!unsupported){unsupported=true;AroundPlanet.LOGGER.info("[AP-SHIP-MINING] state=UNSUPPORTED_SERVER automatic mining diagnostics channel unavailable");}return;
        }
        var sample=ShipMiningWatch.capture(owner,pos);if(!sample.loaded())return;
        var pending=new Pending(++counter,owner.getUniqueId(),pos,sample.raw(),mc.level.dimension().location(),ticks+20,kind);
        PENDING.put(pending.trace,pending);nextAdmission=ticks+20;
        AroundPlanet.LOGGER.info("[AP-SHIP-MINING] side=client trace={} state=ACTION kind={} ship={} pos={} rawBefore={} viewBefore={} delayedTicks=20",pending.trace,kind,pending.ship,pos,sample.raw(),sample.view());
    }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();if(mc.level!=level)reset(mc.level);ticks++;
        if(mc.level==null||mc.getConnection()==null||!SeamDiagnostics.enabled()){PENDING.clear();return;}
        var iterator=PENDING.values().iterator();while(iterator.hasNext()){
            var p=iterator.next();
            if(p.awaiting){if(ticks-p.sent>200){AroundPlanet.LOGGER.warn("[AP-SHIP-MINING] side=client trace={} state=NO_REPLY pos={}",p.trace,p.pos);iterator.remove();}continue;}
            if(ticks<p.due)continue;
            if(!mc.getConnection().hasChannel(Request.TYPE)){iterator.remove();continue;}
            p.awaiting=true;p.sent=ticks;PacketDistributor.sendToServer(new Request(p.trace,p.ship,p.pos,p.before,p.attempt));
        }
    }
    public static void accept(Reply reply){
        var mc=Minecraft.getInstance();var p=PENDING.get(reply.trace());
        if(p==null||!p.awaiting||reply.attempt()!=p.attempt||!p.pos.equals(reply.pos())||!p.ship.equals(reply.ship())||mc.level==null||!p.dimension.equals(mc.level.dimension().location()))return;
        var server=reply.sample();var client=ShipMiningWatch.capture(Sable.HELPER.getContaining(mc.level,p.pos),p.pos);
        boolean mismatch=false;String state;
        if(server.owner().equals(ShipMiningWatchPayload.NONE)){state="NO_SERVER_SHIP";mismatch=!client.owner().equals(ShipMiningWatchPayload.NONE);}
        else if(client.owner().equals(ShipMiningWatchPayload.NONE)){state="NO_CLIENT_SHIP";mismatch=true;}
        else if(!server.loaded()||!client.loaded())state="UNLOADED_SAMPLE";
        else if(!server.owner().equals(client.owner())){state="OWNER_MISMATCH";mismatch=true;}
        else if(server.raw()!=client.raw()||server.hash()!=client.hash()||server.blocks()!=client.blocks()){state="SECTION_MISMATCH";mismatch=true;}
        else if(client.empty()!=(client.blocks()==0)||server.empty()!=(server.blocks()==0)){state="EMPTY_METADATA_MISMATCH";mismatch=true;}
        else state=server.view()!=client.view()?"RAW_MATCH_VIEW_DIFF":"MATCH";
        boolean stable=p.firstServer!=null&&p.firstClient!=null&&p.firstServer.equals(server)&&p.firstClient.equals(client);
        boolean confirmed=p.attempt==1&&p.firstMismatch&&mismatch&&stable;
        reports++;if(confirmed)confirmedMismatches++;lastState=state;
        String detail="[AP-SHIP-MINING] side=client trace="+p.trace+" attempt="+p.attempt+" state="+state+" confirmed="+confirmed
                +" input="+p.kind+" requestedShip="+p.ship+" serverShip="+server.owner()+" clientShip="+client.owner()+" pos="+p.pos
                +" action="+reply.action()+" sequence="+reply.sequence()+" destroyResult="+reply.result()+" actionAge="+reply.actionAge()
                +" before="+Block.stateById(p.before)+" serverRaw="+Block.stateById(server.raw())+" clientRaw="+Block.stateById(client.raw())
                +" serverView="+server.view()+" clientView="+client.view()+" blocks="+server.blocks()+"/"+client.blocks()
                +" hashes="+Long.toUnsignedString(server.hash(),16)+"/"+Long.toUnsignedString(client.hash(),16)
                +" cachedEmpty="+server.empty()+"/"+client.empty();
        if(mismatch)AroundPlanet.LOGGER.warn(detail);else AroundPlanet.LOGGER.info(detail);
        if(mismatch&&p.attempt==0){p.firstMismatch=true;p.firstServer=server;p.firstClient=client;p.attempt=1;p.awaiting=false;p.due=ticks+40;}
        else PENDING.remove(p.trace);
    }
    private static void reset(Object newLevel){level=newLevel;PENDING.clear();nextAdmission=0;unsupported=false;}
    private ShipMiningWatchClient(){}
}

package io.github.astelev.around_planet.space;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Shared surface gravity and equivalent terrestrial fall distance (specific impact energy g*h). */
@EventBusSubscriber(modid="around_planet")
public final class MoonGravity {
    public static final double EARTH_RATIO=.0123/(MoonScale.EARTH_RATIO*MoonScale.EARTH_RATIO);
    @SubscribeEvent public static void fall(LivingFallEvent event){
        if(event.getEntity().level().dimension().equals(MarsSurface.dimension())){event.setDistance((float)(event.getDistance()*MarsSurface.GRAVITY_RATIO));return;}
        if(!event.getEntity().level().dimension().equals(MoonSurface.dimension()))return;
        // Scale distance before vanilla's safe-fall threshold and rounding, not damage after it.
        event.setDistance((float)(event.getDistance()*EARTH_RATIO));
    }
    private MoonGravity(){}
}

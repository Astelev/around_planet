package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.space.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class LunarFallGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="lunarFall",timeoutTicks=40)
    public static void lunarFallUsesGravityBeforeSafeDistanceAndPreservesEarthDamage(GameTestHelper h){
        var moon=h.getLevel().getServer().getLevel(MoonSurface.dimension());
        var lunar=EntityType.ZOMBIE.create(moon);var earth=EntityType.ZOMBIE.create(h.getLevel());
        try{
            h.assertTrue(Math.abs(lunar.getGravity()/earth.getGravity()-MoonGravity.EARTH_RATIO)<1e-8,"Fall gravity ratio differs from motion gravity");
            lunar.causeFallDamage(9,1,lunar.damageSources().fall());
            h.assertTrue(lunar.getHealth()==20,"Ordinary lunar jump height caused fall damage");
            lunar.causeFallDamage(40,1,lunar.damageSources().fall());
            int expected=(int)Math.ceil(40*MoonGravity.EARTH_RATIO-3);
            h.assertTrue(lunar.getHealth()==20-expected,"High lunar fall did not use gravity-scaled impact energy");
            earth.causeFallDamage(10,1,earth.damageSources().fall());
            h.assertTrue(earth.getHealth()==13,"Terrestrial fall damage changed");
            var event=new net.neoforged.neoforge.event.entity.living.LivingFallEvent(lunar,40,.5f);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(Math.abs(event.getDistance()-40*MoonGravity.EARTH_RATIO)<1e-5&&event.getDamageMultiplier()==.5f,"External damage multiplier was overwritten");h.succeed();
        }finally{lunar.discard();earth.discard();}
    }
}

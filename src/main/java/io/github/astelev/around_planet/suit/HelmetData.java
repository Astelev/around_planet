package io.github.astelev.around_planet.suit;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Own binding and HUD state. Only positions on one structure may be linked at a time. */
public final class HelmetData {
    private static final String KEY="AroundPlanetHelmet";
    public static boolean helmet(ItemStack s){return s.getItem() instanceof SpacesuitHelmetItem;}
    public static CompoundTag data(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);}
    private static void update(ItemStack s,java.util.function.Consumer<CompoundTag> edit){CustomData.update(DataComponents.CUSTOM_DATA,s,n->{var tag=n.getCompound(KEY);edit.accept(tag);n.put(KEY,tag);});}
    public static UUID structure(ItemStack s){var n=data(s);return n.hasUUID("Ship")?n.getUUID("Ship"):null;}
    public static String dimension(ItemStack s){return data(s).getString("Dimension");}
    public static UUID structure(BlockEntity be){return net.neoforged.fml.ModList.get().isLoaded("sable")?io.github.astelev.around_planet.compat.SableSensorVisual.structure(be):null;}
    public static java.util.List<BlockPos> targets(ItemStack s){var data=data(s);var out=new ArrayList<BlockPos>();if(data.contains("Targets",Tag.TAG_LONG_ARRAY)){var positions=data.getLongArray("Targets");for(int i=0;i<Math.min(12,positions.length);i++)out.add(BlockPos.of(positions[i]));}else{var positions=data.getList("Targets",Tag.TAG_LONG);for(int i=0;i<Math.min(12,positions.size());i++)out.add(BlockPos.of(((LongTag)positions.get(i)).getAsLong()));}return out;}

    public static boolean enabled(ItemStack s){return !data(s).contains("Enabled")||data(s).getBoolean("Enabled");}
    public static float scale(ItemStack s){return data(s).contains("Scale")?Math.clamp(data(s).getFloat("Scale"),.5f,2f):1;}
    public static int offset(ItemStack s,boolean x){return Math.clamp(data(s).getInt(x?"X":"Y"),-1000,1000);}
    public static boolean supported(BlockEntity be){return be instanceof io.github.astelev.around_planet.sensor.OrbitalSensorBlockEntity||be instanceof io.github.astelev.around_planet.maneuver.ManeuverPlannerBlockEntity||be instanceof io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;}
    /** Toggle the clicked binding. A new sensor/planner replaces the previous one of its kind. */
    public static boolean bind(ItemStack s,BlockEntity be){
        if(!helmet(s)||be==null||be.isRemoved()||!supported(be)||be.getLevel()==null)return false;
        var ship=structure(be);var dimension=be.getLevel().dimension().location().toString();
        var positions=new ArrayList<>(targets(s));
        if(!Objects.equals(ship,structure(s))||!dimension.equals(dimension(s)))positions.clear();
        if(!positions.remove(be.getBlockPos())){
            positions.removeIf(p->{var old=be.getLevel().hasChunkAt(p)?be.getLevel().getBlockEntity(p):null;return old==null||be instanceof io.github.astelev.around_planet.sensor.OrbitalSensorBlockEntity&&old instanceof io.github.astelev.around_planet.sensor.OrbitalSensorBlockEntity||be instanceof io.github.astelev.around_planet.maneuver.ManeuverPlannerBlockEntity&&old instanceof io.github.astelev.around_planet.maneuver.ManeuverPlannerBlockEntity;});
            if(positions.size()>=12)return false;positions.add(be.getBlockPos().immutable());
        }
        update(s,n->{if(ship==null)n.remove("Ship");else n.putUUID("Ship",ship);n.putString("Dimension",dimension);n.putLongArray("Targets",positions.stream().mapToLong(BlockPos::asLong).toArray());});return true;
    }
    public static boolean configure(ItemStack s,boolean enabled,float scale,int x,int y,boolean clear){if(!helmet(s)||!Float.isFinite(scale)||scale<.5f||scale>2||Math.abs((long)x)>1000||Math.abs((long)y)>1000)return false;update(s,n->{n.putBoolean("Enabled",enabled);n.putFloat("Scale",scale);n.putInt("X",x);n.putInt("Y",y);if(clear){n.remove("Targets");n.remove("Ship");n.remove("Dimension");}});return true;}
    private HelmetData(){}
}

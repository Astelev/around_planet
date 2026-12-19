package io.github.astelev.around_planet.suit;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.*;

/** Independent equipment: no Aero Engines or Create classes are loaded by registration. */
public final class SpacesuitRegistry {
    private static final DeferredRegister<ArmorMaterial> MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,"around_planet");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
    public static final DeferredHolder<ArmorMaterial,ArmorMaterial> MATERIAL=MATERIALS.register("spacesuit",()->new ArmorMaterial(
        Map.of(ArmorItem.Type.HELMET,2,ArmorItem.Type.CHESTPLATE,5,ArmorItem.Type.LEGGINGS,4,ArmorItem.Type.BOOTS,1),9,
        net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON,()->Ingredient.of(Items.IRON_INGOT),
        List.of(new ArmorMaterial.Layer(ResourceLocation.parse("around_planet:spacesuit"))),0,0));
    public static final DeferredItem<SpacesuitHelmetItem> HELMET=ITEMS.register("spacesuit_helmet",()->new SpacesuitHelmetItem(new Item.Properties().durability(330)));
    public static final DeferredItem<ArmorItem> CHEST=armor("spacesuit_chestplate",ArmorItem.Type.CHESTPLATE,480),LEGS=armor("spacesuit_leggings",ArmorItem.Type.LEGGINGS,450),BOOTS=armor("spacesuit_boots",ArmorItem.Type.BOOTS,390);
    public static final DeferredItem<OxygenCylinderItem> CYLINDER=ITEMS.register("oxygen_cylinder",()->new OxygenCylinderItem(new Item.Properties().stacksTo(1)));
    private static DeferredItem<ArmorItem> armor(String id,ArmorItem.Type type,int durability){return ITEMS.register(id,()->new ArmorItem(MATERIAL,type,new Item.Properties().durability(durability)));}
    public static void register(net.neoforged.bus.api.IEventBus bus){MATERIALS.register(bus);ITEMS.register(bus);bus.addListener(SpacesuitRegistry::creative);bus.addListener(SpacesuitRegistry::capabilities);}
    private static void capabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e){e.registerItem(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM,(stack,ctx)->new OxygenCylinderItem.Handler(stack),CYLINDER.get());}
    private static void creative(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)){e.accept(HELMET);e.accept(CHEST);e.accept(LEGS);e.accept(BOOTS);e.accept(CYLINDER);}}
    public static boolean sealed(net.minecraft.world.entity.LivingEntity e){return SpacesuitChest.allowed(e.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))&&e.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(HELMET.get())&&e.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).is(LEGS.get())&&e.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(BOOTS.get());}
    private SpacesuitRegistry(){}
}

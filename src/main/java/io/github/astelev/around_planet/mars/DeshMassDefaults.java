package io.github.astelev.around_planet.mars;

/** Adds missing material definitions only. Pondus retains all coefficients and mass accounting. */
public final class DeshMassDefaults {
 public static void register(){
  if(!io.github.astelev.around_planet.fuel.FuelMassBridge.pondus())return;
  try {
   String root="org.fractalinteractive.ci.pondus_inventory_fi.";
   var registry=Class.forName(root+"mass.MassRegistry");
   var item=Class.forName(root+"config.ItemMassEntry");
   var block=Class.forName(root+"config.BlockMassEntry");
   var getItem=registry.getMethod("getItemMass",net.minecraft.world.item.Item.class);
   var registerItem=registry.getMethod("registerItem",String.class,item);
   var itemConstructor=item.getConstructor(String.class,String.class,boolean.class);
   for(var id:java.util.List.of("desh_ingot","desh_dust","desh_block")){
    String key="around_planet:"+id;
    var value=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(key));
    if(getItem.invoke(null,value)==null)registerItem.invoke(null,key,itemConstructor.newInstance(key,id.equals("desh_block")?"3":"0.3333333333333333",true));
   }
   var value=MarsRegistry.DESH_BLOCK.get();
   var getBlock=registry.getMethod("getBlockMass",net.minecraft.world.level.block.Block.class,net.minecraft.world.level.block.state.BlockState.class);
   if(getBlock.invoke(null,value,value.defaultBlockState())==null)
    registry.getMethod("registerBlock",String.class,block).invoke(null,"around_planet:desh_block",block.getConstructor(String.class,String.class,double.class,boolean.class).newInstance("around_planet:desh_block","3",1.0,true));
  }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot register Desh Pondus defaults",e);}
 }
 private DeshMassDefaults(){}
}

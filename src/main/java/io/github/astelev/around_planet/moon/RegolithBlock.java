package io.github.astelev.around_planet.moon;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Loose lunar soil; ordinary falling-block scheduling also handles mined supports. */
public final class RegolithBlock extends FallingBlock {
  public static final MapCodec<RegolithBlock> CODEC = simpleCodec(RegolithBlock::new);

  public RegolithBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }

  @Override
  protected MapCodec<? extends FallingBlock> codec() {
    return CODEC;
  }
}

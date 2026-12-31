package io.github.astelev.around_planet.mixin;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import io.github.astelev.around_planet.solar.SolarPanelEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SolarPanelEntity.class)
public abstract class SolarPanelGogglesMixin implements IHaveGoggleInformation {
    @Override
    public boolean addToGoggleTooltip(List<Component> lines, boolean sneaking) {
        var panel=(SolarPanelEntity)(Object)this;
        lines.add(Component.translatable("around_planet.solar_panel.production",
                String.format(Locale.ROOT,"%.1f",panel.productionForDisplay())));
        return true;
    }
}

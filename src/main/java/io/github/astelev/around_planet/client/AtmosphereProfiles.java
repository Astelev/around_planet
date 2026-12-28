package io.github.astelev.around_planet.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.space.SpaceVector;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Visual profiles keyed by the celestial body's resource ID. */
@EventBusSubscriber(modid="around_planet", value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class AtmosphereProfiles {
    private static volatile Map<ResourceLocation, Profile> profiles = Map.of();

    public record Profile(double heightRatio, double opticalDensity, SpaceVector scatter, SpaceVector extinction) {
        double height(double radius, double physicalTop) {
            return heightRatio == 0 ? physicalTop : radius * heightRatio;
        }
    }

    static Profile get(String primary) {
        var id = ResourceLocation.tryParse(primary);
        return id == null ? null : profiles.get(id);
    }

    @SubscribeEvent public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimpleJsonResourceReloadListener(new Gson(), "planet_atmospheres") {
            @Override protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
                var loaded = new HashMap<ResourceLocation, Profile>();
                files.forEach((id, element) -> {
                    try {
                        var json = element.getAsJsonObject();
                        loaded.put(id, new Profile(
                                number(json.get("height_ratio"), .5), number(json.get("optical_density"), 12),
                                color(json, "scatter", 1), color(json, "extinction", 12)));
                    } catch (RuntimeException error) {
                        AroundPlanet.LOGGER.warn("Invalid atmosphere profile {}: {}", id, error.getMessage());
                    }
                });
                profiles = Map.copyOf(loaded);
            }
        });
    }

    private static SpaceVector color(JsonObject json, String key, double limit) {
        var rgb = json.getAsJsonArray(key);
        if (rgb == null || rgb.size() != 3) throw new IllegalArgumentException(key + " must contain three RGB coefficients");
        return new SpaceVector(number(rgb.get(0), limit), number(rgb.get(1), limit), number(rgb.get(2), limit));
    }

    private static double number(JsonElement element, double limit) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("Expected a numeric coefficient");
        double value = element.getAsDouble();
        if (!Double.isFinite(value) || value < 0 || value > limit)
            throw new IllegalArgumentException("Coefficient outside 0 to " + limit);
        return value;
    }

    private AtmosphereProfiles() {}
}

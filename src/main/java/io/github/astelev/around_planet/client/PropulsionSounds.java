package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.compat.VacuumSable;
import io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;
import io.github.astelev.around_planet.propulsion.PropulsionRegistry;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public final class PropulsionSounds {
    private static final Bank ROCKET = Bank.create("rocket", 40, 21, 5);
    private static final Bank TURBOPUMP = Bank.create("turbopump", 24, 28, 0);
    private static final WeakHashMap<BlockEntity, Playback> PLAYBACK = new WeakHashMap<>();

    public static void tickEngine(PropulsionBlockEntity engine) {
        float gain = switch (engine.kind()) {
            case CREATIVE, LIQUID, SOLID, THERMAL, GIMBAL -> .85f;
            case RSU -> .23f;
            case DAMPER, DISTRIBUTOR -> 0;
        };
        if (gain > 0) tick(engine, engine.firing(), ROCKET, gain);
    }

    public static void tickPump(BlockEntity pump, boolean running) {
        tick(pump, running, TURBOPUMP, .65f);
    }

    public static float ignition(PropulsionBlockEntity engine, float partialTick) {
        var state = PLAYBACK.get(engine);
        if (state == null || !state.running) return 1;
        float duration = engine.kind() == PropulsionRegistry.Kind.RSU ? 4 : 12;
        float t = Math.clamp((state.age - 1 + partialTick) / duration, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void tick(BlockEntity machine, boolean running, Bank bank, float gain) {
        var state = PLAYBACK.get(machine);
        // A newly watched machine can already be running. Join its loop without replaying ignition.
        if (state == null) {
            state = new Playback(running, bank.blendTicks());
            PLAYBACK.put(machine, state);
        }
        var mc = Minecraft.getInstance();
        var sounds = mc.getSoundManager();
        boolean changed = state.running != running;
        state.running = running;
        state.age = changed ? 1 : Math.min(state.age + 1, bank.blendTicks() + 1);
        if (changed) {
            if (state.transition != null) sounds.stop(state.transition);
            if (!running && state.loop != null) {
                sounds.stop(state.loop);
                state.loop = null;
            }
        }
        if (!running && !changed) return;
        var point = soundPosition(machine);
        boolean audible = mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(point) <= bank.range() * bank.range();
        if (changed && audible) {
            state.transition = new MachineSound(machine, point, running ? bank.start() : bank.stop(), false, gain, 0);
            sounds.play(state.transition);
        }
        if (!audible && state.loop != null) {
            sounds.stop(state.loop);
            state.loop = null;
        }
        if (running && audible && (state.loop == null || !sounds.isActive(state.loop))) {
            boolean starting = state.transition != null && sounds.isActive(state.transition);
            // Give the quiet starter its own space before the main rocket roar.
            if (starting && state.age <= bank.leadTicks()) return;
            int fade = starting ? Math.max(0, bank.blendTicks() - state.age) : 0;
            state.loop = new MachineSound(machine, point, bank.loop(), true, gain, fade);
            sounds.play(state.loop);
        }
    }

    private static Vec3 soundPosition(BlockEntity machine) {
        if (ModList.get().isLoaded("sable")) {
            var p = VacuumSable.worldPosition(machine.getLevel(), machine.getBlockPos());
            return new Vec3(p.x, p.y, p.z);
        }
        return Vec3.atCenterOf(machine.getBlockPos());
    }

    private record Bank(SoundEvent start, SoundEvent loop, SoundEvent stop, double range, int blendTicks, int leadTicks) {
        static Bank create(String name, double range, int blendTicks, int leadTicks) {
            return new Bank(event(name + "_start"), event(name + "_loop"), event(name + "_stop"), range, blendTicks, leadTicks);
        }

        private static SoundEvent event(String name) {
            return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("around_planet", name));
        }
    }

    private static final class Playback {
        private boolean running;
        private int age;
        private MachineSound loop, transition;

        Playback(boolean running, int age) {
            this.running = running;
            this.age = age;
        }
    }

    private static final class MachineSound extends AbstractTickableSoundInstance {
        private final WeakReference<BlockEntity> machine;
        private final float gain;
        private final int fadeTicks;
        private int age;

        MachineSound(BlockEntity machine, Vec3 point, SoundEvent event, boolean loop, float gain, int fadeTicks) {
            super(event, SoundSource.BLOCKS, RandomSource.create());
            this.machine = new WeakReference<>(machine);
            this.gain = gain;
            this.fadeTicks = fadeTicks;
            looping = loop;
            volume = fadeTicks > 0 ? gain * .01f : gain;
            move(point);
        }

        @Override public void tick() {
            var source = machine.get();
            if (source == null || source.isRemoved() || source.getLevel() != Minecraft.getInstance().level) {
                stop();
                return;
            }
            move(soundPosition(source));
            if (age < fadeTicks) volume = gain * (++age / (float) fadeTicks);
        }

        private void move(Vec3 point) {
            x = point.x;
            y = point.y;
            z = point.z;
        }
    }

    private PropulsionSounds() {}
}

package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.space.CelestialSystem;
import io.github.astelev.around_planet.space.SpaceEnvironment;
import io.github.astelev.around_planet.space.SpaceIllumination;
import io.github.astelev.around_planet.space.SpaceState;
import io.github.astelev.around_planet.space.SpaceTrajectory;
import io.github.astelev.around_planet.space.SpaceVector;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL20;

/** Per-frame solar light for the native and Sable shaders. */
public final class SpaceLighting {
    private static final class Frame {
        private static final Vector3f SUN_VIEW = new Vector3f(), SUN_LOCAL = new Vector3f();
        private static float strength;
    }
    public static void begin(Matrix4f view,Camera camera,float partial) {
        Frame.strength = 0;
        if (!SpaceRenderView.active()) return;
        var sample = SpaceHud.current();
        if (sample == null || !sample.active()) return;
        var sun = SpaceEnvironment.SUN_DIRECTION;
        double visible = 1;
        var system = sample.system();
        if (system != null) {
            var state = new SpaceState(new SpaceVector(sample.x(),sample.y(),sample.z()),
                    new SpaceVector(sample.vx(),sample.vy(),sample.vz()));
            if (!sample.returning())
                state = new SpaceTrajectory(sample.primary(),0,state,sample.mu()).afterSeconds(SpaceHud.age(partial));
            long tick = Minecraft.getInstance().level.getGameTime();
            var position = camera.getPosition();
            var observer = SpaceEnvironment.observer(system.global(sample.primary(),state,tick),sample.frame(),
                    new SpaceVector(position.x,position.y,position.z),sample.anchor());
            double distance = observer.length();
            if (distance <= system.sunRadius()) return;
            sun = observer.scale(-1/distance);
            double angle = Math.asin(system.sunRadius()/distance);
            for (var id : CelestialSystem.bodyIds()) {
                if (id.equals(CelestialSystem.SUN_ID)) continue;
                var body = CelestialSystem.primary(id);
                var toBody = system.origin(body,tick).position().subtract(observer);
                visible = Math.min(visible,SpaceIllumination.visibility(toBody,system.radius(body),sun,distance,angle));
            }
        }
        var local = sample.frame().toLocal(sun);
        Frame.SUN_LOCAL.set((float)local.x(),(float)local.y(),(float)local.z());
        Frame.SUN_VIEW.set(Frame.SUN_LOCAL);
        view.transformDirection(Frame.SUN_VIEW).normalize();
        Frame.strength = 1+(float)visible;
    }

    public static void end() {
        Frame.strength = 0;
    }

    static void upload(int uniform) {
        if (uniform >= 0) GL20.glUniform4f(uniform,Frame.SUN_VIEW.x,Frame.SUN_VIEW.y,Frame.SUN_VIEW.z,Frame.strength);
    }

    public static void uploadFlywheel(int uniform) {
        if (uniform >= 0) GL20.glUniform4f(uniform,Frame.SUN_LOCAL.x,Frame.SUN_LOCAL.y,Frame.SUN_LOCAL.z,Frame.strength);
    }

    private SpaceLighting() {}
}

package io.github.astelev.around_planet.client;

import java.util.regex.Pattern;

/** Put the same solar term into the native block, entity, and Flywheel shader paths. */
public final class SolarShaderSource {
    private static final Pattern MAIN = Pattern.compile("void\\s+main\\s*\\(\\s*(?:void)?\\s*\\)");
    private static final Pattern TERRAIN = Pattern.compile(
            "vertexColor\\s*=\\s*\\(?\\s*Color\\s*\\*\\s*(minecraft_sample_lightmap\\s*\\(\\s*Sampler2\\s*,\\s*UV2\\s*\\))\\s*\\)?\\s*;");
    private static final Pattern DIFFUSE = Pattern.compile(
            "vertexColor\\s*=\\s*(minecraft_mix_light\\s*\\(\\s*Light0_Direction\\s*,\\s*Light1_Direction\\s*,\\s*Normal\\s*,\\s*Color\\s*\\))\\s*;");
    private static final Pattern ENTITY_LIGHTMAP = Pattern.compile(
            "lightMapColor\\s*=\\s*(texelFetch\\s*\\(\\s*Sampler2\\s*,\\s*UV2\\s*/\\s*16\\s*,\\s*0\\s*\\))\\s*;");
    private static final String SHADER = """
            uniform vec4 apSunView;
            vec4 apSunLight(vec4 localLight, vec3 normal) {
                if (apSunView.w < 1.0) return localLight;
                float normalLength = length(normal);
                if (normalLength < 0.0001) return localLight;
                float incidence = max(0.0, dot(normal/normalLength, apSunView.xyz));
                float sunlight = incidence*(apSunView.w-1.0)*0.96;
                return vec4(max(localLight.rgb, vec3(sunlight)), localLight.a);
            }
            """;

    static String patch(String source) {
        if (!source.contains("Normal") || !source.contains("ModelViewMat") || source.contains("apSunLight")) return source;
        var terrain = TERRAIN.matcher(source);
        if (terrain.find()) {
            source = terrain.replaceFirst("vertexColor = Color * apSunLight($1, mat3(ModelViewMat) * Normal);");
        } else {
            var diffuse = DIFFUSE.matcher(source);
            var lightmap = ENTITY_LIGHTMAP.matcher(source);
            if (!diffuse.find() || !lightmap.find()) return source;
            source = diffuse.replaceFirst("vertexColor = apSunView.w >= 1.0 ? Color : $1;");
            source = ENTITY_LIGHTMAP.matcher(source).replaceFirst("lightMapColor = apSunLight($1, mat3(ModelViewMat) * Normal);");
        }
        return MAIN.matcher(source).replaceFirst(SHADER+"\nvoid main()");
    }

    public static String patchFlywheel(String source) {
        String diffuse = "float diffuseFactor = _flw_diffuseFactor();";
        String light = "color *= lightColor;";
        if (!source.contains(diffuse) || !source.contains(light)) return source;
        return source.replace("void _flw_main()",SHADER+"\nvoid _flw_main()")
                .replace(diffuse,"float diffuseFactor = apSunView.w >= 1.0 && flw_material.useLight ? 1.0 : _flw_diffuseFactor();")
                .replace(light,"""
                        if (flw_material.cardinalLightingMode != 0u) {
                            lightColor = apSunLight(lightColor, flw_vertexNormal);
                        }
                        color *= lightColor;
                        """);
    }

    private SolarShaderSource() {}
}

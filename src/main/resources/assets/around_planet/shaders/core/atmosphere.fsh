#version 150
in vec3 rayDirection;
uniform vec3 Observer;
uniform vec3 SunDirection;
uniform vec3 SunViewDirection;
uniform float SunDiskCos;
uniform float OuterRadius;
uniform float OpticalDensity;
uniform vec3 ScatterColor;
uniform vec3 Extinction;
out vec4 fragColor;

// Squared perpendicular distance avoids cancellation for distant planets.
float missSquared(vec3 origin, vec3 ray) {
    vec3 miss = cross(origin, ray);
    return dot(miss, miss);
}

float density(vec3 point, float thickness) {
    float h = clamp((length(point)-1.0)/thickness, 0.0, 1.0);
    return exp(-4.0*h)*(1.0-smoothstep(0.0,1.0,h));
}

vec3 sunTransmission(vec3 point, float thickness) {
    float b = dot(point, SunDirection);
    float miss = missSquared(point, SunDirection);
    if (b < 0.0 && miss < 1.0) return vec3(0.0);
    float stepSize = (-b+sqrt(max(0.0, OuterRadius*OuterRadius-miss)))*0.25;
    float depth = 0.0;
    for (int i=0; i<4; i++) {
        depth += density(point+SunDirection*((float(i)+0.5)*stepSize), thickness);
    }
    return exp(-Extinction*OpticalDensity*depth*stepSize/thickness);
}

void main() {
    vec3 ray = normalize(rayDirection);
    float b = dot(Observer, ray);
    float miss = missSquared(Observer, ray);
    float airDisc = OuterRadius*OuterRadius-miss;
    if (airDisc <= 0.0) discard;
    float halfChord = sqrt(airDisc);
    float nearAir = max(0.0, -b-halfChord);
    float farAir = -b+halfChord;
    float ground = miss < 1.0 ? -b-sqrt(1.0-miss) : -1.0;
    bool hitsGround = ground > 0.0 && ground < farAir;
    if (hitsGround) farAir = ground;
    if (farAir <= nearAir) discard;

    float thickness = max(OuterRadius-1.0, 0.00001);
    float stepSize = (farAir-nearAir)/8.0;
    float opticalDepth = 0.0;
    vec3 scattered = vec3(0.0);
    float cosine = dot(ray, SunDirection);
    float phase = 0.75+0.25*cosine*cosine;
    for (int i=0; i<8; i++) {
        vec3 point = Observer+ray*(nearAir+(float(i)+0.5)*stepSize);
        float weight = density(point, thickness)*stepSize*OpticalDensity/thickness;
        vec3 viewTransmission = exp(-Extinction*(opticalDepth+weight*0.5));
        vec3 directSun = sunTransmission(point, thickness);
        scattered += weight*viewTransmission*ScatterColor*(0.025+phase*directSun);
        opticalDepth += weight;
    }

    vec3 transmission = exp(-Extinction*opticalDepth);
    float alpha = 1.0-exp(-opticalDepth);
    if (alpha < 0.001) discard;
    if (!hitsGround && dot(ray, SunViewDirection) >= SunDiskCos) {
        // The fixed-color solar disk was drawn behind the shell. Apply wavelength-dependent loss.
        fragColor = vec4(vec3(1.0, 0.957, 0.816)*transmission+scattered, 1.0);
    } else {
        fragColor = vec4(scattered/max(alpha,0.001),alpha);
    }
}

shader_type canvas_item;
render_mode blend_mix;

// WebGL2 / OpenGL3-safe Prism Sheen iridescent foil overlay (OMEN-CARD-VARIANTS-001).
// Muted Dark Low Fantasy jewel dispersion with Reduced-Motion static sheen fallback.

uniform float reduced_motion : hint_range(0.0, 1.0) = 0.0;
uniform float intensity : hint_range(0.0, 1.5) = 1.0;
uniform float border_only : hint_range(0.0, 1.0) = 0.0;
uniform float time_override = -1.0;

vec3 prism_palette(float h) {
	// Jewel-toned cyan -> amethyst -> burnished gold -> seafoam cycle.
	vec3 a = vec3(0.54, 0.58, 0.68);
	vec3 b = vec3(0.36, 0.34, 0.38);
	vec3 c = vec3(1.0, 1.0, 1.0);
	vec3 d = vec3(0.08, 0.36, 0.68);
	return clamp(a + b * cos(6.2831853 * (c * h + d)), 0.0, 1.0);
}

void fragment() {
	vec2 uv = UV;
	float t = time_override >= 0.0 ? time_override : TIME;
	float phase = reduced_motion > 0.5 ? 0.36 : t * 0.26;

	// Diagonal refractive dispersion wave.
	float diag = uv.x * 0.78 + uv.y * 0.58;
	float wave = diag * 1.45 + 0.08 * sin(uv.y * 12.0 - phase * 3.14159);
	vec3 irid = prism_palette(wave - phase * 0.45);

	// Travelling prismatic highlight ribbon + subtle micro-facet sparkle grid.
	float sweep_center = reduced_motion > 0.5 ? 0.52 : fract(phase * 0.75) * 2.0 - 0.45;
	float ribbon = exp(-pow((diag - sweep_center) * 4.8, 2.0));
	float counter_ribbon = exp(-pow((diag - (1.15 - sweep_center * 0.6)) * 7.0, 2.0)) * 0.42;

	vec2 cell = fract(uv * vec2(26.0, 36.0)) - 0.5;
	float facet = smoothstep(0.34, 0.04, length(cell));
	float sparkle_wave = 0.5 + 0.5 * sin(dot(floor(uv * vec2(26.0, 36.0)), vec2(12.9898, 78.233)) + phase * 4.0);
	float sparkle = facet * pow(sparkle_wave, 4.0) * (reduced_motion > 0.5 ? 0.28 : 0.55);

	float edge_dist = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
	float rim = 1.0 - smoothstep(0.012, 0.038, edge_dist);
	float rim_accent = rim * (0.62 + 0.48 * ribbon);

	vec3 final_col = mix(irid, vec3(0.96, 0.98, 1.0), clamp(ribbon * 0.45 + sparkle * 0.65, 0.0, 1.0));

	if (border_only > 0.5) {
		float a = clamp(rim_accent * 0.76 * intensity, 0.0, 0.88);
		COLOR = vec4(final_col, a);
	} else {
		float alpha = (0.12 + (ribbon + counter_ribbon) * 0.28 + sparkle * 0.22 + rim_accent * 0.22) * intensity;
		COLOR = vec4(final_col, clamp(alpha, 0.0, 0.56));
	}
}

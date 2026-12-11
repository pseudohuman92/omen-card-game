shader_type canvas_item;
render_mode blend_mix;

// WebGL2 / OpenGL3-safe Brushed Metal collector foil overlay (OMEN-CARD-VARIANTS-001).
// Respects reduced_motion >= 0.5 by locking to a static machined metallic catchlight.

uniform float reduced_motion : hint_range(0.0, 1.0) = 0.0;
uniform float intensity : hint_range(0.0, 1.5) = 1.0;
uniform float border_only : hint_range(0.0, 1.0) = 0.0;
uniform float time_override = -1.0;

float hash12(vec2 p) {
	vec3 p3 = fract(vec3(p.xyx) * 0.1031);
	p3 += dot(p3, p3.yzx + 33.33);
	return fract((p3.x + p3.y) * p3.z);
}

void fragment() {
	vec2 uv = UV;
	float t = time_override >= 0.0 ? time_override : TIME;
	float anim_phase = reduced_motion > 0.5 ? 0.42 : fract(t * 0.22);

	// Fine anisotropic brushed steel grain running diagonally.
	vec2 grain_coord = vec2(floor(uv.y * 220.0 + uv.x * 48.0), floor(uv.x * 16.0));
	float brush = hash12(grain_coord) * 0.65 + 0.35;
	float fine_lines = 0.5 + 0.5 * sin((uv.y * 190.0 + uv.x * 42.0) * 6.2831853);
	float brushed_tex = mix(brush, fine_lines, 0.35);

	// Primary and secondary metallic sweep bands.
	float diag = uv.x * 0.72 + uv.y * 0.52;
	float sweep_pos = anim_phase * 2.1 - 0.55;
	float primary_band = exp(-pow((diag - sweep_pos) * 5.8, 2.0));
	float secondary_band = exp(-pow((diag - (sweep_pos - 0.28)) * 11.5, 2.0)) * 0.55;
	float static_sheen = exp(-pow((diag - 0.58) * 3.0, 2.0)) * 0.45;
	float sheen = (primary_band + secondary_band) * (1.0 - reduced_motion * 0.45) + static_sheen;

	// Machined steel beveled perimeter frame.
	float edge_dist = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
	float outer_rim = 1.0 - smoothstep(0.012, 0.036, edge_dist);
	float inner_bevel = smoothstep(0.022, 0.030, edge_dist) * (1.0 - smoothstep(0.030, 0.044, edge_dist));
	float rim_gleam = (outer_rim * 0.85 + inner_bevel * 0.65) * (0.65 + 0.55 * primary_band);

	vec3 steel_dark = vec3(0.56, 0.64, 0.72);
	vec3 steel_bright = vec3(0.89, 0.94, 0.98);
	vec3 metal_col = mix(steel_dark, steel_bright, clamp(brushed_tex * 0.55 + sheen * 0.75, 0.0, 1.0));

	if (border_only > 0.5) {
		float a = clamp(rim_gleam * 0.72 * intensity, 0.0, 0.85);
		COLOR = vec4(mix(steel_dark, steel_bright, 0.75 + 0.25 * brushed_tex), a);
	} else {
		float surface_alpha = (0.10 * brushed_tex + sheen * (0.28 + 0.14 * brushed_tex)) * intensity;
		float total_alpha = clamp(surface_alpha + rim_gleam * 0.30 * intensity, 0.0, 0.58);
		COLOR = vec4(metal_col, total_alpha);
	}
}

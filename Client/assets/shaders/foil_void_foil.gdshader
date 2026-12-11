shader_type canvas_item;
render_mode blend_mix;

// WebGL2 / OpenGL3-safe Void Foil abyssal collector overlay (OMEN-CARD-VARIANTS-001).
// Deep obsidian-amethyst luster + spectral violet-cyan rift shimmer + Reduced-Motion fallback.

uniform float reduced_motion : hint_range(0.0, 1.0) = 0.0;
uniform float intensity : hint_range(0.0, 1.5) = 1.0;
uniform float border_only : hint_range(0.0, 1.0) = 0.0;
uniform float time_override = -1.0;

void fragment() {
	vec2 uv = UV;
	float t = time_override >= 0.0 ? time_override : TIME;
	float phase = reduced_motion > 0.5 ? 0.55 : t * 0.32;

	// Layered smooth spectral waves (no texture fetches; 100% deterministic WebGL2).
	vec2 centered = uv - vec2(0.5, 0.5);
	float radial = length(centered);
	float w1 = sin(uv.x * 11.0 + uv.y * 8.0 - phase * 2.1);
	float w2 = cos(uv.x * 7.0 - uv.y * 13.0 + phase * 1.6);
	float w3 = sin((uv.x * 0.8 + uv.y * 0.6) * 16.0 - phase * 2.8 + w1 * 0.6);
	float veil = clamp(0.5 + 0.5 * (w1 * 0.45 + w2 * 0.35 + w3 * 0.20), 0.0, 1.0);

	// Spectral rift catchlight ribbon.
	float diag = uv.x * 0.72 + uv.y * 0.56 + 0.05 * w2;
	float rift_pos = reduced_motion > 0.5 ? 0.54 : fract(phase * 0.42) * 2.0 - 0.45;
	float rift = exp(-pow((diag - rift_pos) * 5.2, 2.0));

	// Dark abyssal vignette + luminous violet-cyan sigil rim.
	float edge_dist = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
	float outer_rim = 1.0 - smoothstep(0.012, 0.042, edge_dist);
	float inner_sigil = smoothstep(0.024, 0.032, edge_dist) * (1.0 - smoothstep(0.032, 0.048, edge_dist));
	float rim_energy = outer_rim * 0.85 + inner_sigil * (0.65 + 0.35 * veil);

	vec3 void_obsidian = vec3(0.11, 0.06, 0.20);
	vec3 void_amethyst = vec3(0.58, 0.31, 0.88);
	vec3 void_cyan = vec3(0.38, 0.82, 0.94);

	vec3 col = mix(void_obsidian, void_amethyst, smoothstep(0.28, 0.82, veil));
	col = mix(col, void_cyan, clamp(rift * 0.68 + inner_sigil * 0.35, 0.0, 1.0));

	if (border_only > 0.5) {
		float a = clamp(rim_energy * (0.72 + 0.24 * rift) * intensity, 0.0, 0.92);
		vec3 rim_col = mix(void_amethyst, void_cyan, clamp(0.35 + 0.45 * veil + 0.35 * rift, 0.0, 1.0));
		COLOR = vec4(rim_col, a);
	} else {
		float vignette = smoothstep(0.26, 0.78, radial) * 0.18;
		float alpha = (0.11 + vignette + rift * 0.30 + veil * 0.12 + rim_energy * 0.22) * intensity;
		COLOR = vec4(col, clamp(alpha, 0.0, 0.60));
	}
}

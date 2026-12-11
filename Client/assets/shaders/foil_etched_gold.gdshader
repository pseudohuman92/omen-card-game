shader_type canvas_item;
render_mode blend_mix;

// WebGL2 / OpenGL3-safe Etched Gold collector foil overlay (OMEN-CARD-VARIANTS-001).
// Burnished antique gold sheen + fine geometric filigree border etching + Reduced-Motion fallback.

uniform float reduced_motion : hint_range(0.0, 1.0) = 0.0;
uniform float intensity : hint_range(0.0, 1.5) = 1.0;
uniform float border_only : hint_range(0.0, 1.0) = 0.0;
uniform float time_override = -1.0;

void fragment() {
	vec2 uv = UV;
	float t = time_override >= 0.0 ? time_override : TIME;
	float phase = reduced_motion > 0.5 ? 0.46 : fract(t * 0.19);

	// Diagonal antique gold specular wash.
	float diag = uv.x * 0.68 + uv.y * 0.62;
	float sweep = phase * 2.1 - 0.55;
	float glint = exp(-pow((diag - sweep) * 5.2, 2.0));
	float warm_wash = exp(-pow((diag - 0.64) * 2.6, 2.0)) * 0.40;

	// Fine geometric gold-etched border & filigree corner tracery.
	float dx = min(uv.x, 1.0 - uv.x);
	float dy = min(uv.y, 1.0 - uv.y);
	float edge_dist = min(dx, dy);
	float outer_line = 1.0 - smoothstep(0.010, 0.024, edge_dist);
	float inner_line = smoothstep(0.028, 0.034, edge_dist) * (1.0 - smoothstep(0.034, 0.044, edge_dist));
	float corner_mask = (1.0 - smoothstep(0.04, 0.14, dx)) * (1.0 - smoothstep(0.04, 0.14, dy));
	float diamond = abs(sin((uv.x + uv.y) * 44.0) * sin((uv.x - uv.y) * 44.0));
	float filigree = (outer_line * 0.95 + inner_line * 0.85 + corner_mask * smoothstep(0.45, 0.85, diamond) * 0.90);

	// Subtle etched diagonal cross-hatch shimmer inside artwork.
	float micro_etch = smoothstep(0.72, 0.98, abs(sin((uv.x * 42.0 - uv.y * 58.0) * 3.14159)));

	vec3 antique_gold = vec3(0.78, 0.60, 0.24);
	vec3 burnished_gold = vec3(0.96, 0.84, 0.48);
	vec3 specular_gold = vec3(1.0, 0.95, 0.78);

	float highlight = clamp(glint * (1.0 - reduced_motion * 0.35) + warm_wash, 0.0, 1.0);
	vec3 gold_col = mix(antique_gold, burnished_gold, clamp(0.42 + highlight * 0.58, 0.0, 1.0));
	gold_col = mix(gold_col, specular_gold, clamp(glint * 0.65 + inner_line * 0.35, 0.0, 1.0));

	if (border_only > 0.5) {
		float a = clamp(filigree * (0.68 + 0.30 * highlight) * intensity, 0.0, 0.92);
		COLOR = vec4(gold_col, a);
	} else {
		float surface = (0.09 + highlight * 0.26 + micro_etch * glint * 0.12 + filigree * 0.34) * intensity;
		COLOR = vec4(gold_col, clamp(surface, 0.0, 0.58));
	}
}

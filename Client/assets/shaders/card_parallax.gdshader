shader_type canvas_item;
render_mode blend_mix;

// WebGL2 / OpenGL3-safe 3D Parallax Depth shader for card artwork (OMEN-TEXTLESS-VARIANTS-001).
// Applies subtle perspective foreshortening, depth-layered parallax UV shift, recessed edge
// bevel, and directional specular catchlight. Stacks cleanly with all 4 foil overlay shaders
// and respects Reduced Motion with a crisp static depth sheen.

uniform vec2 tilt = vec2(0.0, 0.0);
uniform float reduced_motion : hint_range(0.0, 1.0) = 0.0;
uniform float depth_strength : hint_range(0.0, 1.0) = 0.68;
uniform float specular_intensity : hint_range(0.0, 1.5) = 0.78;
uniform float time_override = -1.0;

void fragment() {
	vec2 uv = UV;
	vec2 active_tilt = reduced_motion > 0.5 ? vec2(0.0, 0.0) : clamp(tilt, vec2(-1.0), vec2(1.0));

	// Center-relative coordinates for perspective tilt and recessed parallax window.
	vec2 centered = uv - vec2(0.5);

	// Slight inward zoom (5%) creates a clean parallax margin so shifted edges never clip.
	float zoom = 1.0 - 0.055 * depth_strength;
	vec2 warped = centered * zoom;

	// Subtle 3D trapezoid foreshortening along both axes driven by tilt.
	float persp_x = 1.0 + active_tilt.x * centered.x * 0.14 * depth_strength;
	float persp_y = 1.0 + active_tilt.y * centered.y * 0.14 * depth_strength;
	warped.x *= persp_y;
	warped.y *= persp_x;

	// Depth-layer artwork shift opposite the tilt vector for tangible recessed-window depth.
	vec2 parallax_offset = -active_tilt * 0.032 * depth_strength;
	vec2 sample_uv = clamp(warped + vec2(0.5) + parallax_offset, vec2(0.002), vec2(0.998));

	vec4 base_tex = texture(TEXTURE, sample_uv);

	// Subtle secondary depth layer parallax accent (inner highlight halo around focal center).
	vec2 rim_uv = clamp(centered * (zoom * 0.985) + vec2(0.5) + parallax_offset * 1.45, vec2(0.002), vec2(0.998));
	vec4 depth_sample = texture(TEXTURE, rim_uv);
	float luma = dot(depth_sample.rgb, vec3(0.299, 0.587, 0.114));

	// Directional specular glass/depth sheen driven by tilt (or static catchlight in Reduced Motion).
	vec2 light_pos = reduced_motion > 0.5
		? vec2(0.32, 0.24)
		: vec2(0.5 - active_tilt.x * 0.42, 0.5 - active_tilt.y * 0.42);
	float dist_light = length((uv - light_pos) * vec2(1.0, 1.28));
	float catchlight = exp(-dist_light * dist_light * 5.2);

	// Diagonal glass reflection ribbon that glides with tilt.
	float tilt_phase = reduced_motion > 0.5 ? 0.42 : (0.5 + active_tilt.x * 0.38 + active_tilt.y * 0.24);
	float diag = uv.x * 0.72 + uv.y * 0.58;
	float ribbon = exp(-pow((diag - tilt_phase * 1.35) * 6.0, 2.0));

	// Recessed inner bevel rim lighting so the artwork pops with physical card thickness.
	float dx = min(uv.x, 1.0 - uv.x);
	float dy = min(uv.y, 1.0 - uv.y);
	float edge = min(dx, dy);
	float inner_bevel = 1.0 - smoothstep(0.012, 0.055, edge);
	float bevel_dir = clamp(
		(0.5 - uv.x) * (reduced_motion > 0.5 ? 0.5 : active_tilt.x)
		+ (0.5 - uv.y) * (reduced_motion > 0.5 ? 0.5 : active_tilt.y)
		+ 0.45,
		0.0, 1.0
	);

	vec3 cool_specular = vec3(0.82, 0.93, 1.0);
	vec3 warm_specular = vec3(1.0, 0.94, 0.80);
	vec3 sheen_col = mix(cool_specular, warm_specular, clamp(uv.x * 0.5 + 0.25, 0.0, 1.0));

	float sheen_amt = (catchlight * 0.18 + ribbon * 0.14) * specular_intensity * (0.65 + luma * 0.55);
	float bevel_amt = inner_bevel * (0.14 + bevel_dir * 0.22) * specular_intensity;
	float vignette = smoothstep(0.88, 0.28, length(centered));

	vec3 final_rgb = base_tex.rgb * (0.94 + 0.08 * vignette);
	final_rgb += sheen_col * sheen_amt;
	final_rgb += mix(vec3(0.55, 0.78, 0.96), vec3(0.95, 0.84, 0.56), bevel_dir) * bevel_amt;

	COLOR = vec4(clamp(final_rgb, vec3(0.0), vec3(1.0)), base_tex.a) * COLOR;
}

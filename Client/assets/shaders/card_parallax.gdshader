shader_type canvas_item;
render_mode blend_mix;

// WebGL2 / OpenGL3-safe Pop-Out 3D Parallax shader for card artwork (OMEN-CLIENT-POLISH-002).
// Eliminates recessed trapezoid distortion: foreground focal subjects shift OUTWARD toward
// the viewer with a crisp depth-separation drop shadow, subtle specular rim highlight, and
// clean overscan/UV clamping. Stacks cleanly with all 4 foil overlay shaders and honors
// Reduced Motion with a crisp static depth sheen.

uniform vec2 tilt = vec2(0.0, 0.0);
uniform float reduced_motion : hint_range(0.0, 1.0) = 0.0;
uniform float depth_strength : hint_range(0.0, 1.0) = 0.72;
uniform float specular_intensity : hint_range(0.0, 1.5) = 0.75;
uniform float time_override = -1.0;

float focal_weight(vec2 uv) {
	// Portrait/card focal subject lives in the upper-center ellipse (0.5, 0.44).
	vec2 d = (uv - vec2(0.50, 0.44)) * vec2(1.42, 1.18);
	float radial = 1.0 - smoothstep(0.24, 0.72, length(d));
	// Taper cleanly near the outer frame so perimeter pixels never shear.
	float edge_x = smoothstep(0.03, 0.14, min(uv.x, 1.0 - uv.x));
	float edge_y = smoothstep(0.03, 0.14, min(uv.y, 1.0 - uv.y));
	return radial * edge_x * edge_y;
}

void fragment() {
	vec2 uv = UV;
	vec2 active_tilt = reduced_motion > 0.5 ? vec2(0.0, 0.0) : clamp(tilt, vec2(-1.0), vec2(1.0));
	vec2 centered = uv - vec2(0.5);

	// Clean planar overscan (zero trapezoid distortion) so positive/negative shifts never clip.
	float overscan = 1.0 - 0.065 * depth_strength;
	vec2 base_uv = centered * overscan + vec2(0.5);

	// Background layer drifts subtly opposite the tilt; foreground pops OUTWARD toward viewer.
	vec2 bg_uv = clamp(base_uv - active_tilt * 0.016 * depth_strength, vec2(0.004), vec2(0.996));
	vec2 fg_uv = clamp(base_uv + active_tilt * 0.034 * depth_strength, vec2(0.004), vec2(0.996));

	vec4 bg_tex = texture(TEXTURE, bg_uv);
	vec4 fg_tex = texture(TEXTURE, fg_uv);

	// Estimate foreground subject prominence from focal ellipse + local contrast/detail.
	float fg_luma = dot(fg_tex.rgb, vec3(0.299, 0.587, 0.114));
	float bg_luma = dot(bg_tex.rgb, vec3(0.299, 0.587, 0.114));
	float region = focal_weight(uv);
	float detail_boost = smoothstep(0.08, 0.55, fg_luma + abs(fg_luma - bg_luma) * 1.4);
	float fg_mask = clamp(region * (0.68 + 0.32 * detail_boost), 0.0, 1.0);

	// Depth-separation drop shadow cast slightly behind the popped-out foreground subject.
	vec2 shadow_shift = -active_tilt * 0.022 * depth_strength + vec2(0.0, 0.014);
	float shadow_region = focal_weight(uv - shadow_shift);
	float drop_shadow = clamp(shadow_region - fg_mask * 0.85, 0.0, 1.0) * (0.28 + 0.18 * length(active_tilt)) * depth_strength;

	vec3 bg_shaded = bg_tex.rgb * (1.0 - drop_shadow);
	vec3 composed_rgb = mix(bg_shaded, fg_tex.rgb, fg_mask);
	float composed_a = max(bg_tex.a, fg_tex.a);

	// Subtle directional specular rim light on the foreground leading edge + grazing sheen.
	vec2 rim_dir = reduced_motion > 0.5 ? vec2(-0.5, -0.5) : active_tilt;
	float rim_grad = clamp(focal_weight(uv + rim_dir * 0.025) - fg_mask, 0.0, 1.0);
	float rim_light = rim_grad * (0.45 + 0.35 * fg_luma) * specular_intensity;

	vec2 light_pos = reduced_motion > 0.5
		? vec2(0.36, 0.26)
		: vec2(0.50 + active_tilt.x * 0.38, 0.46 + active_tilt.y * 0.38);
	float dist_light = length((uv - light_pos) * vec2(1.0, 1.25));
	float catchlight = exp(-dist_light * dist_light * 5.6) * (0.14 * specular_intensity) * (0.55 + 0.45 * fg_mask);

	vec3 rim_col = mix(vec3(0.78, 0.93, 1.0), vec3(1.0, 0.92, 0.76), clamp(uv.x * 0.6 + 0.2, 0.0, 1.0));
	vec3 final_rgb = composed_rgb + rim_col * (rim_light + catchlight);

	COLOR = vec4(clamp(final_rgb, vec3(0.0), vec3(1.0)), composed_a) * COLOR;
}

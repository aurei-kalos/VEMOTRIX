package com.aureiq.vemotrix.graphics

import android.opengl.GLES30

object ShaderAndEffectEngine {

    // Standard Vertex Shader for 60fps Video, PiP Layers & Transitions
    const val VERTEX_SHADER_GLSL = """
        #version 300 es
        layout(location = 0) in vec4 aPosition;
        layout(location = 1) in vec2 aTexCoord;
        uniform mat4 uTransformMatrix;
        out vec2 vTexCoord;
        void main() {
            gl_Position = uTransformMatrix * aPosition;
            vTexCoord = aTexCoord;
        }
    """

    // Master Multi-Effect Fragment Shader:
    // Supports LUT Warmth/Contrast, Chromatic Aberration, VHS Scanlines,
    // Beat Pulse Zoom, Neon Edge Glow & Live X-Ray Split Comparison!
    const val MASTER_EFFECT_FRAGMENT_GLSL = """
        #version 300 es
        precision mediump float;

        in vec2 vTexCoord;
        out vec4 fragColor;

        uniform sampler2D uTexture;
        uniform float uTime;
        uniform float uBeatPulse;
        uniform float uWarmth;
        uniform float uContrast;
        uniform float uRgbShift;
        uniform float uScanlineIntensity;
        uniform float uNeonEdgeIntensity;
        uniform float uXraySplitX; // 0.0 = full edited, 0.0..1.0 = draggable Raw vs Edited divider

        void main() {
            // 1. Live Dual-Layer X-Ray Split Preview (Left = Raw Original, Right = Edited)
            if (uXraySplitX > 0.001 && vTexCoord.x < uXraySplitX) {
                fragColor = texture(uTexture, vTexCoord);
                // Draw glowing neon divider line right at uXraySplitX
                if (abs(vTexCoord.x - uXraySplitX) < 0.004) {
                    fragColor = vec4(1.0, 0.16, 0.52, 1.0); // Neon Magenta #FF2A85
                }
                return;
            }

            // 2. Beat-Reactive Micro Zoom Pulse
            vec2 center = vec2(0.5, 0.5);
            vec2 uv = center + (vTexCoord - center) * (1.0 - (uBeatPulse * 0.04));
            uv = clamp(uv, 0.0, 1.0);

            // 3. Chromatic Aberration (RGB Split)
            float shift = uRgbShift * (0.015 + uBeatPulse * 0.01);
            float r = texture(uTexture, clamp(uv + vec2(shift, 0.0), 0.0, 1.0)).r;
            float g = texture(uTexture, uv).g;
            float b = texture(uTexture, clamp(uv - vec2(shift, 0.0), 0.0, 1.0)).b;
            float a = texture(uTexture, uv).a;
            vec3 color = vec3(r, g, b);

            // 4. Procedural Color Grading (Warmth + Contrast)
            color.r += uWarmth * 0.12;
            color.b -= uWarmth * 0.12;
            color = (color - 0.5) * max(uContrast, 0.2) + 0.5;

            // 5. VHS / Retro CRT Scanlines
            if (uScanlineIntensity > 0.01) {
                float scan = sin(uv.y * 800.0 + uTime * 12.0) * 0.08 * uScanlineIntensity;
                color -= scan;
            }

            // 6. Neon Magenta-Violet Edge Rim Boost
            if (uNeonEdgeIntensity > 0.01) {
                float luma = dot(color, vec3(0.299, 0.587, 0.114));
                vec3 neonTint = mix(vec3(0.61, 0.30, 0.87), vec3(1.0, 0.16, 0.52), uv.y);
                color = mix(color, color + neonTint * luma, uNeonEdgeIntensity * 0.5);
            }

            fragColor = vec4(clamp(color, 0.0, 1.0), a);
        }
    """

    fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        return shader
    }

    fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertexShader)
        GLES30.glAttachShader(program, fragmentShader)
        GLES30.glLinkProgram(program)
        return program
    }
}

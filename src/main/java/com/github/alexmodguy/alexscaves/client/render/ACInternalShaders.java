package com.github.alexmodguy.alexscaves.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.util.Set;

/** Immutable native shader declarations; the game owns compilation and resource reloads. */
public final class ACInternalShaders {
    private ACInternalShaders() {}
    public static final Identifier IRRADIATED_POST = id("shaders/post/irradiated.json");
    public static final Identifier HOLOGRAM_POST = id("shaders/post/hologram.json");
    public static final Identifier PURPLE_WITCH_POST = id("shaders/post/purple_witch.json");
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("alexscaves", path); }

    public enum Program {
        GEL("ferrouslime_gel", DefaultVertexFormat.ENTITY, true, true, true, "Sampler0", "Sampler1", "Sampler2"),
        HOLOGRAM("hologram", DefaultVertexFormat.POSITION_COLOR, false, false, false),
        IRRADIATED("irradiated", DefaultVertexFormat.ENTITY, false, false, true, "Sampler0"),
        BLUE_IRRADIATED("blue_irradiated", DefaultVertexFormat.ENTITY, false, false, true, "Sampler0"),
        BUBBLED("bubbled", DefaultVertexFormat.ENTITY, true, true, true, "Sampler0", "Sampler1", "Sampler2"),
        SEPIA("sepia", DefaultVertexFormat.ENTITY, true, false, false, "Sampler0", "Sampler1", "Sampler2"),
        RED_GHOST("red_ghost", DefaultVertexFormat.ENTITY, true, false, false, "Sampler0", "Sampler1", "Sampler2"),
        PURPLE_WITCH("purple_witch", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, false, false, true, "Sampler0");

        private final RenderPipeline.Snippet snippet;
        private final Set<String> samplers;
        Program(String name, VertexFormat format, boolean fog, boolean lighting, boolean time, String... samplers) {
            var base = lighting ? RenderPipelines.MATRICES_FOG_LIGHT_DIR_SNIPPET
                    : fog ? RenderPipelines.MATRICES_FOG_SNIPPET : RenderPipelines.MATRICES_PROJECTION_SNIPPET;
            var builder = (time ? RenderPipeline.builder(base, RenderPipelines.GLOBALS_SNIPPET) : RenderPipeline.builder(base))
                    .withVertexShader(id("core/rendertype_" + name)).withFragmentShader(id("core/rendertype_" + name))
                    .withVertexFormat(format, VertexFormat.Mode.QUADS);
            for (String sampler : samplers) builder.withSampler(sampler);
            this.snippet = builder.buildSnippet();
            this.samplers = Set.of(samplers);
        }
        public RenderPipeline.Snippet snippet() { return snippet; }
        public Set<String> samplers() { return samplers; }
    }

    public static Program getRenderTypeFerrouslimeGelShader() { return Program.GEL; }
    public static Program getRenderTypeHologramShader() { return Program.HOLOGRAM; }
    public static Program getRenderTypeIrradiatedShader() { return Program.IRRADIATED; }
    public static Program getRenderTypeBlueIrradiatedShader() { return Program.BLUE_IRRADIATED; }
    public static Program getRenderTypeBubbledShader() { return Program.BUBBLED; }
    public static Program getRenderTypeSepiaShader() { return Program.SEPIA; }
    public static Program getRenderTypeRedGhostShader() { return Program.RED_GHOST; }
    public static Program getRenderTypePurpleWitchShader() { return Program.PURPLE_WITCH; }
}

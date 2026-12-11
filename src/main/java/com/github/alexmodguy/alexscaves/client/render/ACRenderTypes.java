package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.Identifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

/** Native render setups preserve shader, blend, depth, culling and effect-target ownership. */
public final class ACRenderTypes {
    private ACRenderTypes() {}
    private static final BlendFunction EYES_ALPHA = new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE,
            SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
    private static final List<RenderPipeline> PIPELINES = new ArrayList<>();
    private static final List<Style> STYLES = new ArrayList<>();
    private static final int MAX_TEXTURE_SETUPS_PER_STYLE = 256;
    private static final OutputTarget IRRADIATED_OUTPUT = output("irradiated", ACInternalShaders.IRRADIATED_POST);
    private static final OutputTarget HOLOGRAM_OUTPUT = output("hologram", ACInternalShaders.HOLOGRAM_POST);
    private static final OutputTarget PURPLE_WITCH_OUTPUT = output("purple_witch", ACInternalShaders.PURPLE_WITCH_POST);

    private static OutputTarget output(String name, Identifier effect) {
        return new OutputTarget("alexscaves_" + name, () -> {
            var target = PostEffectRegistry.getRenderTargetFor(effect);
            if (target != null) target.copyDepthFrom(Minecraft.getInstance().getMainRenderTarget());
            return target;
        });
    }

    private enum Shader {
        ENERGY_SWIRL(RenderPipelines.ENERGY_SWIRL), EYES(RenderPipelines.EYES),
        LIGHTNING(RenderPipelines.LIGHTNING), WATER_MASK(RenderPipelines.WATER_MASK),
        EMISSIVE(RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE), TRANSLUCENT(RenderPipelines.ENTITY_TRANSLUCENT),
        TEXT(RenderPipelines.TEXT), TRANSLUCENT_CULL(RenderPipelines.ENTITY_TRANSLUCENT_CULL),
        GEL(ACInternalShaders.Program.GEL), HOLOGRAM(ACInternalShaders.Program.HOLOGRAM),
        IRRADIATED(ACInternalShaders.Program.IRRADIATED), BLUE_IRRADIATED(ACInternalShaders.Program.BLUE_IRRADIATED),
        BUBBLED(ACInternalShaders.Program.BUBBLED), SEPIA(ACInternalShaders.Program.SEPIA),
        RED_GHOST(ACInternalShaders.Program.RED_GHOST), PURPLE_WITCH(ACInternalShaders.Program.PURPLE_WITCH);
        private final RenderPipeline nativeTemplate;
        private final ACInternalShaders.Program program;
        Shader(RenderPipeline template) { nativeTemplate = template; program = null; }
        Shader(ACInternalShaders.Program program) { this.program = program; nativeTemplate = null; }
        Set<String> samplers() { return program != null ? program.samplers() : Set.copyOf(nativeTemplate.getSamplers()); }
        RenderPipeline.Builder builder() {
            if (program != null) return RenderPipeline.builder(program.snippet());
            var result = RenderPipeline.builder().withVertexShader(nativeTemplate.getVertexShader())
                    .withFragmentShader(nativeTemplate.getFragmentShader());
            for (var uniform : nativeTemplate.getUniforms()) {
                if (uniform.textureFormat() == null) result.withUniform(uniform.name(), uniform.type());
                else result.withUniform(uniform.name(), uniform.type(), uniform.textureFormat());
            }
            for (String sampler : nativeTemplate.getSamplers()) result.withSampler(sampler);
            nativeTemplate.getShaderDefines().flags().forEach(result::withShaderDefine);
            // The selected vanilla shader templates only contain numeric ALPHA_CUTOUT values.
            nativeTemplate.getShaderDefines().values().forEach((key, value) -> result.withShaderDefine(key, Float.parseFloat(value)));
            return result;
        }
    }

    private static final class Style {
        final String name;
        final RenderPipeline pipeline;
        final boolean lightmap, overlay, outline, crumbling, sort, linear, mipmaps, viewOffset;
        final OutputTarget output;
        final boolean textured;
        final Map<Identifier, RenderType> textures = new ConcurrentHashMap<>();
        final Function<Identifier, RenderType> factory = this::create;
        final RenderType plain;
        Style(StyleBuilder style) {
            name = style.name; output = style.output;
            var declaredSamplers = style.shader.samplers();
            lightmap = style.lightmap || declaredSamplers.contains("Sampler2");
            overlay = style.overlay || declaredSamplers.contains("Sampler1");
            outline = style.outline; crumbling = style.crumbling; sort = style.sort;
            linear = style.linear; mipmaps = style.mipmaps; viewOffset = style.viewOffset;
            textured = declaredSamplers.contains("Sampler0");
            var builder = style.shader.builder().withLocation(Identifier.fromNamespaceAndPath("alexscaves", "pipeline/" + name))
                    .withVertexFormat(style.format, style.mode).withCull(style.cull)
                    .withDepthStencilState(new DepthStencilState(style.depthTest, style.writeDepth))
                    .withColorTargetState(new ColorTargetState(Optional.ofNullable(style.blend), style.colorMask));
            if (lightmap && !declaredSamplers.contains("Sampler2")) builder.withSampler("Sampler2");
            if (overlay && !declaredSamplers.contains("Sampler1")) builder.withSampler("Sampler1");
            pipeline = builder.build(); PIPELINES.add(pipeline);
            plain = textured ? null : create(null);
            STYLES.add(this);
        }
        RenderType get(Identifier texture) {
            if (!textured) return plain;
            Objects.requireNonNull(texture);
            RenderType cached = textures.get(texture);
            if (cached != null) return cached;
            // Dynamic map/book textures must not retain an unbounded number of setups for a session.
            if (textures.size() >= MAX_TEXTURE_SETUPS_PER_STYLE) textures.clear();
            return textures.computeIfAbsent(texture, factory);
        }
        private RenderType create(Identifier texture) {
            var setup = RenderSetup.builder(pipeline).bufferSize(256).setOutputTarget(output);
            if (texture != null) setup.withTexture("Sampler0", texture, () -> {
                var inherited = Minecraft.getInstance().getTextureManager().getTexture(texture).getSampler();
                var filter = linear ? FilterMode.LINEAR : FilterMode.NEAREST;
                return RenderSystem.getSamplerCache().getSampler(inherited.getAddressModeU(), inherited.getAddressModeV(), filter, filter, mipmaps);
            });
            if (lightmap) setup.useLightmap();
            if (overlay) setup.useOverlay();
            if (crumbling) setup.affectsCrumbling();
            if (sort) setup.sortOnUpload();
            if (outline) setup.setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
            if (viewOffset) setup.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING);
            return RenderType.create("alexscaves_" + name, setup.createRenderSetup());
        }
    }

    private static final class StyleBuilder {
        final String name; final Shader shader;
        VertexFormat format = DefaultVertexFormat.ENTITY;
        VertexFormat.Mode mode = VertexFormat.Mode.QUADS;
        CompareOp depthTest = CompareOp.LESS_THAN_OR_EQUAL;
        BlendFunction blend;
        int colorMask = ColorTargetState.WRITE_ALL;
        boolean cull = true, writeDepth = true, crumbling = true, sort = true;
        boolean lightmap, overlay, outline, linear, mipmaps, viewOffset;
        OutputTarget output = OutputTarget.MAIN_TARGET;
        StyleBuilder(String name, Shader shader) { this.name = name; this.shader = shader; }
        StyleBuilder format(VertexFormat value) { format = value; return this; }
        StyleBuilder triangles() { mode = VertexFormat.Mode.TRIANGLES; return this; }
        StyleBuilder noCull() { cull = false; return this; }
        StyleBuilder blend(BlendFunction value) { blend = value; return this; }
        StyleBuilder lightmap() { lightmap = true; return this; }
        StyleBuilder overlay() { overlay = true; return this; }
        StyleBuilder outline() { outline = true; return this; }
        StyleBuilder noCrumbling() { crumbling = false; return this; }
        StyleBuilder unsorted() { sort = false; return this; }
        StyleBuilder noDepthWrite() { writeDepth = false; return this; }
        StyleBuilder depthOnly() { colorMask = ColorTargetState.WRITE_NONE; return this; }
        StyleBuilder depthEqual() { depthTest = CompareOp.EQUAL; return this; }
        StyleBuilder viewOffset() { viewOffset = true; return this; }
        StyleBuilder texture(boolean linear, boolean mipmaps) { this.linear = linear; this.mipmaps = mipmaps; return this; }
        StyleBuilder output(OutputTarget value) { output = value; return this; }
        Style build() { return new Style(this); }
    }
    private static StyleBuilder style(String name, Shader shader) { return new StyleBuilder(name, shader); }
    private static StyleBuilder translucent(String name, Shader shader) { return style(name, shader).blend(BlendFunction.TRANSLUCENT); }

    private static final Style TRAIL = translucent("particle_trail", Shader.ENERGY_SWIRL).noCull().texture(true, true).lightmap().overlay().outline().build();
    private static final Style VOID = translucent("void_being", Shader.ENERGY_SWIRL).noCull().texture(false, true).lightmap().overlay().outline().build();
    private static final Style EYE = style("eye_alpha", Shader.EYES).blend(EYES_ALPHA).noCull().lightmap().overlay().depthEqual().outline().unsorted().build();
    private static final Style AMBERSOL = style("ambersol_shine", Shader.LIGHTNING).format(DefaultVertexFormat.POSITION_COLOR).blend(EYES_ALPHA).viewOffset().outline().build();
    private static final Style NUCLEEPER = style("nucleeper_lights", Shader.LIGHTNING).format(DefaultVertexFormat.POSITION_COLOR).blend(EYES_ALPHA).output(OutputTarget.ITEM_ENTITY_TARGET).outline().build();
    private static final Style HOLOGRAM_LIGHT = translucent("hologram_lights", Shader.HOLOGRAM).format(DefaultVertexFormat.POSITION_COLOR).noDepthWrite().output(HOLOGRAM_OUTPUT).build();
    private static final Style CRUCIBLE = translucent("crucible_item_beam", Shader.LIGHTNING).format(DefaultVertexFormat.POSITION_COLOR).outline().build();
    private static final Style SUBMARINE_LIGHT = translucent("submarine_lights", Shader.LIGHTNING).format(DefaultVertexFormat.POSITION_COLOR).output(OutputTarget.ITEM_ENTITY_TARGET).build();
    private static final Style GEL = translucent("ferrouslime_gel", Shader.GEL).noCull().lightmap().outline().build();
    private static final Style IRRADIATED = translucent("radiation_glow", Shader.IRRADIATED).noCull().lightmap().overlay().output(IRRADIATED_OUTPUT).outline().build();
    private static final Style BLUE_IRRADIATED = translucent("blue_radiation_glow", Shader.BLUE_IRRADIATED).noCull().lightmap().overlay().output(IRRADIATED_OUTPUT).outline().build();
    private static final Style GEL_TRIANGLES = translucent("ferrouslime_gel_triangles", Shader.GEL).triangles().noCull().lightmap().build();
    private static final Style MASK = style("submarine_mask", Shader.WATER_MASK).format(DefaultVertexFormat.POSITION).depthOnly().noCull().build();
    private static final Style GHOST = translucent("ghostly", Shader.EMISSIVE).noCull().lightmap().overlay().outline().build();
    private static final Style TESLA = translucent("tesla_bulb", Shader.ENERGY_SWIRL).noCull().texture(false, true).lightmap().noCrumbling().outline().build();
    private static final Style RAINBOW = translucent("rainbow", Shader.ENERGY_SWIRL).noCull().texture(false, true).lightmap().noCrumbling().outline().build();
    private static final Style HOLOGRAM = translucent("hologram", Shader.TRANSLUCENT).noCull().lightmap().overlay().output(HOLOGRAM_OUTPUT).outline().build();
    private static final Style RED_GHOST = style("red_ghost", Shader.RED_GHOST).blend(EYES_ALPHA).noCull().lightmap().overlay().noCrumbling().outline().build();
    private static final Style CAVE_BACKGROUND = translucent("cave_map_background", Shader.TEXT).format(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP).noCull().lightmap().noCrumbling().build();
    private static final Style CAVE_MASK = translucent("cave_map_background_mask", Shader.TEXT).format(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP).lightmap().noCrumbling().build();
    private static final Style BOOK = translucent("book_widget", Shader.SEPIA).noCull().lightmap().overlay().noCrumbling().outline().build();
    private static final Style BUBBLED = translucent("bubbled_cull", Shader.BUBBLED).lightmap().overlay().noDepthWrite().output(OutputTarget.ITEM_ENTITY_TARGET).outline().build();
    private static final Style BUBBLED_NO_CULL = translucent("bubbled_no_cull", Shader.BUBBLED).noCull().lightmap().overlay().noDepthWrite().output(OutputTarget.ITEM_ENTITY_TARGET).noCrumbling().unsorted().outline().build();
    private static final Style RAY = translucent("raygun_ray", Shader.ENERGY_SWIRL).triangles().noCull().lightmap().output(OutputTarget.ITEM_ENTITY_TARGET).build();
    private static final Style RAY_IRRADIATED = translucent("raygun_ray_irradiated", Shader.ENERGY_SWIRL).triangles().noCull().lightmap().output(IRRADIATED_OUTPUT).build();
    private static final Style TREMOR = translucent("tremorzilla_beam", Shader.ENERGY_SWIRL).noCull().lightmap().output(OutputTarget.ITEM_ENTITY_TARGET).build();
    private static final Style TREMOR_IRRADIATED = translucent("tremorzilla_beam_irradiated", Shader.ENERGY_SWIRL).noCull().lightmap().output(IRRADIATED_OUTPUT).build();
    private static final Style PURPLE = translucent("purple_witch", Shader.PURPLE_WITCH).format(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP).noCull().blend(BlendFunction.LIGHTNING).output(PURPLE_WITCH_OUTPUT).noCrumbling().build();
    private static final Style WATCHER = translucent("watcher_appearance", Shader.TRANSLUCENT_CULL).noCull().overlay().noCrumbling().outline().build();

    public static void clearTextureCaches() { STYLES.forEach(style -> style.textures.clear()); }
    public static void registerPipelines(Consumer<RenderPipeline> registrar) { clearTextureCaches(); PIPELINES.forEach(registrar); }
    public static List<RenderPipeline> pipelines() { return List.copyOf(PIPELINES); }
    public static RenderType getParticleTrail(Identifier texture) { return TRAIL.get(texture); }
    public static RenderType getVoidBeingCloud(Identifier texture) { return VOID.get(texture); }
    public static RenderType getEyesAlphaEnabled(Identifier texture) { return EYE.get(texture); }
    public static RenderType getAmbersolShine() { return AMBERSOL.get(null); }
    public static RenderType getNucleeperLights() { return NUCLEEPER.get(null); }
    public static RenderType getHologramLights() { return HOLOGRAM_LIGHT.get(null); }
    public static RenderType getCrucibleItemBeam() { return CRUCIBLE.get(null); }
    public static RenderType getSubmarineLights() { return SUBMARINE_LIGHT.get(null); }
    public static RenderType getGel(Identifier texture) { return GEL.get(texture); }
    public static RenderType getRadiationGlow(Identifier texture) { return IRRADIATED.get(texture); }
    public static RenderType getBlueRadiationGlow(Identifier texture) { return BLUE_IRRADIATED.get(texture); }
    public static RenderType getGelTriangles(Identifier texture) { return GEL_TRIANGLES.get(texture); }
    public static RenderType getSubmarineMask() { return MASK.get(null); }
    public static RenderType getGhostly(Identifier texture) { return GHOST.get(texture); }
    public static RenderType getTeslaBulb(Identifier texture) { return TESLA.get(texture); }
    public static RenderType getRainbow(Identifier texture) { return RAINBOW.get(texture); }
    public static RenderType getHologram(Identifier texture) { return HOLOGRAM.get(texture); }
    public static RenderType getRedGhost(Identifier texture) { return RED_GHOST.get(texture); }
    public static RenderType getCaveMapBackground(Identifier texture, boolean background) { return (background ? CAVE_BACKGROUND : CAVE_MASK).get(texture); }
    public static RenderType getBookWidget(Identifier texture, boolean sepia) { return sepia ? BOOK.get(texture) : RenderTypes.entityTranslucent(texture); }
    public static RenderType getBubbledCull(Identifier texture) { return BUBBLED.get(texture); }
    public static RenderType getBubbledNoCull(Identifier texture) { return BUBBLED_NO_CULL.get(texture); }
    public static RenderType getRaygunRay(Identifier texture, boolean irradiated) { return (irradiated ? RAY_IRRADIATED : RAY).get(texture); }
    public static RenderType getTremorzillaBeam(Identifier texture, boolean irradiated) { return (irradiated ? TREMOR_IRRADIATED : TREMOR).get(texture); }
    public static RenderType getPurpleWitch(Identifier texture) { return PURPLE.get(texture); }
    public static RenderType getWatcherAppearance(Identifier texture) { return WATCHER.get(texture); }
}

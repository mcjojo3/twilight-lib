package mc.sayda.twilight_lib.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** Render types addons need that vanilla doesn't have. Extends RenderType only to reach its states. */
public final class AddonRenderTypes extends RenderType {
    // Vanilla's eyes type without culling, so both sides of single-face fins glow
    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture -> create(
            "twilight_lib_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));

    private AddonRenderTypes() {
        super(null, null, null, 0, false, false, null, null);
    }

    public static RenderType glow(ResourceLocation texture) {
        return GLOW.apply(texture);
    }
}

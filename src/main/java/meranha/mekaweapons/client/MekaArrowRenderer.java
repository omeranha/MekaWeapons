package meranha.mekaweapons.client;

import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.MekaArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class MekaArrowRenderer extends ArrowRenderer<MekaArrowEntity> {
	private static final ResourceLocation TEXTURE = MekaWeapons.rl("textures/entity/meka_arrow.png");

	public MekaArrowRenderer(Context context) {
		super(context);
	}

	@NotNull
	@Override
	public ResourceLocation getTextureLocation(@NotNull MekaArrowEntity entity) {
		return TEXTURE;
	}
}

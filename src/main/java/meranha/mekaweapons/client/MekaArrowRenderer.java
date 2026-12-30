package meranha.mekaweapons.client;

import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.MekaArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;

public class MekaArrowRenderer extends ArrowRenderer<MekaArrowEntity, ArrowRenderState> {
	private static final Identifier TEXTURE = MekaWeapons.rl("textures/entity/meka_arrow.png");

	public MekaArrowRenderer(Context context) {
		super(context);
	}

	@Override
	public ArrowRenderState createRenderState() {
		return new ArrowRenderState();
	}

	@Override
	protected Identifier getTextureLocation(ArrowRenderState state) {
		return TEXTURE;
	}
}

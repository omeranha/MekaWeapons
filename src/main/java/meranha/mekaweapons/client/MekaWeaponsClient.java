package meranha.mekaweapons.client;

import mekanism.client.ClientRegistrationUtil;
import mekanism.client.registration.MekanismDeferredDependentRegister;
import mekanism.client.registration.MenuScreenDeferredRegister;
import mekanism.common.registration.DeferredMapCodecHolder;
import mekanism.common.registration.DeferredMapCodecRegister;
import mekanism.common.registration.MekanismDeferredHolder;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.WeaponsItems;
import meranha.mekaweapons.items.MekaArrowEntity;
import meranha.mekaweapons.items.PlasmaShellEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@Mod(value = MekaWeapons.MODID, dist = Dist.CLIENT)
public class MekaWeaponsClient {
	public static final MenuScreenDeferredRegister SCREENS = new MenuScreenDeferredRegister(MekaWeapons.MODID);
	public static final MekanismDeferredHolder<ScreenConstructor<?, ?>, ScreenConstructor<MagnetizerContainer, GuiMagnetizer>> MAGNETIZER_SCREEN = SCREENS.register(MekaWeapons.MAGNETIZER_CONTAINER, GuiMagnetizer::new);
	public static final MekanismDeferredHolder<ScreenConstructor<?, ?>, ScreenConstructor<EnchantmentInfuserContainer, GuiEnchantmentInfuser>> ENCHANTMENT_INFUSER_SCREEN = SCREENS.register(MekaWeapons.ENCHANTMENT_INFUSER_CONTAINER, GuiEnchantmentInfuser::new);

	public static final MekanismDeferredDependentRegister<EntityType<?>, EntityRendererProvider<?>> ENTITY_RENDERERS = new MekanismDeferredDependentRegister<>(ClientRegistries.ENTITY_RENDERER, MekaWeapons.MODID);
	public static final MekanismDeferredHolder<EntityRendererProvider<?>, EntityRendererProvider<MekaArrowEntity>> MEKA_ARROW_RENDERER = ENTITY_RENDERERS.register(MekaWeapons.MEKA_ARROW, () -> MekaArrowRenderer::new);
	public static final MekanismDeferredHolder<EntityRendererProvider<?>, EntityRendererProvider<PlasmaShellEntity>> PLASMA_SHELL_RENDERER = ENTITY_RENDERERS.register(MekaWeapons.PLASMA_SHELL, () -> PlasmaShellRenderer::new);

	public static final DeferredMapCodecRegister<RangeSelectItemModelProperty> RANGE_PROPERTIES = new DeferredMapCodecRegister<>(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, MekaWeapons.MODID);
	public static final DeferredMapCodecHolder<RangeSelectItemModelProperty, BowPullProperty> BOW_PULL = RANGE_PROPERTIES.registerUnitCodec("bow_pull", () -> BowPullProperty.INSTANCE);

	public MekaWeaponsClient(IEventBus modEventBus) {
		SCREENS.register(modEventBus);
		ENTITY_RENDERERS.register(modEventBus);
		RANGE_PROPERTIES.register(modEventBus);
		modEventBus.addListener(RegisterItemDecorationsEvent.class, event -> ClientRegistrationUtil.registerDecorators(event, WeaponsBarDecorator.INSTANCE, WeaponsItems.MEKA_BOW));
		modEventBus.addListener(FMLClientSetupEvent.class, _ -> {
			if (ModList.get().isLoaded("curios")) {
				ICurioRenderer.register(WeaponsItems.MAGNETIZER.get(), WeaponsRenderer::new);
			}
		});
	}
}

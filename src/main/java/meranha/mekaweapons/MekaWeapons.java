package meranha.mekaweapons;

import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import mekanism.common.config.IMekanismConfig;
import mekanism.common.config.MekanismConfigHelper;
import mekanism.common.lib.Version;
import mekanism.common.registration.MekanismDeferredHolder;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registration.impl.CreativeTabDeferredRegister;
import mekanism.common.registration.impl.DataComponentDeferredRegister;
import mekanism.common.registration.impl.EntityTypeDeferredRegister;
import mekanism.common.registries.MekanismCreativeTabs;
import meranha.mekaweapons.client.EnchantmentInfuserContainer;
import meranha.mekaweapons.client.InfuserContents;
import meranha.mekaweapons.client.MagnetizerContainer;
import meranha.mekaweapons.client.WeaponsPacketHandler;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.ItemMekaGun;
import meranha.mekaweapons.items.ItemMekaRifle;
import meranha.mekaweapons.items.MekaArrowEntity;
import meranha.mekaweapons.items.PlasmaShellEntity;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import org.jetbrains.annotations.Contract;
import org.slf4j.Logger;

@Mod(MekaWeapons.MODID)
public class MekaWeapons {
	public static final String MODID = "mekaweapons";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static final WeaponsConfig general = new WeaponsConfig();
	public static final WeaponsStartupConfig startup = new WeaponsStartupConfig();
	private static final Map<IConfigSpec, IMekanismConfig> KNOWN_CONFIGS = new HashMap<>();

	public static final EntityTypeDeferredRegister ENTITY_TYPES = new EntityTypeDeferredRegister(MODID);
	public static final MekanismDeferredHolder<EntityType<?>, EntityType<MekaArrowEntity>> MEKA_ARROW = ENTITY_TYPES.registerBuilder("meka_arrow",
			() -> EntityType.Builder.<MekaArrowEntity>of(MekaArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(20));
	public static final MekanismDeferredHolder<EntityType<?>, EntityType<PlasmaShellEntity>> PLASMA_SHELL = ENTITY_TYPES.registerBuilder("plasma_shell",
			() -> EntityType.Builder.<PlasmaShellEntity>of(PlasmaShellEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(10));

	public static final ContainerTypeDeferredRegister CONTAINER_TYPES = new ContainerTypeDeferredRegister(MODID);
	public static final ContainerTypeRegistryObject<MagnetizerContainer> MAGNETIZER_CONTAINER = CONTAINER_TYPES.register(WeaponsItems.MAGNETIZER, MagnetizerContainer::new);
	public static final ContainerTypeRegistryObject<EnchantmentInfuserContainer> ENCHANTMENT_INFUSER_CONTAINER = CONTAINER_TYPES.register(WeaponsItems.ENCHANTMENT_INFUSER, EnchantmentInfuserContainer::new);

	public static final DataComponentDeferredRegister DATA_COMPONENTS = new DataComponentDeferredRegister(MODID);
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TOGGLE_RENDER_MEKATANA = DATA_COMPONENTS.registerBoolean("render_mekatana");
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TOGGLE_RENDER_MEKABOW = DATA_COMPONENTS.registerBoolean("render_mekabow");
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TOGGLE_RENDER_MEKAGUN = DATA_COMPONENTS.registerBoolean("render_mekagun");
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TOGGLE_RENDER_MEKARIFLE = DATA_COMPONENTS.registerBoolean("render_mekarifle");
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HEAT = DATA_COMPONENTS.registerInt("heat");
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<Long>> LAST_FIRE_TICK = DATA_COMPONENTS.registerNonNegativeLong("last_fire_tick");
	public static final MekanismDeferredHolder<DataComponentType<?>, DataComponentType<InfuserContents>> INFUSER_CONTENTS = DATA_COMPONENTS.simple("infuser_contents", InfuserContents.CODEC, InfuserContents.STREAM_CODEC);

	public MekaWeapons(IEventBus modEventBus, ModContainer modContainer) {
		// the startup config holds the module install limits, so it has to be loaded before the modules are registered
		MekanismConfigHelper.registerConfig(KNOWN_CONFIGS, modContainer, startup);
		MekanismConfigHelper.registerConfig(KNOWN_CONFIGS, modContainer, general);

		WeaponsItems.ITEMS.register(modEventBus);
		WeaponsModules.MODULES.register(modEventBus);
		ENTITY_TYPES.register(modEventBus);
		CONTAINER_TYPES.register(modEventBus);
		DATA_COMPONENTS.register(modEventBus);

		modEventBus.addListener((ModConfigEvent.Loading event) -> MekanismConfigHelper.onConfigLoad(event, MODID, KNOWN_CONFIGS));
		modEventBus.addListener((ModConfigEvent.Reloading event) -> MekanismConfigHelper.onConfigLoad(event, MODID, KNOWN_CONFIGS));
		modEventBus.addListener(this::buildCreativeModeTabContents);

		NeoForge.EVENT_BUS.addListener(this::disableWeaponsAttack);

		new WeaponsPacketHandler(modEventBus, new Version(modContainer));
	}

	@Contract("_ -> new")
	public static Identifier rl(String path) {
		return Identifier.fromNamespaceAndPath(MODID, path);
	}

	private void buildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey().equals(MekanismCreativeTabs.MEKANISM.key())) {
			CreativeTabDeferredRegister.addToDisplay(WeaponsItems.ITEMS, event);
		}
	}

	// small trick to prevent players from using meka-bow, meka-gun and meka-rifle to attack entities. This allows the tooltip to show attack damage without enabling actual damage.
	private void disableWeaponsAttack(AttackEntityEvent event) {
		Player player = event.getEntity();
		if (!(player.level() instanceof ServerLevel)) {
			return;
		}

		var item = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
		if (item instanceof ItemMekaBow || item instanceof ItemMekaGun || item instanceof ItemMekaRifle) {
			event.setCanceled(true);
		}
	}
}

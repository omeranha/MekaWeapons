package meranha.mekaweapons;

import com.mojang.logging.LogUtils;
import mekanism.api.gear.IModule;
import mekanism.api.providers.IItemProvider;
import mekanism.api.providers.IModuleDataProvider;
import mekanism.client.ClientRegistrationUtil;
import mekanism.common.Mekanism;
import mekanism.common.config.MekanismConfigHelper;
import mekanism.common.content.gear.shared.ModuleColorModulationUnit;
import mekanism.common.lib.Color;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registration.impl.EntityTypeDeferredRegister;
import mekanism.common.registration.impl.EntityTypeRegistryObject;
import mekanism.common.registries.MekanismCreativeTabs;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.MekanismUtils.ResourceType;
import meranha.mekaweapons.client.EnchantmentInfuserContainer;
import meranha.mekaweapons.client.GuiEnchantmentInfuser;
import meranha.mekaweapons.client.GuiMagnetizer;
import meranha.mekaweapons.client.MagnetizerContainer;
import meranha.mekaweapons.client.MekaArrowRenderer;
import meranha.mekaweapons.client.PlasmaShellRenderer;
import meranha.mekaweapons.client.WeaponsBarDecorator;
import meranha.mekaweapons.client.WeaponsRenderer;
import meranha.mekaweapons.items.ItemEnchantmentInfuser;
import meranha.mekaweapons.items.ItemMagnetizer;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.ItemMekaGun;
import meranha.mekaweapons.items.ItemMekaRifle;
import meranha.mekaweapons.items.ItemMekaTana;
import meranha.mekaweapons.items.MekaArrowEntity;
import meranha.mekaweapons.items.PlasmaShellEntity;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@Mod(MekaWeapons.MODID)
public class MekaWeapons {
	public static final String MODID = "mekaweapons";
	public static final Logger logger = LogUtils.getLogger();

	public static final WeaponsConfig general = new WeaponsConfig();
	public static final WeaponsStartupConfig startup = new WeaponsStartupConfig();

	public static final EntityTypeDeferredRegister ENTITY_TYPES = new EntityTypeDeferredRegister(MODID);
	public static final EntityTypeRegistryObject<MekaArrowEntity> MEKA_ARROW = ENTITY_TYPES.register("meka_arrow", EntityType.Builder.<MekaArrowEntity>of(MekaArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(20));
	public static final EntityTypeRegistryObject<PlasmaShellEntity> PLASMA_SHELL = ENTITY_TYPES.register("plasma_shell", EntityType.Builder.<PlasmaShellEntity>of(PlasmaShellEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(10));

	public static final ContainerTypeDeferredRegister CONTAINER_TYPES = new ContainerTypeDeferredRegister(MODID);
	public static final ContainerTypeRegistryObject<MagnetizerContainer> MAGNETIZER_CONTAINER = CONTAINER_TYPES.register(WeaponsItems.MAGNETIZER, ItemMagnetizer.class, MagnetizerContainer::new);
	public static final ContainerTypeRegistryObject<EnchantmentInfuserContainer> ENCHANTMENT_INFUSER_CONTAINER = CONTAINER_TYPES.register(WeaponsItems.ENCHANTMENT_INFUSER, ItemEnchantmentInfuser.class, EnchantmentInfuserContainer::new);

	public static final String ADD_MEKATANA_MODULES = "add_mekatana_modules";
	public static final String ADD_MEKABOW_MODULES = "add_mekabow_modules";
	public static final String ADD_MEKAGUN_MODULES = "add_mekagun_modules";
	public static final String ADD_MEKARIFLE_MODULES = "add_mekarifle_modules";
	public static final String ADD_MAGNETIZER_MODULES = "add_magnetizer_modules";

	@SuppressWarnings("removal")
	public MekaWeapons() {
		this(FMLJavaModLoadingContext.get().getModEventBus(), ModLoadingContext.get().getActiveContainer());
	}

	public MekaWeapons(IEventBus modEventBus, ModContainer modContainer) {
		MekanismConfigHelper.registerConfig(modContainer, startup);
		MekanismConfigHelper.registerConfig(modContainer, general);

		WeaponsItems.ITEMS.register(modEventBus);
		WeaponsModules.MODULES.register(modEventBus);
		MekaWeapons.ENTITY_TYPES.register(modEventBus);
		MekaWeapons.CONTAINER_TYPES.register(modEventBus);
		modEventBus.addListener(this::buildCreativeModeTabContents);
		modEventBus.addListener(this::enqueueIMC);
		MinecraftForge.EVENT_BUS.addListener(this::mekaBowEnergyArrows);
		MinecraftForge.EVENT_BUS.addListener(this::disableWeaponsAttack);
	}

	@NotNull
	@Contract("_ -> new")
	public static ResourceLocation rl(String path) {
		return new ResourceLocation(MekaWeapons.MODID, path);
	}

	@NotNull
	@Contract("_, _ -> new")
	public static ResourceLocation getResource(@NotNull ResourceType type, String name) {
		return MekaWeapons.rl(type.getPrefix() + name);
	}

	private void buildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
		if (event.getTab() == MekanismCreativeTabs.MEKANISM.get()) {
			WeaponsItems.ITEMS.getAllItems().forEach(event::accept);
		}
	}

	private void enqueueIMC(final InterModEnqueueEvent event) {
		addModules(ADD_MEKATANA_MODULES, MekanismModules.ENERGY_UNIT, WeaponsModules.ATTACKAMPLIFICATION_UNIT, MekanismModules.TELEPORTATION_UNIT, WeaponsModules.SWEEPING_UNIT, WeaponsModules.LOOTING_UNIT, WeaponsModules.FIREASPECT_UNIT, WeaponsModules.KNOCKBACK_UNIT, WeaponsModules.ENCHANTMENT_UNIT, MekanismModules.COLOR_MODULATION_UNIT);
		addModules(ADD_MEKABOW_MODULES, MekanismModules.ENERGY_UNIT, WeaponsModules.ATTACKAMPLIFICATION_UNIT, WeaponsModules.AUTOFIRE_UNIT, WeaponsModules.ARROWENERGY_UNIT, WeaponsModules.DRAWSPEED_UNIT, WeaponsModules.GRAVITYDAMPENER_UNIT, WeaponsModules.LOOTING_UNIT, WeaponsModules.PUNCH_UNIT, WeaponsModules.CHEMICALARROW_UNIT, WeaponsModules.ENCHANTMENT_UNIT, MekanismModules.COLOR_MODULATION_UNIT);
		addModules(ADD_MEKAGUN_MODULES, MekanismModules.ENERGY_UNIT, WeaponsModules.ATTACKAMPLIFICATION_UNIT, WeaponsModules.LOOTING_UNIT, WeaponsModules.COOLING_UNIT, WeaponsModules.ENCHANTMENT_UNIT, MekanismModules.COLOR_MODULATION_UNIT);
		addModules(ADD_MEKARIFLE_MODULES, MekanismModules.ENERGY_UNIT, WeaponsModules.ATTACKAMPLIFICATION_UNIT, WeaponsModules.PLASMABLAST_UNIT, WeaponsModules.LOOTING_UNIT, WeaponsModules.ENCHANTMENT_UNIT, MekanismModules.COLOR_MODULATION_UNIT);
		addModules(ADD_MAGNETIZER_MODULES, MekanismModules.COLOR_MODULATION_UNIT);
	}

	public static void addModules(String method, IModuleDataProvider<?>... moduleDataProviders) {
		if (moduleDataProviders == null || moduleDataProviders.length == 0) {
			throw new IllegalArgumentException("No module data providers given.");
		}
		InterModComms.sendTo(Mekanism.MODID, method, () -> moduleDataProviders);
	}

	private void mekaBowEnergyArrows(final ArrowNockEvent event) {
		if (!(event.getEntity().level() instanceof ServerLevel)) {
			return;
		}

		ItemStack stack = event.getBow();
		if (stack.getItem() instanceof ProjectileWeaponItem && stack.getItem() instanceof ItemMekaBow mekaBow) {
			if (mekaBow.isModuleEnabled(stack, WeaponsModules.ARROWENERGY_UNIT)) {
				event.getEntity().startUsingItem(event.getHand());
				event.setAction(InteractionResultHolder.success(event.getBow()));
			}
		}
	}

	// prevents players from using meka-bow, meka-gun and meka-rifle to attack entities. This allows the tooltip to show attack damage without enabling actual damage.
	private void disableWeaponsAttack(@NotNull AttackEntityEvent event) {
		Player player = event.getEntity();
		if (!(player.level() instanceof ServerLevel)) {
			return;
		}

		var stack = player.getItemInHand(InteractionHand.MAIN_HAND);
		var item = stack.getItem();
		if (item instanceof ItemMekaBow || item instanceof ItemMekaGun || item instanceof ItemMekaRifle) {
			event.setCanceled(true);
			return;
		}

		// vanilla applies sweep damage through the enchantment helper directly in the attack function, so nearby entities are damaged manually to support the Meka-Tana
		if (item instanceof ItemMekaTana && MekaWeaponsUtils.isModuleEnabled(stack, WeaponsModules.SWEEPING_UNIT)) {
			var target = event.getTarget();
			var damage = MekaWeaponsUtils.getTotalDamage(stack);
			double entityReachSq = Mth.square(player.getEntityReach());
			for (LivingEntity livingEntity : player.level().getEntitiesOfClass(LivingEntity.class, stack.getSweepHitBox(player, target))) {
				if (livingEntity != player && livingEntity != target && !player.isAlliedTo(livingEntity) && (!(livingEntity instanceof ArmorStand armorStand) || !armorStand.isMarker()) && player.distanceToSqr(livingEntity) < entityReachSq) {
					livingEntity.hurt(player.damageSources().playerAttack(player), damage);
				}
			}
		}
	}

	@EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static class ClientModEvents {
		@SubscribeEvent
		public static void onClientSetup(FMLClientSetupEvent event) {
			if (ModList.get().isLoaded("curios")) {
				IItemProvider itemProvider = WeaponsItems.MAGNETIZER::get;
				CuriosRendererRegistry.register(itemProvider.asItem(), WeaponsRenderer::new);
			}

			event.enqueueWork(() -> {
				ClientRegistrationUtil.setPropertyOverride(WeaponsItems.MEKA_BOW, Mekanism.rl("pull"), (stack, world, entity, seed) -> {
					if (entity != null && entity.getUseItem() == stack && stack.getItem() instanceof ItemMekaBow bow) {
						return (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / bow.getUseTick(stack);
					}
					return 0;
				});
				ClientRegistrationUtil.setPropertyOverride(WeaponsItems.MEKA_BOW, Mekanism.rl("pulling"), (stack, world, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
			});
		}

		@SubscribeEvent
		public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
			event.registerEntityRenderer(MekaWeapons.MEKA_ARROW.get(), MekaArrowRenderer::new);
			event.registerEntityRenderer(MekaWeapons.PLASMA_SHELL.get(), PlasmaShellRenderer::new);
		}

		@SubscribeEvent(priority = EventPriority.LOW)
		public static void registerScreens(RegisterEvent event) {
			event.register(Registries.MENU, helper -> {
				ClientRegistrationUtil.registerScreen(MekaWeapons.MAGNETIZER_CONTAINER, GuiMagnetizer::new);
				ClientRegistrationUtil.registerScreen(MekaWeapons.ENCHANTMENT_INFUSER_CONTAINER, GuiEnchantmentInfuser::new);
			});
		}

		@SubscribeEvent
		public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
			event.register((stack, tintIndex) -> {
				if (tintIndex == 0) {
					IModule<ModuleColorModulationUnit> colorUnit = MekaWeaponsUtils.getEnabledModule(stack, MekanismModules.COLOR_MODULATION_UNIT);
					return colorUnit != null ? colorUnit.getCustomInstance().getColor().argb() : Color.WHITE.argb();
				}
				return 0xFFFFFFFF;
			}, WeaponsItems.MEKA_TANA.get(), WeaponsItems.MEKA_BOW.get(), WeaponsItems.MEKA_GUN.get(), WeaponsItems.MEKA_RIFLE.get(), WeaponsItems.MAGNETIZER.get());
		}

		@SubscribeEvent
		public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
			event.register(WeaponsItems.MEKA_BOW.get(), WeaponsBarDecorator.INSTANCE);
		}
	}
}

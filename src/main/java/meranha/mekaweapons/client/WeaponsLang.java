package meranha.mekaweapons.client;

import meranha.mekaweapons.MekaWeapons;
import org.jetbrains.annotations.NotNull;

import mekanism.api.text.ILangEntry;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;

public enum WeaponsLang implements ILangEntry {
	AUTOFIRE_MODE("tooltip", "autofire_mode"),
	ARROWENERGY_MODE("tooltip", "arrowenergy_mode"),
	MAGNETIZER("tooltip", "magnetizer"),
	DRAWSPEED("tooltip", "drawspeed"),
	HEAT("tooltip", "gun_heat"),
	CHEMICAL_ARROWS("tooltip", "chemical_arrows"),
	CHEMICAL_ARROWS_EMPTY("tooltip", "chemical_arrows_empty"),
	INFUSER("tooltip", "infuser"),
	INFUSER_HOLDING("tooltip", "infuser_holding"),

	OUT_OF_ENERGY("message", "out_of_energy"),
	MEKATANA_TOGGLE_RENDER("gui", "render_tana"),
	MEKABOW_TOGGLE_RENDER("gui", "render_bow"),
	MEKAGUN_TOGGLE_RENDER("gui", "render_gun"),
	MEKARIFLE_TOGGLE_RENDER("gui", "render_rifle"),
	BUTTON_INFUSE("gui", "infuse"),
	ALREADY_INFUSED("gui", "already_infused"),
	INFUSER_FULL("gui", "infuser_full"),
	INFUSER_NOT_SUPPORTED("gui", "infuser_not_supported"),
	INFUSER_INCOMPATIBLE("gui", "infuser_incompatible"),
	INFUSER_REMOVE("gui", "infuser_remove"),
	INFUSER_READY("gui", "infuser_ready"),
	INFUSER_STORED("gui", "infuser_stored"),

	RADIAL_TOGGLE_ON("radial", "toggle_on"),
	RADIAL_TOGGLE_OFF("radial", "toggle_off"),
	RADIAL_ATTACK_DAMAGE("radial", "attack_damage"),
	RADIAL_ATTACK_DAMAGE_LOW("radial", "attack_damage.low"),
	RADIAL_ATTACK_DAMAGE_MEDIUM("radial", "attack_damage.medium"),
	RADIAL_ATTACK_DAMAGE_HIGH("radial", "attack_damage.high"),
	RADIAL_ATTACK_DAMAGE_SUPER("radial", "attack_damage.super_high"),
	RADIAL_ATTACK_DAMAGE_EXTREME("radial", "attack_damage.extreme"),
	RADIAL_DRAWSPEED_MODE("radial", "drawspeed_mode");

	private final String key;

	WeaponsLang(String type, String path) {
		this(Util.makeDescriptionId(type, new ResourceLocation(MekaWeapons.MODID, path)));
	}

	WeaponsLang(String key) {
		this.key = key;
	}

	@Override
	public @NotNull String getTranslationKey() {
		return key;
	}
}



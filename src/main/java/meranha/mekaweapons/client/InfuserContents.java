package meranha.mekaweapons.client;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public record InfuserContents(ItemStack book, ItemStack weapon) {

	private static final String CONTENTS_KEY = "InfuserContents";
	private static final String BOOK_KEY = "book";
	private static final String WEAPON_KEY = "weapon";

	public static InfuserContents get(ItemStack infuser) {
		CompoundTag tag = infuser.getTag();
		if (tag == null || !tag.contains(CONTENTS_KEY, Tag.TAG_COMPOUND)) {
			return new InfuserContents(ItemStack.EMPTY, ItemStack.EMPTY);
		}
		CompoundTag contents = tag.getCompound(CONTENTS_KEY);
		return new InfuserContents(read(contents, BOOK_KEY), read(contents, WEAPON_KEY));
	}

	// Stored on the infuser itself so the contents survive a crash where the container never gets to close
	public static void set(ItemStack infuser, InfuserContents contents) {
		if (contents.isEmpty()) {
			infuser.removeTagKey(CONTENTS_KEY);
			if (infuser.getTag() != null && infuser.getTag().isEmpty()) {
				infuser.setTag(null);
			}
			return;
		}
		CompoundTag tag = new CompoundTag();
		if (!contents.book.isEmpty()) {
			tag.put(BOOK_KEY, contents.book.save(new CompoundTag()));
		}
		if (!contents.weapon.isEmpty()) {
			tag.put(WEAPON_KEY, contents.weapon.save(new CompoundTag()));
		}
		infuser.getOrCreateTag().put(CONTENTS_KEY, tag);
	}

	private static ItemStack read(CompoundTag contents, String key) {
		return contents.contains(key, Tag.TAG_COMPOUND) ? ItemStack.of(contents.getCompound(key)) : ItemStack.EMPTY;
	}

	public boolean isEmpty() {
		return book.isEmpty() && weapon.isEmpty();
	}

	public List<ItemStack> nonEmpty() {
		if (book.isEmpty()) {
			return weapon.isEmpty() ? List.of() : List.of(weapon);
		}
		return weapon.isEmpty() ? List.of(book) : List.of(book, weapon);
	}
}

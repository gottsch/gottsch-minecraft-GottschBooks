/*
 * This file is part of Gottsch Books.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * Gottsch Books is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Gottsch Books is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Gottsch Books.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.neo.gottschbooks.core;

import com.mojang.serialization.Codec;
import mod.gottsch.neo.gottschbooks.GottschBooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Brings a player's book records over from a world last played on 1.21.1.
 * <p>
 * On 1.21.1, {@code gottschbooks:given_books}, {@code announced_books} and {@code read_books} were saved as a plain
 * list of ids. 26.1 attachments take a map codec, so they are now saved as {@code {books: [...]}}, and NeoForge hands
 * the attachment's reader an empty input when the saved value is a list: the old list never reaches the codec. So
 * {@link #SERIALIZER} reads an empty input as no books instead of failing, and when the player loads, this reads the
 * player's file again and sets any attachment still saved as a list. The next save writes the new form.
 *
 * @author Mark Gottschling on 12/15/2026
 */
@EventBusSubscriber(modid = GottschBooks.MOD_ID)
public final class LegacyBookData {
    /** the field the ids are saved under */
    static final String BOOKS = "books";

    /** the ids, saved as a list and held as an unmodifiable set */
    private static final Codec<Set<Identifier>> CODEC =
            Identifier.CODEC.listOf().xmap(Set::copyOf, List::copyOf);

    /**
     * Saves the ids as {@code {books: [...]}}. Reads nothing (what NeoForge passes for a 1.21.1 list) as no books,
     * where {@code serialize(MapCodec)} would throw and log an error; {@link #onLoad} then fills it in.
     */
    public static final IAttachmentSerializer<Set<Identifier>> SERIALIZER = new IAttachmentSerializer<>() {
        @Override
        public Set<Identifier> read(IAttachmentHolder holder, ValueInput input) {
            return input.read(BOOKS, CODEC).orElse(Set.of());
        }

        @Override
        public boolean write(Set<Identifier> books, ValueOutput output) {
            output.store(BOOKS, CODEC, books);
            return true;
        }
    };

    /** the 1.21.1 form: the ids as a bare list */
    private static final Codec<List<Identifier>> LEGACY_CODEC = Identifier.CODEC.listOf();

    /** where NeoForge keeps an entity's attachments in its saved data */
    private static final String ATTACHMENTS = "neoforge:attachments";

    private LegacyBookData() {}

    @SubscribeEvent
    public static void onLoad(PlayerEvent.LoadFromFile event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        List<Supplier<AttachmentType<Set<Identifier>>>> types =
                List.of(BookGiving.GIVEN_BOOKS, BookGiving.ANNOUNCED_BOOKS, BookReading.READ_BOOKS);
        // a record already holding books came from the new form; only an empty one can be hiding an old list
        if (types.stream().noneMatch(type -> player.getData(type).isEmpty())) {
            return;
        }
        Optional<CompoundTag> attachments = player.level().getServer().getPlayerList()
                .loadPlayerData(new NameAndId(player.getGameProfile()))
                .flatMap(tag -> tag.getCompound(ATTACHMENTS));
        if (attachments.isEmpty()) {
            return;
        }
        for (Supplier<AttachmentType<Set<Identifier>>> type : types) {
            Identifier key = NeoForgeRegistries.ATTACHMENT_TYPES.getKey(type.get());
            legacy(attachments.get().get(key.toString())).ifPresent(ids -> {
                Set<Identifier> merged = new HashSet<>(player.getData(type));
                merged.addAll(ids);
                player.setData(type, Set.copyOf(merged));
                GottschBooks.LOGGER.info("{}: read {} ({} books) from its 1.21.1 form",
                        player.getGameProfile().name(), key, ids.size());
            });
        }
    }

    /** the ids in {@code saved} when it is the 1.21.1 form, a list of ids; empty for the new form or nothing */
    static Optional<Set<Identifier>> legacy(Tag saved) {
        if (!(saved instanceof ListTag)) {
            return Optional.empty();
        }
        return LEGACY_CODEC.parse(NbtOps.INSTANCE, saved)
                .resultOrPartial(error -> GottschBooks.LOGGER.warn("unreadable 1.21.1 book list: {}", error))
                .map(Set::copyOf);
    }
}

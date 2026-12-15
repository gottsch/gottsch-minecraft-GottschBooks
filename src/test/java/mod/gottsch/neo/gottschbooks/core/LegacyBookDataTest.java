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

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link LegacyBookData}: reading the book records 1.21.1 saved as a bare list, and the
 * {@code {books: [...]}} form saved now.
 *
 * @author Mark Gottschling on 12/15/2026
 */
class LegacyBookDataTest {
    private static final Identifier GUIDE = Identifier.parse("example:field_guide");
    private static final Identifier DIARY = Identifier.parse("magictreasures:diary");

    private static ListTag list(String... ids) {
        ListTag list = new ListTag();
        for (String id : ids) {
            list.add(StringTag.valueOf(id));
        }
        return list;
    }

    @Test
    void aBareListIsTheOldForm() {
        assertEquals(Optional.of(Set.of(GUIDE, DIARY)),
                LegacyBookData.legacy(list("example:field_guide", "magictreasures:diary")));
        assertEquals(Optional.of(Set.of()), LegacyBookData.legacy(new ListTag()), "an empty list is no books");
    }

    @Test
    void theNewFormAndNothingAreNotTheOldForm() {
        CompoundTag books = new CompoundTag();
        books.put("books", list("example:field_guide"));
        assertEquals(Optional.empty(), LegacyBookData.legacy(books));
        assertEquals(Optional.empty(), LegacyBookData.legacy(null));
    }

    @Test
    void theSerializerReadsNothingAsNoBooks() {
        // NeoForge gives the reader an empty input when the saved value is the old list
        ValueInput empty = TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, new CompoundTag())
                .rawChildOrEmpty("gottschbooks:given_books");
        assertEquals(Set.of(), LegacyBookData.SERIALIZER.read(null, empty));
    }

    @Test
    void theSerializerRoundTripsTheNewForm() {
        TagValueOutput output = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
        assertTrue(LegacyBookData.SERIALIZER.write(Set.of(GUIDE, DIARY), output));
        CompoundTag saved = output.buildResult();
        assertInstanceOf(ListTag.class, saved.get(LegacyBookData.BOOKS), "saved as {books: [...]}");
        ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, saved);
        assertEquals(Set.of(GUIDE, DIARY), LegacyBookData.SERIALIZER.read(null, input));
    }
}

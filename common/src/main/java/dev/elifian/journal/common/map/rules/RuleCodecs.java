package dev.elifian.journal.common.map.rules;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Function;

final class RuleCodecs {

    private RuleCodecs() {
    }

    static <T> Codec<List<T>> listOrSingle(Codec<T> element) {
        return Codec.either(element.listOf(), element).xmap(either -> either.map(Function.identity(), List::of), Either::left);
    }
}

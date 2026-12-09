package dev.elifian.journal.common.client.catalog;

import dev.elifian.journal.common.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class CatalogQuery<E> {

    private static final Pattern TOKEN = Pattern.compile("-?[@#$]?\"[^\"]*\"?|\\S+");

    private final Facets<E> facets;
    private final List<List<Term>> alternatives;

    private CatalogQuery(Facets<E> facets, List<List<Term>> alternatives) {
        this.facets = facets;
        this.alternatives = alternatives;
    }

    public interface Facets<E> {

        boolean named(E entry, String text);

        ResourceLocation id(E entry);

        boolean tagged(E entry, String text);

        String description(E entry);
    }

    public static <E> CatalogQuery<E> parse(String text, Facets<E> facets) {
        List<List<Term>> alternatives = new ArrayList<>();
        for (String alternative : text.toLowerCase(Locale.ROOT).split("\\|")) {
            List<Term> terms = new ArrayList<>();
            Matcher token = TOKEN.matcher(alternative);
            while (token.find()) {
                Term term = Term.parse(token.group());
                if (term != null) terms.add(term);
            }
            if (!terms.isEmpty()) alternatives.add(List.copyOf(terms));
        }
        return new CatalogQuery<>(facets, List.copyOf(alternatives));
    }

    public static boolean tagged(Holder<?> holder, String text) {
        return holder.tags().anyMatch(tag -> tag.location().toString().contains(text));
    }

    public static boolean mentions(String value, String text) {
        return value.toLowerCase(Locale.ROOT).contains(text);
    }

    public boolean revealing() {
        for (List<Term> terms : alternatives) {
            for (Term term : terms) if (term.kind() == Kind.NAME || term.kind() == Kind.DESCRIPTION) return true;
        }
        return false;
    }

    public boolean test(E entry) {
        if (alternatives.isEmpty()) return true;
        for (List<Term> terms : alternatives) if (matchesAll(entry, terms)) return true;
        return false;
    }

    private boolean matchesAll(E entry, List<Term> terms) {
        for (Term term : terms) if (term.matches(entry, facets) == term.negated()) return false;
        return true;
    }

    private enum Kind {
        NAME,
        MOD,
        TAG,
        DESCRIPTION;

        static Kind of(char prefix) {
            return switch (prefix) {
                case '@' -> MOD;
                case '#' -> TAG;
                case '$' -> DESCRIPTION;
                default -> NAME;
            };
        }
    }

    private record Term(Kind kind, String text, boolean negated) {

        static @Nullable Term parse(String token) {
            boolean negated = token.length() > 1 && token.charAt(0) == '-';
            String rest = negated ? token.substring(1) : token;
            Kind kind = Kind.of(rest.charAt(0));
            if (kind != Kind.NAME) rest = rest.substring(1);
            rest = rest.replace("\"", "");
            return rest.isEmpty() ? null : new Term(kind, rest, negated);
        }

        <E> boolean matches(E entry, Facets<E> facets) {
            return switch (kind) {
                case NAME -> facets.named(entry, text);
                case MOD -> {
                    String namespace = facets.id(entry).getNamespace();
                    yield namespace.contains(text) || mentions(Services.PLATFORM.modName(namespace), text);
                }
                case TAG -> facets.tagged(entry, text);
                case DESCRIPTION -> mentions(facets.description(entry), text);
            };
        }
    }
}

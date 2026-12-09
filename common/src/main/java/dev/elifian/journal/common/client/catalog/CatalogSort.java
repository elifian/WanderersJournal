package dev.elifian.journal.common.client.catalog;

import java.util.List;

public interface CatalogSort<E> {

    String key();

    List<E> order(List<E> oldestFirst);
}

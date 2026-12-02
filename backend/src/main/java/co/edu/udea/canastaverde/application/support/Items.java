package co.edu.udea.canastaverde.application.support;

import co.edu.udea.canastaverde.application.dto.request.ItemRequest;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public final class Items {

    private Items() {
    }

    public static SortedMap<Long, Integer> agrupar(List<ItemRequest> items) {
        SortedMap<Long, Integer> agrupados = new TreeMap<>();
        items.forEach(item -> agrupados.merge(item.productoId(), item.cantidad(), Integer::sum));
        return agrupados;
    }
}

package co.edu.udea.canastaverde.domain.repository.specification;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class Filtros {

    private Filtros() {
    }

    public static <T> Specification<T> igual(String ruta, Object valor) {
        return valor == null ? Specification.unrestricted() : (root, query, cb) -> cb.equal(ruta(root, ruta), valor);
    }

    public static <T> Specification<T> distinto(String ruta, Object valor) {
        return (root, query, cb) -> cb.notEqual(ruta(root, ruta), valor);
    }

    public static <T> Specification<T> contiene(String texto, String... rutas) {
        if (texto == null || texto.isBlank()) {
            return Specification.unrestricted();
        }
        String patron = "%" + texto.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.or(Arrays.stream(rutas)
                .map(ruta -> cb.like(cb.lower(Filtros.<String>ruta(root, ruta)), patron))
                .toArray(Predicate[]::new));
    }

    public static <T, Y extends Comparable<? super Y>> Specification<T> desde(String ruta, Y valor) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(ruta(root, ruta), valor);
    }

    public static <T, Y extends Comparable<? super Y>> Specification<T> hasta(String ruta, Y valor) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(ruta(root, ruta), valor);
    }

    public static <T, Y extends Comparable<? super Y>> Specification<T> antesDe(String ruta, Y valor) {
        return (root, query, cb) -> cb.lessThan(ruta(root, ruta), valor);
    }

    public static <T> Specification<T> menorQueCampo(String ruta, String otraRuta) {
        return (root, query, cb) -> cb.lessThan(comparable(root, ruta), comparable(root, otraRuta));
    }

    public static <T> Specification<T> menorOIgualQueCampo(String ruta, String otraRuta) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(comparable(root, ruta), comparable(root, otraRuta));
    }

    public static <T> Specification<T> si(boolean condicion, Specification<T> especificacion) {
        return condicion ? especificacion : Specification.unrestricted();
    }

    private static Path<Comparable<Object>> comparable(Path<?> raiz, String ruta) {
        return ruta(raiz, ruta);
    }

    @SuppressWarnings("unchecked")
    private static <Y> Path<Y> ruta(Path<?> raiz, String ruta) {
        Path<?> actual = raiz;
        for (String atributo : ruta.split("[.]")) {
            actual = actual.get(atributo);
        }
        return (Path<Y>) actual;
    }
}

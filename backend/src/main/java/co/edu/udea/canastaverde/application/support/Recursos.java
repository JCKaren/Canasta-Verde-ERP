package co.edu.udea.canastaverde.application.support;

import co.edu.udea.canastaverde.domain.exception.ResourceNotFoundException;
import java.util.Optional;
import java.util.function.LongFunction;
import org.springframework.data.jpa.repository.JpaRepository;

public final class Recursos {

    private Recursos() {
    }

    public static <T> T obtener(JpaRepository<T, Long> repositorio, Long id, String recurso) {
        return obtener(repositorio::findById, id, recurso);
    }

    public static <T> T obtener(LongFunction<Optional<T>> consulta, Long id, String recurso) {
        return consulta.apply(id).orElseThrow(() -> new ResourceNotFoundException(recurso, id));
    }
}

package co.edu.udea.canastaverde.application.audit;

import co.edu.udea.canastaverde.application.service.BitacoraService;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.enums.ResultadoRegistro;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(AuditoriaAspect.ORDEN)
@RequiredArgsConstructor
public class AuditoriaAspect {

    static final int ORDEN = 0;

    private final BitacoraService bitacoraService;
    private final BusinessProperties properties;

    @Around("@annotation(auditable)")
    public Object auditar(ProceedingJoinPoint punto, Auditable auditable) throws Throwable {
        try {
            Object resultado = punto.proceed();
            registrar(auditable, describirExito(punto.getArgs(), resultado), ResultadoRegistro.EXITO);
            return resultado;
        } catch (RuntimeException e) {
            registrar(auditable, recortar(e.getMessage()), ResultadoRegistro.FALLO);
            throw e;
        }
    }

    private void registrar(Auditable auditable, String detalle, ResultadoRegistro resultado) {
        bitacoraService.registrar(TipoRegistro.OPERACION, auditable.accion(), auditable.entidad(), detalle, resultado);
    }

    private String describirExito(Object[] argumentos, Object resultado) {
        String identificadores = Arrays.stream(argumentos)
                .filter(Long.class::isInstance)
                .map(Object::toString)
                .collect(Collectors.joining(","));
        String idResultado = extraerId(resultado);
        String detalle = identificadores.isEmpty() ? "" : "parametros=" + identificadores + " ";
        return recortar(detalle + (idResultado == null ? "" : "id=" + idResultado)).trim();
    }

    private String extraerId(Object resultado) {
        if (resultado == null || !resultado.getClass().isRecord()) {
            return null;
        }
        return Arrays.stream(resultado.getClass().getRecordComponents())
                .filter(componente -> componente.getName().equals("id"))
                .findFirst()
                .map(componente -> leer(componente, resultado))
                .orElse(null);
    }

    private String leer(RecordComponent componente, Object registro) {
        try {
            return Objects.toString(componente.getAccessor().invoke(registro), null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        int maximo = properties.auditoria().longitudMaximaDetalle();
        return texto.length() > maximo ? texto.substring(0, maximo) : texto;
    }
}

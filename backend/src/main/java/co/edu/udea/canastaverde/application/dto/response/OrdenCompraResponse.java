package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.OrdenCompra;
import co.edu.udea.canastaverde.domain.entity.Usuario;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.entity.enums.OrigenOrden;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public record OrdenCompraResponse(Long id, Long proveedorId, String proveedor, Long sucursalId, String sucursal,
                                  LocalDateTime fechaCreacion, LocalDate fechaEsperada, LocalDate fechaRecepcion,
                                  EstadoOrden estado, OrigenOrden origen, BigDecimal total, String creadaPor,
                                  String aprobadaPor, boolean entregadaATiempo,
                                  List<DetalleOrdenResponse> detalles) {

    public static OrdenCompraResponse resumen(OrdenCompra orden) {
        return construir(orden, List.of());
    }

    public static OrdenCompraResponse detalle(OrdenCompra orden) {
        return construir(orden, orden.getDetalles().stream().map(DetalleOrdenResponse::from).toList());
    }

    private static OrdenCompraResponse construir(OrdenCompra orden, List<DetalleOrdenResponse> detalles) {
        return new OrdenCompraResponse(
                orden.getId(),
                orden.getProveedor().getId(),
                orden.getProveedor().getRazonSocial(),
                orden.getSucursal().getId(),
                orden.getSucursal().getNombre(),
                orden.getFechaCreacion(),
                orden.getFechaEsperada(),
                orden.getFechaRecepcion(),
                orden.getEstado(),
                orden.getOrigen(),
                orden.getTotal(),
                orden.getCreadaPor().getNombre(),
                Optional.ofNullable(orden.getAprobadaPor()).map(Usuario::getNombre).orElse(null),
                orden.entregadaATiempo(),
                detalles);
    }
}

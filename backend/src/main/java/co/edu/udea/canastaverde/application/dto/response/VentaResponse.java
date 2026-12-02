package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Cliente;
import co.edu.udea.canastaverde.domain.entity.Venta;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoVenta;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public record VentaResponse(Long id, LocalDateTime fecha, BigDecimal total, EstadoVenta estado, Long sucursalId,
                            String sucursal, Long clienteId, String cliente, String registradaPor,
                            List<DetalleVentaResponse> detalles, List<AlertaStockResponse> alertasGeneradas) {

    public static VentaResponse resumen(Venta venta) {
        return construir(venta, List.of(), List.of());
    }

    public static VentaResponse detalle(Venta venta) {
        return construir(venta, venta.getDetalles().stream().map(DetalleVentaResponse::from).toList(), List.of());
    }

    public static VentaResponse conAlertas(Venta venta, List<AlertaStockResponse> alertas) {
        return construir(venta, venta.getDetalles().stream().map(DetalleVentaResponse::from).toList(), alertas);
    }

    private static VentaResponse construir(Venta venta, List<DetalleVentaResponse> detalles,
                                           List<AlertaStockResponse> alertas) {
        Optional<Cliente> cliente = Optional.ofNullable(venta.getCliente());
        return new VentaResponse(
                venta.getId(),
                venta.getFecha(),
                venta.getTotal(),
                venta.getEstado(),
                venta.getSucursal().getId(),
                venta.getSucursal().getNombre(),
                cliente.map(Cliente::getId).orElse(null),
                cliente.map(Cliente::getNombre).orElse(null),
                venta.getUsuario().getNombre(),
                detalles,
                alertas);
    }
}

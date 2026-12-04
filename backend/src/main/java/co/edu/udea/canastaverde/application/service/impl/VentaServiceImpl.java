package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.VentaRequest;
import co.edu.udea.canastaverde.application.dto.response.AlertaStockResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.dto.response.VentaResponse;
import co.edu.udea.canastaverde.application.service.AlertaStockService;
import co.edu.udea.canastaverde.application.service.VentaService;
import co.edu.udea.canastaverde.application.support.Items;
import co.edu.udea.canastaverde.application.support.Periodo;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Cliente;
import co.edu.udea.canastaverde.domain.entity.DetalleVenta;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.entity.Venta;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoVenta;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.repository.ClienteRepository;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import co.edu.udea.canastaverde.domain.repository.UsuarioRepository;
import co.edu.udea.canastaverde.domain.repository.VentaRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import co.edu.udea.canastaverde.domain.security.CurrentUserProvider;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VentaServiceImpl implements VentaService {

    private static final String ENTIDAD = "Venta";

    private final VentaRepository ventaRepository;
    private final SucursalRepository sucursalRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final InventarioRepository inventarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlertaStockService alertaStockService;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final CurrentUserProvider currentUserProvider;
    private final PeriodoResolver periodoResolver;
    private final Clock clock;

    @Override
    @Transactional
    @Auditable(accion = "REGISTRAR", entidad = ENTIDAD)
    public VentaResponse registrar(VentaRequest request) {
        sucursalAccessPolicy.validar(request.sucursalId());
        Sucursal sucursal = Recursos.obtener(sucursalRepository, request.sucursalId(), "Sucursal");
        if (!sucursal.isActiva()) {
            throw new BusinessRuleException("La sucursal está inactiva");
        }
        Venta venta = Venta.builder()
                .fecha(LocalDateTime.now(clock))
                .sucursal(sucursal)
                .cliente(resolverCliente(request.clienteId()))
                .usuario(usuarioRepository.getReferenceById(currentUserProvider.actual().id()))
                .build();

        List<Inventario> afectados = new ArrayList<>();
        Items.agrupar(request.items()).forEach((productoId, cantidad) -> {
            Producto producto = Recursos.obtener(productoRepository, productoId, "Producto");
            if (!producto.isActivo()) {
                throw new BusinessRuleException("El producto '%s' está inactivo".formatted(producto.getNombre()));
            }
            Inventario inventario = bloquearInventario(productoId, sucursal);
            inventario.descontar(cantidad, LocalDateTime.now(clock));
            venta.agregarDetalle(producto, cantidad);
            afectados.add(inventario);
        });
        venta.confirmar();
        Venta guardada = ventaRepository.save(venta);

        List<AlertaStockResponse> alertas = afectados.stream()
                .map(alertaStockService::evaluar)
                .flatMap(Optional::stream)
                .map(alertaStockService::describir)
                .toList();
        return VentaResponse.conAlertas(guardada, alertas);
    }

    @Override
    @Transactional(readOnly = true)
    public VentaResponse obtener(Long id) {
        Venta venta = Recursos.obtener(ventaRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(venta.getSucursal().getId());
        return VentaResponse.detalle(venta);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponse<VentaResponse> buscar(Long sucursalId, Long clienteId, EstadoVenta estado,
                                                LocalDate desde, LocalDate hasta, Pageable pageable) {
        Periodo periodo = periodoResolver.ventas(desde, hasta);
        return PaginaResponse.from(
                ventaRepository.findAll(Specification.allOf(
                        Filtros.igual("sucursal.id", sucursalAccessPolicy.resolverFiltro(sucursalId)),
                        Filtros.igual("cliente.id", clienteId),
                        Filtros.igual("estado", estado),
                        Filtros.desde("fecha", periodo.inicio()),
                        Filtros.antesDe("fecha", periodo.finExclusivo())), pageable),
                VentaResponse::resumen);
    }

    @Override
    @Transactional
    @Auditable(accion = "ANULAR", entidad = ENTIDAD)
    public VentaResponse anular(Long id) {
        Venta venta = Recursos.obtener(ventaRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(venta.getSucursal().getId());
        venta.anular();
        venta.getDetalles().stream()
                .sorted(Comparator.comparing(detalle -> detalle.getProducto().getId()))
                .forEach(detalle -> devolver(detalle, venta.getSucursal()));
        return VentaResponse.detalle(venta);
    }

    private void devolver(DetalleVenta detalle, Sucursal sucursal) {
        bloquearInventario(detalle.getProducto().getId(), sucursal).reponer(detalle.getCantidad(), LocalDateTime.now(clock));
    }

    private Inventario bloquearInventario(Long productoId, Sucursal sucursal) {
        return inventarioRepository.findByProductoIdAndSucursalId(productoId, sucursal.getId())
                .orElseThrow(() -> new BusinessRuleException(
                        "El producto %d no está registrado en el inventario de %s".formatted(productoId,
                                sucursal.getNombre())));
    }

    private Cliente resolverCliente(Long clienteId) {
        return Stream.ofNullable(clienteId)
                .map(id -> Recursos.obtener(clienteRepository, id, "Cliente"))
                .findFirst()
                .orElse(null);
    }
}

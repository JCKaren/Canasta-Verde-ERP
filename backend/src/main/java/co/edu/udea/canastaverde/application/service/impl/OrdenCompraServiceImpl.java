package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.OrdenCompraRequest;
import co.edu.udea.canastaverde.application.dto.request.OrdenDesdeAlertaRequest;
import co.edu.udea.canastaverde.application.dto.request.RecepcionOrdenRequest;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.service.OrdenCompraService;
import co.edu.udea.canastaverde.application.support.Items;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.AlertaStock;
import co.edu.udea.canastaverde.domain.entity.DetalleOrden;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.OrdenCompra;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.entity.Proveedor;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.entity.Usuario;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.entity.enums.OrigenOrden;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.repository.AlertaStockRepository;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.OrdenCompraRepository;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.repository.ProveedorRepository;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import co.edu.udea.canastaverde.domain.repository.UsuarioRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import co.edu.udea.canastaverde.domain.security.CurrentUserProvider;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrdenCompraServiceImpl implements OrdenCompraService {

    private static final String ENTIDAD = "Orden de compra";

    private final OrdenCompraRepository ordenCompraRepository;
    private final ProveedorRepository proveedorRepository;
    private final SucursalRepository sucursalRepository;
    private final ProductoRepository productoRepository;
    private final InventarioRepository inventarioRepository;
    private final AlertaStockRepository alertaStockRepository;
    private final UsuarioRepository usuarioRepository;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final CurrentUserProvider currentUserProvider;
    private final BusinessProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public OrdenCompraResponse crear(OrdenCompraRequest request) {
        return crearConOrigen(request, OrigenOrden.MANUAL);
    }

    @Override
    @Transactional
    @Auditable(accion = "CREAR_DESDE_AGENTE", entidad = ENTIDAD)
    public OrdenCompraResponse crearDesdeAgente(OrdenCompraRequest request) {
        return crearConOrigen(request, OrigenOrden.AGENTE);
    }

    private OrdenCompraResponse crearConOrigen(OrdenCompraRequest request, OrigenOrden origen) {
        sucursalAccessPolicy.validar(request.sucursalId());
        Proveedor proveedor = proveedorActivo(Recursos.obtener(proveedorRepository, request.proveedorId(), "Proveedor"));
        Sucursal sucursal = sucursalActiva(request.sucursalId());
        OrdenCompra orden = nuevaOrden(proveedor, sucursal, request.fechaEsperada(), origen);
        Items.agrupar(request.items()).forEach((productoId, cantidad) ->
                orden.agregarDetalle(productoActivo(productoId), cantidad));
        return OrdenCompraResponse.detalle(ordenCompraRepository.save(orden));
    }

    @Override
    @Transactional
    @Auditable(accion = "CREAR_DESDE_ALERTA", entidad = ENTIDAD)
    public OrdenCompraResponse crearDesdeAlerta(Long alertaId, OrdenDesdeAlertaRequest request) {
        AlertaStock alerta = Recursos.obtener(alertaStockRepository::findDetalleById, alertaId, "Alerta de stock");
        Inventario inventario = alerta.getInventario();
        sucursalAccessPolicy.validar(inventario.getSucursal().getId());
        Producto producto = inventario.getProducto();
        Proveedor proveedor = proveedorActivo(producto.getProveedor());
        Optional<OrdenDesdeAlertaRequest> parametros = Optional.ofNullable(request);
        int cantidad = parametros.map(OrdenDesdeAlertaRequest::cantidad)
                .orElseGet(() -> inventario.cantidadSugeridaReposicion(properties.reposicion().factorStockMinimo()));
        LocalDate fechaEsperada = parametros.map(OrdenDesdeAlertaRequest::fechaEsperada).orElse(null);

        OrdenCompra orden = nuevaOrden(proveedor, inventario.getSucursal(), fechaEsperada, OrigenOrden.ALERTA);
        orden.agregarDetalle(producto, cantidad);
        OrdenCompra guardada = ordenCompraRepository.save(orden);
        alerta.atender(guardada);
        return OrdenCompraResponse.detalle(guardada);
    }

    @Override
    @Transactional
    @Auditable(accion = "APROBAR", entidad = ENTIDAD)
    public OrdenCompraResponse aprobar(Long id) {
        OrdenCompra orden = Recursos.obtener(ordenCompraRepository::findDetalleById, id, ENTIDAD);
        orden.aprobar(usuarioActual());
        return OrdenCompraResponse.detalle(orden);
    }

    @Override
    @Transactional
    @Auditable(accion = "RECIBIR", entidad = ENTIDAD)
    public OrdenCompraResponse recibir(Long id, RecepcionOrdenRequest request) {
        OrdenCompra orden = Recursos.obtener(ordenCompraRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(orden.getSucursal().getId());
        LocalDate fecha = Optional.ofNullable(request)
                .map(RecepcionOrdenRequest::fechaRecepcion)
                .orElseGet(() -> LocalDate.now(clock));
        orden.recibir(fecha);
        orden.getDetalles().stream()
                .sorted(Comparator.comparing(detalle -> detalle.getProducto().getId()))
                .forEach(detalle -> reponer(detalle, orden.getSucursal()));
        return OrdenCompraResponse.detalle(orden);
    }

    @Override
    @Transactional
    @Auditable(accion = "CANCELAR", entidad = ENTIDAD)
    public OrdenCompraResponse cancelar(Long id) {
        OrdenCompra orden = Recursos.obtener(ordenCompraRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(orden.getSucursal().getId());
        orden.cancelar();
        return OrdenCompraResponse.detalle(orden);
    }

    @Override
    @Transactional(readOnly = true)
    public OrdenCompraResponse obtener(Long id) {
        OrdenCompra orden = Recursos.obtener(ordenCompraRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(orden.getSucursal().getId());
        return OrdenCompraResponse.detalle(orden);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponse<OrdenCompraResponse> buscar(EstadoOrden estado, Long proveedorId, Long sucursalId,
                                                      Pageable pageable) {
        return PaginaResponse.from(
                ordenCompraRepository.findAll(Specification.allOf(
                        Filtros.igual("estado", estado),
                        Filtros.igual("proveedor.id", proveedorId),
                        Filtros.igual("sucursal.id", sucursalAccessPolicy.resolverFiltro(sucursalId))), pageable),
                OrdenCompraResponse::resumen);
    }

    private OrdenCompra nuevaOrden(Proveedor proveedor, Sucursal sucursal, LocalDate fechaEsperada,
                                   OrigenOrden origen) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate esperada = Optional.ofNullable(fechaEsperada)
                .orElseGet(() -> ahora.toLocalDate().plusDays(proveedor.getTiempoEntregaDias()));
        return OrdenCompra.builder()
                .proveedor(proveedor)
                .sucursal(sucursal)
                .fechaCreacion(ahora)
                .fechaEsperada(esperada)
                .origen(origen)
                .creadaPor(usuarioActual())
                .build();
    }

    private void reponer(DetalleOrden detalle, Sucursal sucursal) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        Inventario inventario = inventarioRepository
                .findByProductoIdAndSucursalId(detalle.getProducto().getId(), sucursal.getId())
                .orElseGet(() -> inventarioRepository.save(Inventario.builder()
                        .producto(detalle.getProducto())
                        .sucursal(sucursal)
                        .fechaActualizacion(ahora)
                        .build()));
        inventario.reponer(detalle.getCantidad(), ahora);
    }

    private Usuario usuarioActual() {
        return usuarioRepository.getReferenceById(currentUserProvider.actual().id());
    }

    private Sucursal sucursalActiva(Long sucursalId) {
        Sucursal sucursal = Recursos.obtener(sucursalRepository, sucursalId, "Sucursal");
        if (!sucursal.isActiva()) {
            throw new BusinessRuleException("La sucursal está inactiva");
        }
        return sucursal;
    }

    private Proveedor proveedorActivo(Proveedor proveedor) {
        if (!proveedor.isActivo()) {
            throw new BusinessRuleException("El proveedor '%s' está inactivo".formatted(proveedor.getRazonSocial()));
        }
        return proveedor;
    }

    private Producto productoActivo(Long productoId) {
        Producto producto = Recursos.obtener(productoRepository, productoId, "Producto");
        if (!producto.isActivo()) {
            throw new BusinessRuleException("El producto '%s' está inactivo".formatted(producto.getNombre()));
        }
        return producto;
    }
}

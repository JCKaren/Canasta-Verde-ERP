package co.edu.udea.canastaverde.application.service.impl;

import java.time.LocalDateTime;
import java.time.Clock;
import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.InventarioRequest;
import co.edu.udea.canastaverde.application.dto.request.StockMinimoRequest;
import co.edu.udea.canastaverde.application.dto.response.InventarioResponse;
import co.edu.udea.canastaverde.application.service.AlertaStockService;
import co.edu.udea.canastaverde.application.service.InventarioService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventarioServiceImpl implements InventarioService {

    private static final String ENTIDAD = "Inventario";

    private final InventarioRepository inventarioRepository;
    private final ProductoRepository productoRepository;
    private final SucursalRepository sucursalRepository;
    private final AlertaStockService alertaStockService;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final Clock clock;

    @Override
    @Transactional
    @Auditable(accion = "REGISTRAR", entidad = ENTIDAD)
    public InventarioResponse registrar(InventarioRequest request) {
        sucursalAccessPolicy.validar(request.sucursalId());
        Producto producto = Recursos.obtener(productoRepository::findDetalleById, request.productoId(), "Producto");
        Sucursal sucursal = Recursos.obtener(sucursalRepository, request.sucursalId(), "Sucursal");
        if (!producto.isActivo() || !sucursal.isActiva()) {
            throw new BusinessRuleException("El producto y la sucursal deben estar activos");
        }
        if (inventarioRepository.existsByProductoIdAndSucursalId(producto.getId(), sucursal.getId())) {
            throw new DuplicateResourceException(ENTIDAD, "producto y sucursal",
                    producto.getCodigo() + " / " + sucursal.getNombre());
        }
        Inventario inventario = inventarioRepository.save(Inventario.builder()
                .producto(producto)
                .sucursal(sucursal)
                .stockActual(request.stockInicial())
                .stockMinimo(request.stockMinimo())
                .fechaActualizacion(LocalDateTime.now(clock))
                .build());
        alertaStockService.evaluar(inventario);
        return InventarioResponse.from(inventario);
    }

    @Override
    @Transactional(readOnly = true)
    public InventarioResponse obtener(Long id) {
        Inventario inventario = Recursos.obtener(inventarioRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(inventario.getSucursal().getId());
        return InventarioResponse.from(inventario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventarioResponse> buscar(Long sucursalId, Long categoriaId, boolean soloBajoMinimo, String texto) {
        return inventarioRepository.findAll(Specification.allOf(
                        Filtros.igual("sucursal.id", sucursalAccessPolicy.resolverFiltro(sucursalId)),
                        Filtros.igual("producto.categoria.id", categoriaId),
                        Filtros.si(soloBajoMinimo, Filtros.menorQueCampo("stockActual", "stockMinimo")),
                        Filtros.contiene(texto, "producto.nombre", "producto.codigo")),
                Sort.by("sucursal.nombre", "producto.nombre")).stream()
                .map(InventarioResponse::from)
                .toList();
    }

    @Override
    @Transactional
    @Auditable(accion = "CONFIGURAR_STOCK_MINIMO", entidad = ENTIDAD)
    public InventarioResponse configurarStockMinimo(Long id, StockMinimoRequest request) {
        Inventario inventario = Recursos.obtener(inventarioRepository::findDetalleById, id, ENTIDAD);
        sucursalAccessPolicy.validar(inventario.getSucursal().getId());
        inventario.configurarStockMinimo(request.stockMinimo(), LocalDateTime.now(clock));
        alertaStockService.evaluar(inventario);
        return InventarioResponse.from(inventario);
    }
}

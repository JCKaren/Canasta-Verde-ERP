package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.ProductoRequest;
import co.edu.udea.canastaverde.application.dto.response.ProductoResponse;
import co.edu.udea.canastaverde.application.service.ProductoService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.entity.Proveedor;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.CategoriaRepository;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.repository.ProveedorRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductoServiceImpl implements ProductoService {

    private static final String ENTIDAD = "Producto";

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProveedorRepository proveedorRepository;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public ProductoResponse crear(ProductoRequest request) {
        if (productoRepository.existsByCodigoIgnoreCase(request.codigo())) {
            throw new DuplicateResourceException(ENTIDAD, "código", request.codigo());
        }
        Producto producto = new Producto();
        producto.setActivo(true);
        aplicar(producto, request);
        return ProductoResponse.from(productoRepository.save(producto));
    }

    @Override
    @Transactional
    @Auditable(accion = "ACTUALIZAR", entidad = ENTIDAD)
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = Recursos.obtener(productoRepository::findDetalleById, id, ENTIDAD);
        if (productoRepository.existsByCodigoIgnoreCaseAndIdNot(request.codigo(), id)) {
            throw new DuplicateResourceException(ENTIDAD, "código", request.codigo());
        }
        aplicar(producto, request);
        return ProductoResponse.from(producto);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.from(Recursos.obtener(productoRepository::findDetalleById, id, ENTIDAD));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponse> buscar(Long categoriaId, Long proveedorId, Boolean activo, String texto) {
        return productoRepository.findAll(Specification.allOf(
                        Filtros.igual("categoria.id", categoriaId),
                        Filtros.igual("proveedor.id", proveedorId),
                        Filtros.igual("activo", activo),
                        Filtros.contiene(texto, "nombre", "codigo")),
                Sort.by("nombre")).stream()
                .map(ProductoResponse::from)
                .toList();
    }

    @Override
    @Transactional
    @Auditable(accion = "CAMBIAR_ESTADO", entidad = ENTIDAD)
    public ProductoResponse cambiarEstado(Long id, boolean activo) {
        Producto producto = Recursos.obtener(productoRepository::findDetalleById, id, ENTIDAD);
        producto.setActivo(activo);
        return ProductoResponse.from(producto);
    }

    private void aplicar(Producto producto, ProductoRequest request) {
        Proveedor proveedor = Recursos.obtener(proveedorRepository, request.proveedorId(), "Proveedor");
        if (!proveedor.isActivo()) {
            throw new BusinessRuleException("El proveedor seleccionado está inactivo");
        }
        producto.setCodigo(request.codigo().trim().toUpperCase(Locale.ROOT));
        producto.setNombre(request.nombre().trim());
        producto.setCategoria(Recursos.obtener(categoriaRepository, request.categoriaId(), "Categoría"));
        producto.setProveedor(proveedor);
        producto.setCostoUnitario(request.costoUnitario());
        producto.setPrecioVenta(request.precioVenta());
        producto.setImagenUrl(request.imagenUrl() == null || request.imagenUrl().isBlank() ? null : request.imagenUrl().trim());
        producto.validarPrecio();
    }
}

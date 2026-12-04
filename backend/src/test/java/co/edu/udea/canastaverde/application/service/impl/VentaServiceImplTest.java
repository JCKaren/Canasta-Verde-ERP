package co.edu.udea.canastaverde.application.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import co.edu.udea.canastaverde.application.dto.request.ItemRequest;
import co.edu.udea.canastaverde.application.dto.request.VentaRequest;
import co.edu.udea.canastaverde.application.dto.response.AlertaStockResponse;
import co.edu.udea.canastaverde.application.dto.response.VentaResponse;
import co.edu.udea.canastaverde.application.service.AlertaStockService;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.entity.AlertaStock;
import co.edu.udea.canastaverde.domain.entity.Categoria;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.entity.Usuario;
import co.edu.udea.canastaverde.domain.entity.Venta;
import co.edu.udea.canastaverde.domain.entity.enums.Rol;
import co.edu.udea.canastaverde.domain.exception.BranchAccessDeniedException;
import co.edu.udea.canastaverde.domain.exception.InsufficientStockException;
import co.edu.udea.canastaverde.domain.repository.ClienteRepository;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import co.edu.udea.canastaverde.domain.repository.UsuarioRepository;
import co.edu.udea.canastaverde.domain.repository.VentaRepository;
import co.edu.udea.canastaverde.domain.security.CurrentUserProvider;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import co.edu.udea.canastaverde.domain.security.UsuarioAutenticado;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VentaServiceImplTest {

    private static final Long SUCURSAL_ID = 1L;
    private static final Long PRODUCTO_ID = 10L;

    @Mock
    private VentaRepository ventaRepository;
    @Mock
    private SucursalRepository sucursalRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private InventarioRepository inventarioRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private AlertaStockService alertaStockService;
    @Mock
    private SucursalAccessPolicy sucursalAccessPolicy;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Mock
    private PeriodoResolver periodoResolver;

    private VentaServiceImpl ventaService;
    private Sucursal sucursal;
    private Producto producto;

    @BeforeEach
    void configurar() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneId.of("America/Bogota"));
        ventaService = new VentaServiceImpl(ventaRepository, sucursalRepository, clienteRepository,
                productoRepository, inventarioRepository, usuarioRepository, alertaStockService,
                sucursalAccessPolicy, currentUserProvider, periodoResolver, clock);
        sucursal = Sucursal.builder().id(SUCURSAL_ID).nombre("Laureles").activa(true).build();
        producto = Producto.builder()
                .id(PRODUCTO_ID)
                .codigo("LAC-001")
                .nombre("Leche entera 1 L")
                .categoria(Categoria.builder().id(1L).nombre("Lácteos").build())
                .costoUnitario(new BigDecimal("3200"))
                .precioVenta(new BigDecimal("4300"))
                .activo(true)
                .build();
    }

    private Inventario inventario(int stock) {
        return Inventario.builder().id(5L).producto(producto).sucursal(sucursal).stockActual(stock).stockMinimo(10)
                .build();
    }

    private VentaRequest solicitud(int... cantidades) {
        List<ItemRequest> items = java.util.Arrays.stream(cantidades)
                .mapToObj(cantidad -> new ItemRequest(PRODUCTO_ID, cantidad))
                .toList();
        return new VentaRequest(SUCURSAL_ID, null, items);
    }

    private void prepararContexto(Inventario inventario) {
        when(sucursalRepository.findById(SUCURSAL_ID)).thenReturn(Optional.of(sucursal));
        when(currentUserProvider.actual()).thenReturn(
                new UsuarioAutenticado(7L, "cajero@test", "Cajero", Rol.CAJERO, SUCURSAL_ID));
        when(usuarioRepository.getReferenceById(7L)).thenReturn(Usuario.builder().id(7L).nombre("Cajero").build());
        when(productoRepository.findById(PRODUCTO_ID)).thenReturn(Optional.of(producto));
        when(inventarioRepository.findByProductoIdAndSucursalId(PRODUCTO_ID, SUCURSAL_ID))
                .thenReturn(Optional.of(inventario));
    }

    @Test
    void registrarAgrupaLineasDescuentaStockYGeneraAlerta() {
        Inventario inventario = inventario(12);
        prepararContexto(inventario);
        when(ventaRepository.save(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        AlertaStock alerta = AlertaStock.generarPara(inventario, LocalDateTime.of(2026, 12, 1, 10, 0));
        when(alertaStockService.evaluar(inventario)).thenReturn(Optional.of(alerta));
        when(alertaStockService.describir(alerta)).thenReturn(AlertaStockResponse.from(alerta, 2));

        VentaResponse respuesta = ventaService.registrar(solicitud(2, 3));

        assertThat(inventario.getStockActual()).isEqualTo(7);
        assertThat(respuesta.detalles()).hasSize(1);
        assertThat(respuesta.detalles().getFirst().cantidad()).isEqualTo(5);
        assertThat(respuesta.total()).isEqualByComparingTo("21500");
        assertThat(respuesta.alertasGeneradas()).hasSize(1);
    }

    @Test
    void registrarSinStockSuficienteNoGuardaLaVenta() {
        prepararContexto(inventario(2));

        assertThatThrownBy(() -> ventaService.registrar(solicitud(3)))
                .isInstanceOf(InsufficientStockException.class);
        verify(ventaRepository, never()).save(any());
    }

    @Test
    void registrarEnSucursalNoAutorizadaEsRechazado() {
        doThrow(new BranchAccessDeniedException(SUCURSAL_ID)).when(sucursalAccessPolicy).validar(SUCURSAL_ID);

        assertThatThrownBy(() -> ventaService.registrar(solicitud(1)))
                .isInstanceOf(BranchAccessDeniedException.class);
        verify(inventarioRepository, never()).findByProductoIdAndSucursalId(any(), any());
    }
}

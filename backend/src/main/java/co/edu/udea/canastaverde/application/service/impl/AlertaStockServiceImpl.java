package co.edu.udea.canastaverde.application.service.impl;

import java.time.LocalDateTime;
import java.time.Clock;
import co.edu.udea.canastaverde.application.dto.response.AlertaStockResponse;
import co.edu.udea.canastaverde.application.service.AlertaStockService;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.AlertaStock;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoAlerta;
import co.edu.udea.canastaverde.domain.repository.AlertaStockRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AlertaStockServiceImpl implements AlertaStockService {

    private final AlertaStockRepository alertaStockRepository;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final BusinessProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public Optional<AlertaStock> evaluar(Inventario inventario) {
        if (!inventario.estaBajoMinimo() || alertaStockRepository.existsByInventarioIdAndEstado(inventario.getId(), EstadoAlerta.ABIERTA)) {
            return Optional.empty();
        }
        return Optional.of(alertaStockRepository.save(AlertaStock.generarPara(inventario, LocalDateTime.now(clock))));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlertaStockResponse> buscar(EstadoAlerta estado, Long sucursalId) {
        return alertaStockRepository.findAll(Specification.allOf(
                        Filtros.igual("estado", estado),
                        Filtros.igual("inventario.sucursal.id", sucursalAccessPolicy.resolverFiltro(sucursalId))),
                Sort.by(Sort.Direction.DESC, "fecha")).stream()
                .map(this::describir)
                .toList();
    }

    @Override
    public AlertaStockResponse describir(AlertaStock alerta) {
        return AlertaStockResponse.from(alerta, properties.reposicion().factorStockMinimo());
    }
}

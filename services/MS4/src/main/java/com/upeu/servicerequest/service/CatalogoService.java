package com.upeu.servicerequest.service;

import com.upeu.servicerequest.dto.request.ActualizarCategoriaServicioRequest;
import com.upeu.servicerequest.dto.request.ActualizarServicioCatalogoRequest;
import com.upeu.servicerequest.dto.request.CrearCategoriaServicioRequest;
import com.upeu.servicerequest.dto.request.CrearServicioCatalogoRequest;
import com.upeu.servicerequest.dto.response.CategoriaServicioResponse;
import com.upeu.servicerequest.dto.response.ServicioCatalogoResponse;
import com.upeu.servicerequest.entity.CategoriaServicio;
import com.upeu.servicerequest.entity.ServicioCatalogo;
import com.upeu.servicerequest.repository.CategoriaServicioRepository;
import com.upeu.servicerequest.repository.ServicioCatalogoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CatalogoService {
    private final CategoriaServicioRepository categoriaServicioRepository;
    private final ServicioCatalogoRepository servicioCatalogoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaServicioResponse> listarCategorias() {
        return categoriaServicioRepository.findByActivoTrueOrderByNombreAsc().stream()
                .map(categoria -> toCategoriaResponse(categoria, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoriaServicioResponse> listarCategoriasAdmin() {
        return categoriaServicioRepository.findAllByOrderByNombreAsc().stream()
                .map(categoria -> toCategoriaResponse(categoria, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ServicioCatalogoResponse> listarServicios(Long categoriaId) {
        return servicioCatalogoRepository.findByCategoriaIdAndActivoTrueOrderByNombreAsc(categoriaId)
                .stream()
                .map(this::toServicioResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ServicioCatalogoResponse> listarServiciosAdmin(Long categoriaId) {
        return servicioCatalogoRepository.findByCategoriaIdOrderByNombreAsc(categoriaId)
                .stream()
                .map(this::toServicioResponse)
                .toList();
    }

    @Transactional
    public CategoriaServicioResponse crearCategoria(CrearCategoriaServicioRequest request) {
        String codigo = normalizarCodigo(request.codigo(), request.nombre());
        validarCodigoCategoriaDisponible(codigo, null);

        CategoriaServicio categoria = CategoriaServicio.builder()
                .codigo(codigo)
                .nombre(request.nombre().trim())
                .descripcion(limpiar(request.descripcion()))
                .activo(request.activo() == null || request.activo())
                .servicios(new ArrayList<>())
                .build();

        CategoriaServicio guardada = categoriaServicioRepository.save(categoria);
        return categoriaServicioRepository.findWithServiciosById(guardada.getId())
                .map(item -> toCategoriaResponse(item, false))
                .orElseGet(() -> toCategoriaResponse(guardada, false));
    }

    @Transactional
    public CategoriaServicioResponse actualizarCategoria(Long categoriaId, ActualizarCategoriaServicioRequest request) {
        CategoriaServicio categoria = obtenerCategoria(categoriaId);
        String codigo = normalizarCodigo(request.codigo(), request.nombre());
        validarCodigoCategoriaDisponible(codigo, categoriaId);

        categoria.setCodigo(codigo);
        categoria.setNombre(request.nombre().trim());
        categoria.setDescripcion(limpiar(request.descripcion()));
        categoria.setActivo(request.activo() == null || request.activo());

        CategoriaServicio guardada = categoriaServicioRepository.save(categoria);
        return categoriaServicioRepository.findWithServiciosById(guardada.getId())
                .map(item -> toCategoriaResponse(item, false))
                .orElseGet(() -> toCategoriaResponse(guardada, false));
    }

    @Transactional
    public void desactivarCategoria(Long categoriaId) {
        CategoriaServicio categoria = obtenerCategoria(categoriaId);
        categoria.setActivo(false);
        categoria.getServicios().forEach(servicio -> servicio.setActivo(false));
        categoriaServicioRepository.save(categoria);
    }

    @Transactional
    public ServicioCatalogoResponse crearServicio(Long categoriaId, CrearServicioCatalogoRequest request) {
        CategoriaServicio categoria = obtenerCategoria(categoriaId);
        String codigo = normalizarCodigo(request.codigo(), request.nombre());
        validarCodigoServicioDisponible(codigo, null);

        ServicioCatalogo servicio = ServicioCatalogo.builder()
                .categoria(categoria)
                .codigo(codigo)
                .nombre(request.nombre().trim())
                .descripcion(limpiar(request.descripcion()))
                .precioBaseReferencial(request.precioBaseReferencial() == null ? BigDecimal.ZERO : request.precioBaseReferencial())
                .requiereFoto(request.requiereFoto() != null && request.requiereFoto())
                .activo(request.activo() == null || request.activo())
                .build();

        return toServicioResponse(servicioCatalogoRepository.save(servicio));
    }

    @Transactional
    public ServicioCatalogoResponse actualizarServicio(Long categoriaId, Long servicioId, ActualizarServicioCatalogoRequest request) {
        obtenerCategoria(categoriaId);
        ServicioCatalogo servicio = servicioCatalogoRepository.findById(servicioId)
                .filter(item -> item.getCategoria() != null && item.getCategoria().getId().equals(categoriaId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado en la categoria"));
        String codigo = normalizarCodigo(request.codigo(), request.nombre());
        validarCodigoServicioDisponible(codigo, servicioId);

        servicio.setCodigo(codigo);
        servicio.setNombre(request.nombre().trim());
        servicio.setDescripcion(limpiar(request.descripcion()));
        servicio.setPrecioBaseReferencial(request.precioBaseReferencial() == null ? BigDecimal.ZERO : request.precioBaseReferencial());
        servicio.setRequiereFoto(request.requiereFoto() != null && request.requiereFoto());
        servicio.setActivo(request.activo() == null || request.activo());

        return toServicioResponse(servicioCatalogoRepository.save(servicio));
    }

    @Transactional
    public void desactivarServicio(Long categoriaId, Long servicioId) {
        obtenerCategoria(categoriaId);
        ServicioCatalogo servicio = servicioCatalogoRepository.findById(servicioId)
                .filter(item -> item.getCategoria() != null && item.getCategoria().getId().equals(categoriaId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado en la categoria"));
        servicio.setActivo(false);
        servicioCatalogoRepository.save(servicio);
    }

    private CategoriaServicio obtenerCategoria(Long categoriaId) {
        return categoriaServicioRepository.findWithServiciosById(categoriaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria no encontrada"));
    }

    private void validarCodigoCategoriaDisponible(String codigo, Long categoriaIdActual) {
        categoriaServicioRepository.findByCodigoIgnoreCase(codigo).ifPresent(existente -> {
            if (categoriaIdActual == null || !existente.getId().equals(categoriaIdActual)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoria con ese codigo");
            }
        });
    }

    private void validarCodigoServicioDisponible(String codigo, Long servicioIdActual) {
        servicioCatalogoRepository.findByCodigoIgnoreCase(codigo).ifPresent(existente -> {
            if (servicioIdActual == null || !existente.getId().equals(servicioIdActual)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un servicio con ese codigo");
            }
        });
    }

    private CategoriaServicioResponse toCategoriaResponse(CategoriaServicio categoria, boolean soloActivos) {
        List<ServicioCatalogo> serviciosCategoria = categoria.getServicios() == null ? List.of() : categoria.getServicios();
        List<ServicioCatalogoResponse> servicios = serviciosCategoria.stream()
                .filter(servicio -> !soloActivos || Boolean.TRUE.equals(servicio.getActivo()))
                .map(this::toServicioResponse)
                .toList();

        return CategoriaServicioResponse.builder()
                .id(categoria.getId())
                .codigo(categoria.getCodigo())
                .nombre(categoria.getNombre())
                .descripcion(categoria.getDescripcion())
                .activo(categoria.getActivo())
                .servicios(servicios)
                .build();
    }

    private ServicioCatalogoResponse toServicioResponse(ServicioCatalogo servicio) {
        return ServicioCatalogoResponse.builder()
                .id(servicio.getId())
                .categoriaId(servicio.getCategoria() == null ? null : servicio.getCategoria().getId())
                .codigo(servicio.getCodigo())
                .nombre(servicio.getNombre())
                .descripcion(servicio.getDescripcion())
                .precioBaseReferencial(servicio.getPrecioBaseReferencial())
                .requiereFoto(servicio.getRequiereFoto())
                .activo(servicio.getActivo())
                .build();
    }

    private String normalizarCodigo(String codigo, String fallback) {
        String base = (codigo == null || codigo.isBlank()) ? fallback : codigo;
        String sinAcentos = Normalizer.normalize(base, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String normalizado = sinAcentos.toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (normalizado.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El codigo no puede quedar vacio");
        }
        return normalizado;
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}

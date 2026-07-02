package com.upeu.user.service;

import com.upeu.user.dto.request.ClienteRequest;
import com.upeu.user.dto.request.ClienteDireccionRequest;
import com.upeu.user.dto.request.ClientePreferenciaRequest;
import com.upeu.user.dto.response.ClienteDireccionResponse;
import com.upeu.user.dto.response.ClientePreferenciaResponse;
import com.upeu.user.dto.response.ClienteResponse;
import com.upeu.user.dto.response.TecnicoFavoritoResponse;
import com.upeu.user.entity.Cliente;
import com.upeu.user.entity.ClienteDireccion;
import com.upeu.user.entity.ClientePreferencia;
import com.upeu.user.entity.ClienteTecnicoFavorito;
import com.upeu.user.repository.ClienteDireccionRepository;
import com.upeu.user.repository.ClientePreferenciaRepository;
import com.upeu.user.repository.ClienteRepository;
import com.upeu.user.repository.ClienteTecnicoFavoritoRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {
    private final ClienteRepository clienteRepository;
    private final ClienteDireccionRepository clienteDireccionRepository;
    private final ClientePreferenciaRepository clientePreferenciaRepository;
    private final ClienteTecnicoFavoritoRepository clienteTecnicoFavoritoRepository;

    @Transactional(readOnly = true)
    public List<Long> listarAuthUserIds() {
        return clienteRepository.findAll().stream()
                .map(Cliente::getAuthUserId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TecnicoFavoritoResponse> listarTecnicosFavoritos() {
        Long authUserId = requireCurrentAuthUserId();
        return clienteTecnicoFavoritoRepository.findByClienteAuthUserIdOrderByCreatedAtDesc(authUserId).stream()
                .map(this::toFavoritoResponse)
                .toList();
    }

    @Transactional
    public TecnicoFavoritoResponse agregarTecnicoFavorito(Long tecnicoId) {
        Long authUserId = requireCurrentAuthUserId();
        Cliente cliente = ensureClienteByAuthUserId(authUserId);
        return clienteTecnicoFavoritoRepository.findByClienteAuthUserIdAndTecnicoId(authUserId, tecnicoId)
                .map(this::toFavoritoResponse)
                .orElseGet(() -> toFavoritoResponse(clienteTecnicoFavoritoRepository.save(
                        ClienteTecnicoFavorito.builder()
                                .cliente(cliente)
                                .tecnicoId(tecnicoId)
                                .createdAt(Instant.now())
                                .build())));
    }

    @Transactional
    public void quitarTecnicoFavorito(Long tecnicoId) {
        Long authUserId = requireCurrentAuthUserId();
        clienteTecnicoFavoritoRepository.findByClienteAuthUserIdAndTecnicoId(authUserId, tecnicoId)
                .ifPresent(clienteTecnicoFavoritoRepository::delete);
    }

    private Long requireCurrentAuthUserId() {
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        return authUserId;
    }

    private TecnicoFavoritoResponse toFavoritoResponse(ClienteTecnicoFavorito favorito) {
        return TecnicoFavoritoResponse.builder()
                .id(favorito.getId())
                .tecnicoId(favorito.getTecnicoId())
                .createdAt(favorito.getCreatedAt())
                .build();
    }

    @Transactional
    public ClienteResponse crear(@Valid ClienteRequest request) {
        validateIdentityUniqueness(request, null);
        String email = normalizeEmail(request);
        if (clienteRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ya registrado");
        }
        Cliente cliente = Cliente.builder()
                .createdAt(Instant.now())
                .updatedAt(null)
                .build();
        syncCliente(cliente, request, true);
        return toResponse(clienteRepository.save(cliente));
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return clienteRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        enforceClienteOwnershipByClienteId(id);
        return clienteRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtenerPorAuthUserId(Long authUserId) {
        return toResponse(ensureClienteByAuthUserId(authUserId));
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtenerMiPerfil() {
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        return toResponse(ensureClienteByAuthUserId(authUserId));
    }

    @Transactional
    public ClienteResponse actualizar(Long id, @Valid ClienteRequest request) {
        enforceClienteOwnershipByClienteId(id);
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        validateIdentityUniqueness(request, id);
        syncCliente(cliente, request, false);
        cliente.setUpdatedAt(Instant.now());
        return toResponse(clienteRepository.save(cliente));
    }

    @Transactional
    public ClienteResponse actualizarMiPerfil(@Valid ClienteRequest request) {
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        Cliente cliente = ensureClienteByAuthUserId(authUserId);
        validateIdentityUniqueness(request, cliente.getId());
        syncCliente(cliente, request, false);
        cliente.setUpdatedAt(Instant.now());
        return toResponse(clienteRepository.save(cliente));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!clienteRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado");
        }
        clienteRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<ClienteDireccionResponse> listarDirecciones(Long clienteId) {
        enforceClienteOwnershipByClienteId(clienteId);
        ensureCliente(clienteId);
        return clienteDireccionRepository.findByClienteIdOrderByEsPrincipalDescIdAsc(clienteId)
                .stream()
                .map(this::toDireccionResponse)
                .toList();
    }

    @Transactional
    public ClienteDireccionResponse agregarDireccion(Long clienteId, @Valid ClienteDireccionRequest request) {
        enforceClienteOwnershipByClienteId(clienteId);
        Cliente cliente = ensureCliente(clienteId);
        if (request.getEsPrincipal()) {
            resetDireccionPrincipal(clienteId);
        }
        ClienteDireccion direccion = mapDireccion(request);
        direccion.setCliente(cliente);
        direccion.setCreatedAt(Instant.now());
        direccion.setUpdatedAt(null);
        ClienteDireccion saved = clienteDireccionRepository.save(direccion);
        refreshDireccionResumen(cliente);
        clienteRepository.save(cliente);
        return toDireccionResponse(saved);
    }

    @Transactional
    public ClienteDireccionResponse actualizarDireccion(Long clienteId, Long direccionId, @Valid ClienteDireccionRequest request) {
        enforceClienteOwnershipByClienteId(clienteId);
        ClienteDireccion direccion = clienteDireccionRepository.findByIdAndClienteId(direccionId, clienteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Direccion no encontrada"));
        if (request.getEsPrincipal()) {
            resetDireccionPrincipal(clienteId);
        }
        applyDireccion(direccion, request);
        direccion.setUpdatedAt(Instant.now());
        ClienteDireccion saved = clienteDireccionRepository.save(direccion);
        refreshDireccionResumen(direccion.getCliente());
        clienteRepository.save(direccion.getCliente());
        return toDireccionResponse(saved);
    }

    @Transactional
    public void eliminarDireccion(Long clienteId, Long direccionId) {
        enforceClienteOwnershipByClienteId(clienteId);
        ClienteDireccion direccion = clienteDireccionRepository.findByIdAndClienteId(direccionId, clienteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Direccion no encontrada"));
        Cliente cliente = direccion.getCliente();
        clienteDireccionRepository.delete(direccion);
        refreshDireccionResumen(cliente);
        clienteRepository.save(cliente);
    }

    @Transactional(readOnly = true)
    public ClientePreferenciaResponse obtenerPreferencias(Long clienteId) {
        enforceClienteOwnershipByClienteId(clienteId);
        ensureCliente(clienteId);
        return clientePreferenciaRepository.findByClienteId(clienteId)
                .map(this::toPreferenciaResponse)
                .orElse(ClientePreferenciaResponse.builder()
                        .clienteId(clienteId)
                        .idioma("es")
                        .aceptaTerminos(false)
                        .notificacionesPush(true)
                        .build());
    }

    @Transactional
    public ClientePreferenciaResponse actualizarPreferencias(Long clienteId, @Valid ClientePreferenciaRequest request) {
        enforceClienteOwnershipByClienteId(clienteId);
        Cliente cliente = ensureCliente(clienteId);
        ClientePreferencia preferencia = clientePreferenciaRepository.findByClienteId(clienteId)
                .orElseGet(() -> ClientePreferencia.builder()
                        .cliente(cliente)
                        .createdAt(Instant.now())
                        .build());
        preferencia.setCliente(cliente);
        preferencia.setIdioma(request.getIdioma());
        preferencia.setAceptaTerminos(request.getAceptaTerminos());
        preferencia.setNotificacionesPush(request.getNotificacionesPush());
        preferencia.setUpdatedAt(Instant.now());
        cliente.setPreferencia(preferencia);
        return toPreferenciaResponse(clientePreferenciaRepository.save(preferencia));
    }

    private void syncCliente(Cliente cliente, ClienteRequest request, boolean isNew) {
        String nombres = normalizeBlank(request.getNombres());
        String apellidos = normalizeBlank(request.getApellidos());
        String nombreCompleto = normalizeBlank(request.getNombre());
        String email = normalizeEmail(request);

        if (nombreCompleto == null && nombres != null) {
            nombreCompleto = buildNombreCompleto(nombres, apellidos);
        }
        if (nombres == null && nombreCompleto != null) {
            String[] split = splitNombre(nombreCompleto);
            nombres = split[0];
            apellidos = apellidos == null ? split[1] : apellidos;
        }

        cliente.setAuthUserId(request.getAuthUserId() != null ? request.getAuthUserId() : cliente.getAuthUserId());
        cliente.setNombre(nombreCompleto);
        cliente.setNombres(nombres);
        cliente.setApellidos(apellidos);
        cliente.setDni(normalizeBlank(request.getDni()));
        cliente.setEmail(email);
        cliente.setEmailContacto(normalizeBlank(request.getEmailContacto()) != null ? normalizeBlank(request.getEmailContacto()) : email);
        cliente.setTelefono(request.getTelefono());
        cliente.setDireccion(request.getDireccion());
        cliente.setFotoPerfilUrl(request.getFotoPerfilUrl());
        cliente.setEstadoPerfil(normalizeBlank(request.getEstadoPerfil()) != null ? normalizeBlank(request.getEstadoPerfil()) : "COMPLETO");
        if (isNew) {
            cliente.setCreatedAt(Instant.now());
        }
        syncDirecciones(cliente, request.getDirecciones());
        syncPreferencia(cliente, request.getPreferencia(), isNew);
        refreshDireccionResumen(cliente);
    }

    private void syncDirecciones(Cliente cliente, List<ClienteDireccionRequest> requests) {
        cliente.getDirecciones().clear();
        if (requests == null || requests.isEmpty()) {
            return;
        }
        List<ClienteDireccionRequest> normalized = requests.stream().sorted(Comparator.comparing(ClienteDireccionRequest::getEsPrincipal).reversed()).toList();
        for (ClienteDireccionRequest request : normalized) {
            ClienteDireccion direccion = mapDireccion(request);
            direccion.setCliente(cliente);
            direccion.setCreatedAt(Instant.now());
            cliente.getDirecciones().add(direccion);
        }
    }

    private void syncPreferencia(Cliente cliente, ClientePreferenciaRequest request, boolean isNew) {
        if (request == null) {
            return;
        }
        ClientePreferencia preferencia = cliente.getPreferencia();
        if (preferencia == null) {
            preferencia = ClientePreferencia.builder()
                    .cliente(cliente)
                    .createdAt(isNew ? Instant.now() : null)
                    .build();
        }
        preferencia.setCliente(cliente);
        preferencia.setIdioma(request.getIdioma());
        preferencia.setAceptaTerminos(request.getAceptaTerminos());
        preferencia.setNotificacionesPush(request.getNotificacionesPush());
        preferencia.setUpdatedAt(Instant.now());
        if (preferencia.getCreatedAt() == null) {
            preferencia.setCreatedAt(Instant.now());
        }
        cliente.setPreferencia(preferencia);
    }

    private void refreshDireccionResumen(Cliente cliente) {
        if (cliente == null) {
            return;
        }
        cliente.setDireccion(cliente.getDirecciones().stream()
                .filter(ClienteDireccion::getEsPrincipal)
                .findFirst()
                .or(() -> cliente.getDirecciones().stream().findFirst())
                .map(ClienteDireccion::getDireccionLinea)
                .orElse(cliente.getDireccion()));
    }

    private void resetDireccionPrincipal(Long clienteId) {
        clienteDireccionRepository.findByClienteIdOrderByEsPrincipalDescIdAsc(clienteId)
                .forEach(direccion -> direccion.setEsPrincipal(false));
    }

    private Cliente ensureCliente(Long clienteId) {
        return clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    private Cliente ensureClienteByAuthUserId(Long authUserId) {
        return clienteRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado para el usuario autenticado"));
    }

    private void validateIdentityUniqueness(ClienteRequest request, Long currentId) {
        String email = normalizeEmail(request);
        if (email == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email requerido");
        }
        if (currentId == null) {
            if (request.getAuthUserId() != null && clienteRepository.existsByAuthUserId(request.getAuthUserId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Usuario autenticado ya vinculado");
            }
            return;
        }
        if (clienteRepository.existsByEmailAndIdNot(email, currentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ya registrado");
        }
        if (request.getAuthUserId() != null && clienteRepository.existsByAuthUserIdAndIdNot(request.getAuthUserId(), currentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Usuario autenticado ya vinculado");
        }
    }

    private void enforceClienteOwnershipByClienteId(Long clienteId) {
        if (!isClienteRequest() || isPrivilegedRequest()) {
            return;
        }
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        Cliente cliente = ensureClienteByAuthUserId(authUserId);
        if (!cliente.getId().equals(clienteId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a este cliente");
        }
    }

    private boolean isClienteRequest() {
        return hasAuthority("CLIENTE");
    }

    private boolean isPrivilegedRequest() {
        return hasAuthority("ADMIN") || hasAuthority("ROLE_INTERNAL");
    }

    private boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority::equals);
    }

    private Long currentAuthUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        return jwt.getClaim("uid");
    }

    private String normalizeEmail(ClienteRequest request) {
        String email = normalizeBlank(request.getEmail());
        if (email != null) {
            return email;
        }
        return normalizeBlank(request.getEmailContacto());
    }

    private String normalizeBlank(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String buildNombreCompleto(String nombres, String apellidos) {
        return apellidos == null ? nombres : (nombres + " " + apellidos).trim();
    }

    private String[] splitNombre(String nombreCompleto) {
        String[] parts = nombreCompleto.trim().split("\\s+", 2);
        return new String[] {parts[0], parts.length > 1 ? parts[1] : null};
    }

    private ClienteDireccion mapDireccion(ClienteDireccionRequest request) {
        ClienteDireccion direccion = ClienteDireccion.builder().build();
        applyDireccion(direccion, request);
        return direccion;
    }

    private void applyDireccion(ClienteDireccion direccion, ClienteDireccionRequest request) {
        direccion.setAlias(request.getAlias());
        direccion.setDireccionLinea(request.getDireccionLinea());
        direccion.setReferencia(request.getReferencia());
        direccion.setDistrito(request.getDistrito());
        direccion.setProvincia(request.getProvincia());
        direccion.setDepartamento(request.getDepartamento());
        direccion.setLat(request.getLat());
        direccion.setLng(request.getLng());
        direccion.setEsPrincipal(request.getEsPrincipal());
        direccion.setActivo(request.getActivo());
    }

    private ClienteResponse toResponse(Cliente c) {
        return ClienteResponse.builder()
                .id(c.getId())
                .authUserId(c.getAuthUserId())
                .nombre(c.getNombre())
                .nombres(c.getNombres())
                .apellidos(c.getApellidos())
                .dni(c.getDni())
                .email(c.getEmail())
                .emailContacto(c.getEmailContacto())
                .telefono(c.getTelefono())
                .direccion(c.getDireccion())
                .fotoPerfilUrl(c.getFotoPerfilUrl())
                .estadoPerfil(c.getEstadoPerfil())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .direcciones(c.getDirecciones().stream()
                        .sorted(Comparator.comparing(ClienteDireccion::getEsPrincipal).reversed().thenComparing(ClienteDireccion::getId, Comparator.nullsLast(Long::compareTo)))
                        .map(this::toDireccionResponse)
                        .toList())
                .preferencia(c.getPreferencia() == null ? null : toPreferenciaResponse(c.getPreferencia()))
                .build();
    }

    private ClienteDireccionResponse toDireccionResponse(ClienteDireccion direccion) {
        return ClienteDireccionResponse.builder()
                .id(direccion.getId())
                .clienteId(direccion.getCliente() == null ? null : direccion.getCliente().getId())
                .alias(direccion.getAlias())
                .direccionLinea(direccion.getDireccionLinea())
                .referencia(direccion.getReferencia())
                .distrito(direccion.getDistrito())
                .provincia(direccion.getProvincia())
                .departamento(direccion.getDepartamento())
                .lat(direccion.getLat())
                .lng(direccion.getLng())
                .esPrincipal(direccion.getEsPrincipal())
                .activo(direccion.getActivo())
                .createdAt(direccion.getCreatedAt())
                .updatedAt(direccion.getUpdatedAt())
                .build();
    }

    private ClientePreferenciaResponse toPreferenciaResponse(ClientePreferencia preferencia) {
        return ClientePreferenciaResponse.builder()
                .id(preferencia.getId())
                .clienteId(preferencia.getCliente() == null ? null : preferencia.getCliente().getId())
                .idioma(preferencia.getIdioma())
                .aceptaTerminos(preferencia.getAceptaTerminos())
                .notificacionesPush(preferencia.getNotificacionesPush())
                .createdAt(preferencia.getCreatedAt())
                .updatedAt(preferencia.getUpdatedAt())
                .build();
    }
}

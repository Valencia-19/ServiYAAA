package com.upeu.review.service;

import com.upeu.review.client.MsTechnicianClient;
import com.upeu.review.client.MsServiceRequestClient;
import com.upeu.review.dto.request.ActualizarRankingRequest;
import com.upeu.review.dto.request.CrearReviewRequest;
import com.upeu.review.dto.response.ReputacionResponse;
import com.upeu.review.dto.response.ReviewResponse;
import com.upeu.review.entity.Review;
import com.upeu.review.mapper.ReviewMapper;
import com.upeu.review.repository.ReviewRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final MsTechnicianClient msTechnicianClient;
    private final MsServiceRequestClient msServiceRequestClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final ReviewMapper reviewMapper;

    @Transactional
    public ReviewResponse crear(@Valid CrearReviewRequest request, Long authUserId, boolean admin) {
        if (reviewRepository.existsBySolicitudId(request.getSolicitudId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Esta solicitud ya tiene una reseña");
        }
        java.util.Map<String, Object> solicitud;
        try {
            solicitud = msServiceRequestClient.obtener(request.getSolicitudId());
        } catch (Exception ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "No se pudo validar la solicitud");
        }
        Long clienteAuthUserId = longValue(solicitud.get("clienteAuthUserId"));
        Long clienteId = longValue(solicitud.get("clienteId"));
        Long tecnicoId = longValue(solicitud.get("tecnicoAsignadoId"));
        if (!admin && !java.util.Objects.equals(authUserId, clienteAuthUserId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "No puedes reseñar un servicio de otro cliente");
        }
        if (!"FINALIZADA".equals(String.valueOf(solicitud.get("estado")))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Solo puedes reseñar trabajos finalizados");
        }
        if (!java.util.Objects.equals(clienteId, request.getClienteId())
                || !java.util.Objects.equals(tecnicoId, request.getTecnicoId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Los datos no coinciden con la solicitud finalizada");
        }
        Review r = Review.builder()
                .solicitudId(request.getSolicitudId())
                .clienteId(request.getClienteId())
                .tecnicoId(request.getTecnicoId())
                .puntuacion(request.getPuntuacion())
                .comentario(request.getComentario())
                .createdAt(Instant.now())
                .build();

        Review saved = reviewRepository.save(r);
        actualizarRankingTecnico(request.getTecnicoId());
        return reviewMapper.toResponse(saved);
    }

    private Long longValue(Object value) {
        return value == null ? null : Long.valueOf(value.toString());
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> listarPorTecnico(Long tecnicoId) {
        return reviewRepository.findByTecnicoId(tecnicoId).stream().map(reviewMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ReputacionResponse reputacion(Long tecnicoId) {
        long total = reviewRepository.findByTecnicoId(tecnicoId).size();
        Double prom = reviewRepository.promedioByTecnicoId(tecnicoId);
        return ReputacionResponse.builder()
                .tecnicoId(tecnicoId)
                .promedio(prom != null ? prom : 0.0)
                .totalReviews(total)
                .build();
    }

    private void actualizarRankingTecnico(Long tecnicoId) {
        Double prom = reviewRepository.promedioByTecnicoId(tecnicoId);
        double ranking = prom != null ? prom : 0.0;
        CircuitBreaker cb = circuitBreakerFactory.create("msTechnician");
        cb.run(
                () -> {
                    msTechnicianClient.actualizarRanking(tecnicoId, new ActualizarRankingRequest(ranking));
                    return null;
                },
                ex -> {
                    log.warn("Fallo actualizando ranking tecnicoId={}: {}", tecnicoId, Objects.toString(ex));
                    return null;
                }
        );
    }
}


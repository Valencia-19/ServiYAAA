package com.upeu.assignment.client;

import com.upeu.assignment.dto.EspecialidadResponse;
import com.upeu.assignment.dto.TecnicoCercanoDto;
import com.upeu.assignment.dto.TecnicoResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ms-technician", path = "/api/v1")
public interface MsTechnicianClient {

    @GetMapping("/tecnicos")
    List<TecnicoResponse> listarTecnicos(@RequestParam(value = "estado", required = false) String estado,
                                         @RequestParam(value = "activo", required = false) Boolean activo);

    @GetMapping("/tecnicos/{tecnicoId}/especialidades")
    List<EspecialidadResponse> listarEspecialidades(@PathVariable("tecnicoId") Long tecnicoId);

    @GetMapping("/tecnicos/cercanos")
    List<TecnicoCercanoDto> obtenerTecnicosCercanos(@RequestParam("solicitudId") Long solicitudId,
                                                    @RequestParam(value = "radioKm", required = false) Double radioKm);

    @GetMapping("/tecnicos/{tecnicoId}/disponibilidad")
    List<com.upeu.assignment.dto.DisponibilidadResponse> listarDisponibilidad(@PathVariable("tecnicoId") Long tecnicoId);
}


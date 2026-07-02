package com.upeu.auth.controller;
import com.upeu.auth.dto.*; import com.upeu.auth.service.WorkerHrService; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.security.oauth2.jwt.Jwt; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequiredArgsConstructor public class WorkerHrController {
 private final WorkerHrService service;
 @PostMapping({"/api/v1/auth/trabajador/asistencia/marcar","/auth/trabajador/asistencia/marcar"}) public Map<String,Object> marcar(@AuthenticationPrincipal Jwt jwt){return service.marcar(uid(jwt));}
 @GetMapping({"/api/v1/auth/trabajador/asistencia/me","/auth/trabajador/asistencia/me"}) public List<Map<String,Object>> mias(@AuthenticationPrincipal Jwt jwt){return service.misAsistencias(uid(jwt));}
 @GetMapping({"/api/v1/auth/admin/personal","/auth/admin/personal"}) public List<Map<String,Object>> personal(){return service.listarPersonal();}
 @PatchMapping({"/api/v1/auth/admin/personal/{id}","/auth/admin/personal/{id}"}) public Map<String,Object> configurar(@PathVariable Long id,@Valid @RequestBody WorkerEmploymentRequest r){return service.configurar(id,r);}
 @GetMapping({"/api/v1/auth/admin/personal/asistencias","/auth/admin/personal/asistencias"}) public List<Map<String,Object>> asistencias(){return service.todasAsistencias();}
 @PostMapping({"/api/v1/auth/admin/personal/{id}/pagos","/auth/admin/personal/{id}/pagos"}) public Map<String,Object> pagar(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody WorkerPayrollRequest r){return service.pagarQuincena(id,uid(jwt),r);}
 @GetMapping({"/api/v1/auth/admin/personal/pagos","/auth/admin/personal/pagos"}) public List<Map<String,Object>> pagos(){return service.listarPagos();}
 private Long uid(Jwt jwt){return Long.valueOf(jwt.getClaim("uid").toString());}
}

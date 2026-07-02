package com.upeu.auth.service;

import com.upeu.auth.dto.*;
import com.upeu.auth.entity.*;
import com.upeu.auth.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service @RequiredArgsConstructor
public class WorkerHrService {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final AuthUserRepository users; private final AuthUserRoleRepository roles;
    private final WorkerEmploymentRepository employment; private final WorkerAttendanceRepository attendance;
    private final WorkerPayrollPaymentRepository payroll;

    @Transactional public Map<String,Object> marcar(Long authUserId){
        AuthUser worker=requireWorker(authUserId); WorkerEmployment profile=profile(authUserId);
        ZonedDateTime now=ZonedDateTime.now(LIMA); LocalDate date=now.toLocalDate();
        WorkerAttendance record=attendance.findByAuthUserIdAndAttendanceDate(authUserId,date).orElse(null);
        if(record==null){
            int late=(int)Math.max(0,ChronoUnit.MINUTES.between(profile.getScheduleStart(),now.toLocalTime()));
            record=WorkerAttendance.builder().authUserId(authUserId).attendanceDate(date).checkIn(now.toInstant())
                    .lateMinutes(late).overtimeMinutes(0).status(late>0?"TARDANZA":"PRESENTE").build();
        }else if(record.getCheckOut()==null){
            record.setCheckOut(now.toInstant());
            record.setOvertimeMinutes((int)Math.max(0,ChronoUnit.MINUTES.between(profile.getScheduleEnd(),now.toLocalTime())));
            record.setStatus(record.getLateMinutes()>0?"COMPLETADA_CON_TARDANZA":"COMPLETADA");
        }else throw new ResponseStatusException(HttpStatus.CONFLICT,"La asistencia de hoy ya fue completada");
        return attendanceMap(attendance.save(record),worker);
    }

    @Transactional(readOnly=true) public List<Map<String,Object>> misAsistencias(Long id){ requireWorker(id); return attendance.findByAuthUserIdOrderByAttendanceDateDesc(id).stream().map(a->attendanceMap(a,users.findById(id).orElseThrow())).toList(); }
    @Transactional(readOnly=true) public List<Map<String,Object>> todasAsistencias(){ return attendance.findAllByOrderByAttendanceDateDesc().stream().map(a->attendanceMap(a,users.findById(a.getAuthUserId()).orElseThrow())).toList(); }

    @Transactional public List<Map<String,Object>> listarPersonal(){ return roles.findUsersByRoleCodigo("TRABAJADOR").stream().map(u->employmentMap(profile(u.getId()),u)).toList(); }
    @Transactional public Map<String,Object> configurar(Long id,WorkerEmploymentRequest request){ AuthUser u=requireWorker(id); LocalTime start=parseTime(request.getScheduleStart());LocalTime end=parseTime(request.getScheduleEnd());if(!end.isAfter(start))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La hora de salida debe ser posterior a la entrada");WorkerEmployment p=profile(id);p.setMonthlySalary(request.getMonthlySalary().setScale(2,RoundingMode.HALF_UP));p.setScheduleStart(start);p.setScheduleEnd(end);p.setUpdatedAt(Instant.now());return employmentMap(employment.save(p),u); }
    @Transactional public Map<String,Object> pagarQuincena(Long id,Long adminId,WorkerPayrollRequest request){AuthUser u=requireWorker(id);if(request.getPeriodEnd().isBefore(request.getPeriodStart())||ChronoUnit.DAYS.between(request.getPeriodStart(),request.getPeriodEnd())>16)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El periodo quincenal no es valido");if(payroll.existsByAuthUserIdAndPeriodStartAndPeriodEnd(id,request.getPeriodStart(),request.getPeriodEnd()))throw new ResponseStatusException(HttpStatus.CONFLICT,"La quincena ya fue pagada");BigDecimal amount=profile(id).getMonthlySalary().divide(BigDecimal.valueOf(2),2,RoundingMode.HALF_UP);if(amount.signum()<=0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Primero configura el sueldo mensual");String ref=request.getReferenceCode()==null||request.getReferenceCode().isBlank()?"SVY-NOM-"+id+"-"+System.currentTimeMillis():request.getReferenceCode().trim();WorkerPayrollPayment p=payroll.save(WorkerPayrollPayment.builder().authUserId(id).periodStart(request.getPeriodStart()).periodEnd(request.getPeriodEnd()).amount(amount).referenceCode(ref).status("PAGADO").paidAt(Instant.now()).paidByAuthUserId(adminId).build());return payrollMap(p,u);}
    @Transactional(readOnly=true) public List<Map<String,Object>> listarPagos(){return payroll.findAllByOrderByPaidAtDesc().stream().map(p->payrollMap(p,users.findById(p.getAuthUserId()).orElseThrow())).toList();}

    private WorkerEmployment profile(Long id){return employment.findByAuthUserId(id).orElseGet(()->employment.save(WorkerEmployment.builder().authUserId(id).monthlySalary(BigDecimal.ZERO.setScale(2)).scheduleStart(LocalTime.of(8,0)).scheduleEnd(LocalTime.of(18,0)).createdAt(Instant.now()).build()));}
    private AuthUser requireWorker(Long id){AuthUser u=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Trabajador no encontrado"));if(!roles.existsByAuthUser_IdAndRole_Codigo(id,"TRABAJADOR"))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Trabajador no encontrado");return u;}
    private LocalTime parseTime(String value){try{return LocalTime.parse(value.length()==5?value+":00":value);}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Hora invalida");}}
    private Map<String,Object> employmentMap(WorkerEmployment p,AuthUser u){Map<String,Object> m=new LinkedHashMap<>();m.put("authUserId",u.getId());m.put("nombre",u.getNombre());m.put("email",u.getEmail());m.put("enabled",u.getEnabled());m.put("monthlySalary",p.getMonthlySalary());m.put("scheduleStart",p.getScheduleStart());m.put("scheduleEnd",p.getScheduleEnd());return m;}
    private Map<String,Object> attendanceMap(WorkerAttendance a,AuthUser u){Map<String,Object> m=new LinkedHashMap<>();m.put("id",a.getId());m.put("authUserId",u.getId());m.put("nombre",u.getNombre());m.put("date",a.getAttendanceDate());m.put("checkIn",a.getCheckIn());m.put("checkOut",a.getCheckOut());m.put("lateMinutes",a.getLateMinutes());m.put("overtimeMinutes",a.getOvertimeMinutes());m.put("status",a.getStatus());return m;}
    private Map<String,Object> payrollMap(WorkerPayrollPayment p,AuthUser u){Map<String,Object> m=new LinkedHashMap<>();m.put("id",p.getId());m.put("authUserId",u.getId());m.put("nombre",u.getNombre());m.put("periodStart",p.getPeriodStart());m.put("periodEnd",p.getPeriodEnd());m.put("amount",p.getAmount());m.put("referenceCode",p.getReferenceCode());m.put("status",p.getStatus());m.put("paidAt",p.getPaidAt());return m;}
}

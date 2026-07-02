import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Promocion } from '../../core/models/promocion.models';
import { AuthService } from '../../core/services/auth.service';
import { PromocionService } from '../../core/services/promocion.service';
import { ToastService } from '../../core/services/toast.service';
import { extractErrorMessage } from '../../core/util/http-error.util';
@Component({selector:'app-promociones',standalone:true,imports:[ReactiveFormsModule,CurrencyPipe,DatePipe],templateUrl:'./promociones.component.html',styleUrl:'./promociones.component.scss'})
export class PromocionesComponent implements OnInit {
  readonly auth=inject(AuthService);private api=inject(PromocionService);private toast=inject(ToastService);private fb=inject(FormBuilder);
  readonly promociones=signal<Promocion[]>([]);readonly loading=signal(true);readonly saving=signal(false);
  readonly form=this.fb.nonNullable.group({titulo:['',[Validators.required,Validators.maxLength(150)]],descripcion:['',[Validators.required,Validators.maxLength(500)]],precioPromocional:[0,[Validators.required,Validators.min(.01)]],condiciones:['',Validators.maxLength(500)],validoDesde:['',Validators.required],validoHasta:['',Validators.required]});
  ngOnInit(){this.cargar()}
  cargar(){this.loading.set(true);const mode=this.auth.activeMode();const req=mode==='ADMIN'?this.api.administrar():mode==='TECNICO'?this.api.mias():this.api.publicadas();req.subscribe({next:r=>{this.promociones.set(r);this.loading.set(false)},error:e=>{this.loading.set(false);this.toast.error(extractErrorMessage(e,'No se pudieron cargar las promociones.'))}})}
  crear(){if(this.form.invalid){this.form.markAllAsTouched();this.toast.info('Completa todos los campos obligatorios.');return}const value=this.form.getRawValue();if(value.validoHasta<value.validoDesde){this.toast.info('La fecha final no puede ser anterior a la inicial.');return}this.saving.set(true);this.api.crear(value).subscribe({next:()=>{this.saving.set(false);this.form.reset({titulo:'',descripcion:'',precioPromocional:0,condiciones:'',validoDesde:'',validoHasta:''});this.toast.success('Promoción enviada para aprobación.');this.cargar()},error:e=>{this.saving.set(false);this.toast.error(extractErrorMessage(e,'No se pudo crear la promoción.'))}})}
  revisar(p:Promocion,aprobar:boolean){const observacion=aprobar?'':(prompt('Indica el motivo del rechazo:')??'');if(!aprobar&&!observacion.trim())return;if(!confirm(aprobar?'¿Aprobar y notificar esta promoción a todos los clientes?':'¿Rechazar esta promoción?'))return;this.api.revisar(p.id,aprobar,observacion).subscribe({next:()=>{this.toast.success(aprobar?'Promoción aprobada y notificada.':'Promoción rechazada.');this.cargar()},error:e=>this.toast.error(extractErrorMessage(e,'No se pudo revisar la promoción.'))})}
  estadoClase(e:string){return e==='APROBADA'?'badge-success':e==='RECHAZADA'?'badge-danger':'badge-warning'}
}

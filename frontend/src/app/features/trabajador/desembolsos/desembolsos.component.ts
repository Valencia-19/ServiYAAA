import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Pago } from '../../../core/models/financial.models';
import { AuthService } from '../../../core/services/auth.service';
import { FinancialService } from '../../../core/services/financial.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';

@Component({ selector:'app-desembolsos', standalone:true, imports:[CommonModule,ReactiveFormsModule], templateUrl:'./desembolsos.component.html', styleUrl:'./desembolsos.component.scss', styles:[`.technician-card{display:grid;gap:12px;padding:16px;margin-top:18px;border:1px solid #d8e8f5;border-radius:16px;background:#f7fbff}.technician-card>div{display:grid;gap:3px}.technician-card small{font-size:.7rem;font-weight:800;letter-spacing:.08em;color:#5080a7}.technician-card span{color:var(--c-text-muted);font-size:.88rem;overflow-wrap:anywhere}`] })
export class DesembolsosComponent implements OnInit {
  private readonly financial=inject(FinancialService); private readonly auth=inject(AuthService);
  private readonly toast=inject(ToastService); private readonly fb=inject(FormBuilder);
  readonly loading=signal(true); readonly processing=signal<number|null>(null); readonly selected=signal<Pago|null>(null); readonly pagos=signal<Pago[]>([]);
  readonly form=this.fb.nonNullable.group({observacion:['']});
  readonly uid=()=>this.auth.currentUser()?.uid;
  ngOnInit():void{this.load();}
  load():void{this.loading.set(true);this.financial.listarDesembolsos().subscribe({next:p=>{this.pagos.set(p);this.loading.set(false)},error:e=>{this.loading.set(false);this.toast.error(extractErrorMessage(e,'No se pudo cargar la cola de desembolsos.'))}})}
  tomar(pago:Pago):void{this.processing.set(pago.id);this.financial.asignarDesembolso(pago.id).subscribe({next:p=>{this.processing.set(null);this.selected.set(p);this.load();this.toast.success('Desembolso asignado a tu cuenta.')},error:e=>{this.processing.set(null);this.toast.error(extractErrorMessage(e,'No se pudo tomar el desembolso.'))}})}
  abrir(pago:Pago):void{this.selected.set(pago);this.form.reset({observacion:''})}
  registrar():void{const pago=this.selected();if(!pago)return;this.processing.set(pago.id);const v=this.form.getRawValue();this.financial.registrarDesembolso(pago.id,'',v.observacion).subscribe({next:()=>{this.processing.set(null);this.selected.set(null);this.load();this.toast.success('Pago registrado, operación generada, comprobante creado y técnico notificado.')},error:e=>{this.processing.set(null);this.toast.error(extractErrorMessage(e,'No se pudo registrar el desembolso.'))}})}
}

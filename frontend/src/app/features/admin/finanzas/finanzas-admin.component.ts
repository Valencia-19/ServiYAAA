import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Pago } from '../../../core/models/financial.models';
import { FinancialService } from '../../../core/services/financial.service';
import { ToastService } from '../../../core/services/toast.service';

@Component({selector:'app-finanzas-admin',standalone:true,imports:[CurrencyPipe,DatePipe,FormsModule],templateUrl:'./finanzas-admin.component.html',styleUrl:'./finanzas-admin.component.scss'})
export class FinanzasAdminComponent implements OnInit {
  private readonly finance=inject(FinancialService);private readonly toast=inject(ToastService);
  readonly pagos=signal<Pago[]>([]);readonly loading=signal(true);readonly estado=signal('TODOS');readonly texto=signal('');
  readonly filtrados=computed(()=>this.pagos().filter(p=>(this.estado()==='TODOS'||p.estado===this.estado())&&(!this.texto()||String(p.solicitudId).includes(this.texto())||String(p.id).includes(this.texto()))));
  readonly totalCobrado=computed(()=>this.pagos().filter(p=>p.estado!=='REEMBOLSADO').reduce((s,p)=>s+Number(p.monto),0));
  readonly comision=computed(()=>this.pagos().filter(p=>p.estado!=='REEMBOLSADO').reduce((s,p)=>s+Number(p.comision),0));
  readonly pagadoTecnicos=computed(()=>this.pagos().filter(p=>p.estado==='LIQUIDADO').reduce((s,p)=>s+Number(p.neto),0));
  readonly pendiente=computed(()=>this.pagos().filter(p=>p.estado.includes('DESEMBOLSO')||p.estado==='RETENIDO').reduce((s,p)=>s+Number(p.neto),0));
  ngOnInit():void{this.cargar()} cargar():void{this.loading.set(true);this.finance.listarPagos().subscribe({next:p=>{this.pagos.set(p);this.loading.set(false)},error:()=>{this.loading.set(false);this.toast.error('No se pudo cargar el control financiero.')}})}
}

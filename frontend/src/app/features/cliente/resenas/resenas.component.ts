import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ServiceRequest } from '../../../core/models/service-request.models';
import { CustomerProfileService } from '../../../core/services/customer-profile.service';
import { CustomerRequestService } from '../../../core/services/customer-request.service';
import { ReviewService } from '../../../core/services/review.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';

@Component({selector:'app-resenas',standalone:true,imports:[FormsModule],templateUrl:'./resenas.component.html',styleUrl:'./resenas.component.scss'})
export class ResenasComponent implements OnInit {
  private readonly profiles=inject(CustomerProfileService); private readonly requests=inject(CustomerRequestService);
  private readonly reviews=inject(ReviewService); private readonly toast=inject(ToastService);
  readonly trabajos=signal<ServiceRequest[]>([]); readonly loading=signal(true); readonly saving=signal<number|null>(null);
  readonly ratings=signal<Record<number,number>>({}); readonly comments=signal<Record<number,string>>({});
  private clienteId:number|null=null;
  ngOnInit():void{this.profiles.loadMyProfile().subscribe({next:p=>{this.clienteId=p.id;this.requests.listRequestsByClient(p.id).subscribe({next:r=>{this.trabajos.set(r.filter(x=>x.estado==='FINALIZADA'&&!!x.tecnicoAsignadoId));this.loading.set(false)},error:()=>this.loading.set(false)})},error:()=>this.loading.set(false)})}
  setRating(id:number,value:number):void{this.ratings.update(r=>({...r,[id]:value}))}
  setComment(id:number,value:string):void{this.comments.update(r=>({...r,[id]:value}))}
  enviar(trabajo:ServiceRequest):void{const puntuacion=this.ratings()[trabajo.id];if(!puntuacion||!this.clienteId||!trabajo.tecnicoAsignadoId){this.toast.info('Selecciona de 1 a 5 estrellas.');return}this.saving.set(trabajo.id);this.reviews.crear({solicitudId:trabajo.id,clienteId:this.clienteId,tecnicoId:trabajo.tecnicoAsignadoId,puntuacion,comentario:this.comments()[trabajo.id]||''}).subscribe({next:()=>{this.saving.set(null);this.trabajos.update(items=>items.filter(x=>x.id!==trabajo.id));this.toast.success('Gracias. Tu reseña fue publicada.')},error:e=>{this.saving.set(null);this.toast.error(extractErrorMessage(e,'No se pudo publicar la reseña.'))}})}
}

import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import QRCode from 'qrcode';
import { ComprobantePago, Cotizacion, MetodoPagoSimulado, Pago, TipoPago } from '../../../core/models/financial.models';
import { ServiceRequest } from '../../../core/models/service-request.models';
import { FinancialService } from '../../../core/services/financial.service';
import { ToastService } from '../../../core/services/toast.service';
import { CustomerProfileService } from '../../../core/services/customer-profile.service';
import { CustomerRequestService } from '../../../core/services/customer-request.service';

@Component({
  selector: 'app-finanzas',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <section class="stack gap-5">
      <header class="finance-hero">
        <div><span>Pagos protegidos por ServiYa</span><h1>Cotizaciones y pagos</h1><p>Paga antes del servicio. ServiYa mantiene el dinero protegido hasta que confirmes el trabajo.</p></div>
        <button class="btn btn-outline" type="button" (click)="cargar()" [disabled]="loading()">Actualizar</button>
      </header>

      <div class="section-head"><div><h2>Mis cotizaciones</h2><p>Las versiones anteriores permanecen visibles para conservar la trazabilidad.</p></div></div>
      @if (loading()) {
        <div class="card">Cargando información financiera...</div>
      } @else if (!cotizaciones().length) {
        <div class="card"><h3>Aún no tienes cotizaciones</h3><p>Cuando ServiYa revise una solicitud, aparecerá aquí.</p></div>
      } @else {
        <div class="quote-grid">
          @for (quote of cotizaciones(); track quote.id) {
            <article class="card quote-card">
              <div class="row-between"><div><span class="quote-code">Solicitud #{{ quote.solicitudId }} · versión {{ quote.version }}</span><h3>{{ quote.descripcion }}</h3></div><span class="badge" [class]="quoteTone(quote.estado)">{{ quote.estado }}</span></div>
              <div class="price">{{ quote.moneda }} {{ quote.total | number:'1.2-2' }}</div>
              <div class="breakdown"><span>Mano de obra <strong>{{ quote.manoObra | number:'1.2-2' }}</strong></span><span>Materiales <strong>{{ quote.materiales | number:'1.2-2' }}</strong></span><span>Visita <strong>{{ quote.tarifaVisita | number:'1.2-2' }}</strong></span><span>Descuento <strong>-{{ quote.descuento | number:'1.2-2' }}</strong></span></div>
              <p class="muted">Vigente hasta {{ quote.vigenteHasta | date:'dd/MM/yyyy HH:mm' }}</p>

              @if (quote.estado === 'ENVIADA') {
                <div class="quote-actions"><button class="btn btn-primary" type="button" (click)="aceptar(quote)" [disabled]="processing() === quote.id">Aceptar</button><button class="btn btn-danger" type="button" (click)="rechazar(quote)" [disabled]="processing() === quote.id">Rechazar</button></div>
              }
              @if (quote.estado === 'ACEPTADA' && esCotizacionActiva(quote)) {
                <div class="quote-actions">
                  @if (quote.requiereVisita && quote.tarifaVisita > 0 && !tienePago(quote.id, 'VISITA')) {
                    <button class="btn btn-accent" type="button" (click)="abrirCheckoutCotizacion(quote, 'VISITA')">Pagar visita · {{ quote.moneda }} {{ quote.tarifaVisita | number:'1.2-2' }}</button>
                  }
                  @if (pagoCotizacion(quote); as pago) {
                    @if (pago.estado === 'RETENIDO') {
                      <div class="payment-hold"><strong>Pago protegido por ServiYa</strong><span>Confirma únicamente cuando el técnico haya solucionado el problema.</span></div>
            <button class="btn btn-success" type="button" (click)="confirmarServicio(pago)" [disabled]="processing() === pago.id">Confirmar trabajo realizado</button>
                    } @else if (pago.estado === 'LIQUIDADO') {
                      <span class="badge badge-success">Trabajo confirmado · pago entregado</span>
                    }
                  } @else if (puedePagarServicio(solicitud(quote.solicitudId))) {
                    <button class="btn btn-primary" type="button" (click)="abrirCheckoutCotizacion(quote, 'TOTAL')">Pagar servicio por adelantado</button>
                  } @else {
                    <span class="muted">El pago se habilitará cuando el técnico acepte la asignación.</span>
                  }
                </div>
              } @else if (quote.estado === 'ACEPTADA') {
                <span class="muted">Versión anterior conservada como historial. Las acciones de pago están disponibles únicamente en la versión más reciente.</span>
              }
            </article>
          }
        </div>
      }

      @if (solicitudesPrecioFijo().length) {
        <div class="section-head"><div><h2>Servicios con precio fijo</h2><p>El importe corresponde al precio publicado en el catálogo.</p></div></div>
        <div class="quote-grid">
          @for (request of solicitudesPrecioFijo(); track request.id) {
            <article class="card quote-card">
              <div class="row-between"><div><span class="quote-code">Solicitud #{{ request.id }}</span><h3>{{ request.servicioNombre }}</h3></div><span class="badge badge-info">{{ request.estado }}</span></div>
              <div class="price">PEN {{ request.precioEstimado | number:'1.2-2' }}</div>
              <p class="muted">{{ request.descripcion }}</p>
              <div class="quote-actions">
                @if (pagoPrecioFijo(request.id); as pago) {
                  @if (pago.estado === 'RETENIDO') {
                    <div class="payment-hold"><strong>Pago protegido por ServiYa</strong><span>El técnico todavía no ha recibido el dinero.</span></div>
            <button class="btn btn-success" type="button" (click)="confirmarServicio(pago)" [disabled]="processing() === pago.id">Confirmar trabajo realizado</button>
                  } @else if (pago.estado === 'LIQUIDADO') {
                    <span class="badge badge-success">Trabajo confirmado · pago entregado</span>
                  }
                } @else if (puedePagarServicio(request)) {
                  <button class="btn btn-primary" type="button" (click)="abrirCheckoutPrecioFijo(request)">Pagar servicio por adelantado</button>
                } @else {
                  <span class="muted">El pago se habilitará cuando el técnico acepte la asignación.</span>
                }
              </div>
            </article>
          }
        </div>
      }

      <div class="section-head"><div><h2>Historial de pagos</h2><p>Importes, retención y desembolso verificado al técnico.</p></div></div>
      @if (!pagos().length) {
        <div class="card"><p>No hay pagos registrados.</p></div>
      } @else {
        <div class="table-scroll card payment-table"><table><thead><tr><th>Fecha</th><th>Solicitud</th><th>Tipo</th><th>Método</th><th>Monto</th><th>Comisión</th><th>Neto</th><th>Estado</th><th>Comprobante</th></tr></thead><tbody>@for (pago of pagos(); track pago.id) {<tr><td>{{ pago.createdAt | date:'dd/MM/yyyy HH:mm' }}</td><td>#{{ pago.solicitudId }}</td><td>{{ pago.tipoPago }}</td><td>{{ metodoLegible(pago.metodo) }}</td><td>{{ pago.moneda }} {{ pago.monto | number:'1.2-2' }}</td><td>{{ pago.comision | number:'1.2-2' }}</td><td>{{ pago.neto | number:'1.2-2' }}</td><td><span class="badge" [class.badge-success]="pago.estado === 'LIQUIDADO'" [class.badge-info]="pago.estado !== 'LIQUIDADO'">{{ estadoPagoLegible(pago.estado) }}</span></td><td>@if (pago.comprobanteDisponible) {<button class="btn btn-outline btn-sm" type="button" (click)="verComprobante(pago)">Ver</button>} @else {<span class="muted">No disponible</span>}</td></tr>}</tbody></table></div>
      }

      @if (checkout(); as order) {
        <div class="checkout-overlay" (click)="cerrarCheckout()">
          <form class="checkout-panel" [formGroup]="checkoutForm" (ngSubmit)="procesarCheckout()" (click)="$event.stopPropagation()">
            <div class="checkout-head">
              <div><span>Pago seguro</span><h2>{{ order.tipoPago === 'VISITA' ? 'Pago de visita técnica' : 'Pago anticipado del servicio' }}</h2><p>Solicitud #{{ order.request.id }}</p></div>
              <div class="checkout-total"><small>Total</small><strong>{{ order.moneda }} {{ order.monto | number:'1.2-2' }}</strong></div>
              <button class="close-button" type="button" aria-label="Cerrar" (click)="cerrarCheckout()">×</button>
            </div>

            <div class="payment-methods">
              @for (method of metodos; track method.value) {
                <button type="button" [class.active]="checkoutForm.controls.metodo.value === method.value" (click)="seleccionarMetodo(method.value)"><strong>{{ method.label }}</strong><small>{{ method.detail }}</small></button>
              }
            </div>

            @if (checkoutForm.controls.metodo.value === 'YAPE_SIMULADO') {
              <section class="method-box qr-layout">
                <div class="qr-box">
                  @if (qrDataUrl()) { <img [src]="qrDataUrl()" alt="Código QR del pago" /> }
                  <strong>{{ order.moneda }} {{ order.monto | number:'1.2-2' }}</strong>
                  <small>Código de pago: {{ order.codigoPago }}</small>
                </div>
                <div class="stack gap-3">
                  <h3>Paga con Yape</h3>
                  <p class="muted">Escanea el QR, verifica el monto y registra el código de seguridad de la operación.</p>
                  <div class="field"><label for="yapeTelefono">Celular asociado a Yape *</label><input id="yapeTelefono" class="input" inputmode="numeric" maxlength="9" formControlName="yapeTelefono" /></div>
                  <div class="field"><label for="yapeOperacion">Código de seguridad u operación *</label><input id="yapeOperacion" class="input" maxlength="20" formControlName="yapeOperacion" /></div>
                </div>
              </section>
            }

            @if (checkoutForm.controls.metodo.value === 'TARJETA_SIMULADA') {
              <section class="method-box card-fields">
                <div class="field full"><label for="tarjetaTitular">Nombre del titular *</label><input id="tarjetaTitular" class="input" autocomplete="cc-name" formControlName="tarjetaTitular" /></div>
                <div class="field full"><label for="tarjetaNumero">Número de tarjeta *</label><input id="tarjetaNumero" class="input" inputmode="numeric" autocomplete="cc-number" maxlength="19" placeholder="0000 0000 0000 0000" formControlName="tarjetaNumero" /></div>
                <div class="field"><label for="tarjetaVencimiento">Vencimiento *</label><input id="tarjetaVencimiento" class="input" autocomplete="cc-exp" maxlength="5" placeholder="MM/AA" formControlName="tarjetaVencimiento" /></div>
                <div class="field"><label for="tarjetaCvv">CVV *</label><input id="tarjetaCvv" class="input" type="password" inputmode="numeric" autocomplete="cc-csc" maxlength="4" formControlName="tarjetaCvv" /></div>
                <p class="security-note full">ServiYa valida los datos en esta pantalla y no guarda el número completo ni el CVV.</p>
              </section>
            }

            @if (checkoutForm.controls.metodo.value === 'TRANSFERENCIA_SIMULADA') {
              <section class="method-box transfer-box">
                <div class="transfer-reference"><small>Cuenta virtual de la operación</small><strong>{{ order.codigoPago }}</strong><span>Monto exacto: {{ order.moneda }} {{ order.monto | number:'1.2-2' }}</span></div>
                <div class="field"><label for="transferenciaBanco">Banco de origen *</label><select id="transferenciaBanco" class="select" formControlName="transferenciaBanco"><option value="">Selecciona</option><option>BCP</option><option>Interbank</option><option>BBVA</option><option>Scotiabank</option><option>Banco de la Nación</option><option>Otro</option></select></div>
                <div class="field"><label for="transferenciaTitular">Titular de la cuenta *</label><input id="transferenciaTitular" class="input" formControlName="transferenciaTitular" /></div>
                <div class="field"><label for="transferenciaOperacion">Número de operación *</label><input id="transferenciaOperacion" class="input" maxlength="40" formControlName="transferenciaOperacion" /></div>
              </section>
            }

            <section class="receipt-box">
              <div class="row-between"><div><h3>Comprobante</h3><p class="muted">Selecciona el documento que deseas recibir.</p></div><div class="receipt-toggle"><button type="button" [class.active]="checkoutForm.controls.tipoComprobante.value === 'BOLETA'" (click)="seleccionarComprobante('BOLETA')">Boleta</button><button type="button" [class.active]="checkoutForm.controls.tipoComprobante.value === 'FACTURA'" (click)="seleccionarComprobante('FACTURA')">Factura</button></div></div>
              <div class="receipt-grid">
                <div class="field"><label for="numeroDocumento">{{ checkoutForm.controls.tipoComprobante.value === 'FACTURA' ? 'RUC' : 'DNI' }} *</label><div class="document-lookup"><input id="numeroDocumento" class="input" inputmode="numeric" [maxlength]="checkoutForm.controls.tipoComprobante.value === 'FACTURA' ? 11 : 8" formControlName="numeroDocumento" />@if (checkoutForm.controls.tipoComprobante.value === 'BOLETA') {<button class="btn btn-outline" type="button" (click)="buscarDni()" [disabled]="consultandoDni()">{{ consultandoDni() ? 'Buscando...' : 'Buscar DNI' }}</button>}</div>@if (dniLookupMessage()) {<small class="lookup-message">{{ dniLookupMessage() }}</small>}</div>
                <div class="field"><label for="nombreReceptor">{{ checkoutForm.controls.tipoComprobante.value === 'FACTURA' ? 'Razón social' : 'Nombres y apellidos' }} *</label><input id="nombreReceptor" class="input" formControlName="nombreReceptor" /></div>
                <div class="field full"><label for="direccionReceptor">{{ checkoutForm.controls.tipoComprobante.value === 'FACTURA' ? 'Dirección fiscal *' : 'Dirección' }}</label><input id="direccionReceptor" class="input" formControlName="direccionReceptor" /></div>
                <div class="field full"><label for="emailReceptor">Correo para el comprobante</label><input id="emailReceptor" class="input" type="email" formControlName="emailReceptor" /></div>
              </div>
            </section>

            @if (checkoutError()) { <div class="alert alert-danger">{{ checkoutError() }}</div> }
            <div class="checkout-actions"><button class="btn btn-outline" type="button" (click)="cerrarCheckout()">Cancelar</button><button class="btn btn-primary" type="submit" [disabled]="processingCheckout()">{{ processingCheckout() ? 'Procesando...' : 'Pagar ' + order.moneda + ' ' + (order.monto | number:'1.2-2') }}</button></div>
          </form>
        </div>
      }
    </section>
  `,
  styles: [`
    .finance-hero{display:flex;justify-content:space-between;align-items:center;gap:24px;padding:32px;border-radius:24px;background:linear-gradient(135deg,#082845,#176bc2);color:#fff}.finance-hero h1{color:#fff;font-size:clamp(2rem,4vw,3rem)}.finance-hero p{color:#d8e8fb}.finance-hero>div>span{color:#ffb05d;text-transform:uppercase;font-size:.78rem;font-weight:800;letter-spacing:.08em}.finance-hero .btn{color:#fff;border-color:#ffffff80}.payment-methods{display:grid;grid-template-columns:repeat(3,1fr);gap:14px}.payment-methods button{text-align:left;padding:18px;border-radius:16px;border:1px solid var(--c-border);background:#fff;cursor:pointer}.payment-methods button.active{border-color:var(--c-primary-500);box-shadow:0 0 0 3px var(--c-primary-100)}.payment-methods small{display:block;color:var(--c-text-muted);margin-top:4px}.section-head{display:flex;justify-content:space-between;align-items:end}.quote-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px}.quote-card{display:flex;flex-direction:column;gap:14px}.quote-code{color:var(--c-text-muted);font-size:.8rem;font-weight:700}.price{font-size:2rem;font-weight:800;color:var(--c-primary-900)}.breakdown{display:grid;grid-template-columns:repeat(2,1fr);gap:10px}.breakdown span{display:flex;justify-content:space-between;padding:10px;background:var(--c-surface-sunken);border-radius:10px;font-size:.85rem}.quote-actions{display:flex;align-items:center;flex-wrap:wrap;gap:10px;margin-top:auto}.payment-hold{display:flex;flex-direction:column;gap:3px;padding:12px;border-radius:12px;background:#eaf6ff;color:#083b66;width:100%}.payment-hold span{font-size:.84rem}.payment-table{padding:0;overflow:auto}.payment-table table{width:100%;border-collapse:collapse;min-width:950px}.payment-table th,.payment-table td{text-align:left;padding:14px;border-bottom:1px solid var(--c-border)}.payment-table th{font-size:.78rem;text-transform:uppercase;color:var(--c-text-muted)}.btn-sm{padding:7px 12px;font-size:.8rem}.checkout-overlay{position:fixed;inset:0;z-index:1000;background:#071b2dbd;display:flex;align-items:flex-start;justify-content:center;padding:28px;overflow:auto}.checkout-panel{width:min(920px,100%);background:#fff;border-radius:24px;padding:26px;box-shadow:0 28px 80px #00152c66;display:flex;flex-direction:column;gap:22px}.checkout-head{position:relative;display:grid;grid-template-columns:1fr auto;gap:20px;padding-right:45px}.checkout-head h2{margin:4px 0}.checkout-head>div>span{font-size:.75rem;text-transform:uppercase;font-weight:800;color:var(--c-primary-600)}.checkout-total{display:flex;flex-direction:column;text-align:right}.checkout-total strong{font-size:1.8rem;color:var(--c-primary-900)}.close-button{position:absolute;right:0;top:0;width:38px;height:38px;border:0;border-radius:50%;font-size:1.6rem;cursor:pointer}.method-box,.receipt-box{border:1px solid var(--c-border);border-radius:18px;padding:20px;background:#fbfdff}.qr-layout{display:grid;grid-template-columns:220px 1fr;gap:28px;align-items:center}.qr-box{display:flex;flex-direction:column;align-items:center;gap:6px;padding:14px;border-radius:16px;background:#fff;box-shadow:0 8px 24px #06294d1a}.qr-box img{width:180px;height:180px}.qr-box strong{font-size:1.3rem}.card-fields,.receipt-grid{display:grid;grid-template-columns:1fr 1fr;gap:14px}.full{grid-column:1/-1}.security-note{padding:10px;border-radius:10px;background:#e9f7ef;color:#165b35}.transfer-box{display:grid;grid-template-columns:1fr 1fr;gap:14px}.transfer-reference{grid-column:1/-1;display:flex;flex-direction:column;padding:16px;border-radius:12px;background:#eef5ff}.transfer-reference strong{font-size:1.3rem}.receipt-toggle{display:flex;border:1px solid var(--c-border);border-radius:12px;overflow:hidden}.receipt-toggle button{border:0;padding:10px 18px;background:#fff;cursor:pointer}.receipt-toggle button.active{background:var(--c-primary-700);color:#fff}.document-lookup{display:flex;gap:8px}.document-lookup .input{flex:1}.document-lookup .btn{white-space:nowrap}.lookup-message{display:block;margin-top:5px;color:var(--c-text-muted)}.checkout-actions{display:flex;justify-content:flex-end;gap:12px}@media(max-width:850px){.quote-grid{grid-template-columns:1fr}.payment-methods{grid-template-columns:1fr}.finance-hero{align-items:flex-start;flex-direction:column}.checkout-overlay{padding:10px}.checkout-panel{padding:18px}.checkout-head{grid-template-columns:1fr}.checkout-total{text-align:left}.qr-layout,.card-fields,.receipt-grid,.transfer-box{grid-template-columns:1fr}.full{grid-column:auto}.document-lookup{align-items:stretch;flex-direction:column}}
  `],
})
export class FinanzasComponent {
  private readonly financial = inject(FinancialService);
  private readonly toast = inject(ToastService);
  private readonly profileService = inject(CustomerProfileService);
  private readonly requestService = inject(CustomerRequestService);
  private readonly fb = inject(FormBuilder);

  readonly cotizaciones = signal<Cotizacion[]>([]);
  readonly pagos = signal<Pago[]>([]);
  readonly solicitudes = signal<Record<number, ServiceRequest>>({});
  readonly loading = signal(true);
  readonly processing = signal<number | null>(null);
  readonly processingCheckout = signal(false);
  readonly checkout = signal<CheckoutContext | null>(null);
  readonly checkoutError = signal<string | null>(null);
  readonly qrDataUrl = signal<string | null>(null);
  readonly consultandoDni = signal(false);
  readonly dniLookupMessage = signal<string | null>(null);
  readonly solicitudesPrecioFijo = computed(() => Object.values(this.solicitudes())
    .filter((request) => !request.requiereCotizacion && request.precioEstimado != null));
  readonly metodos: { value: MetodoPagoSimulado; label: string; detail: string }[] = [
    { value: 'YAPE_SIMULADO', label: 'Yape', detail: 'Confirmación inmediata' },
    { value: 'TARJETA_SIMULADA', label: 'Tarjeta', detail: 'Pago protegido' },
    { value: 'TRANSFERENCIA_SIMULADA', label: 'Transferencia bancaria', detail: 'Confirmación de la operación' },
  ];
  readonly checkoutForm = this.fb.nonNullable.group({
    metodo: ['YAPE_SIMULADO' as MetodoPagoSimulado, Validators.required],
    yapeTelefono: [''],
    yapeOperacion: [''],
    tarjetaTitular: [''],
    tarjetaNumero: [''],
    tarjetaVencimiento: [''],
    tarjetaCvv: [''],
    transferenciaBanco: [''],
    transferenciaTitular: [''],
    transferenciaOperacion: [''],
    tipoComprobante: ['BOLETA' as 'BOLETA' | 'FACTURA', Validators.required],
    numeroDocumento: ['', Validators.required],
    nombreReceptor: ['', Validators.required],
    direccionReceptor: [''],
    emailReceptor: ['', Validators.email],
  });

  constructor() { this.cargar(); }

  cargar(): void {
    this.loading.set(true);
    this.financial.listarCotizaciones().subscribe({
      next: (quotes) => {
        this.cotizaciones.set(quotes);
        [...new Set(quotes.map((quote) => quote.solicitudId))].forEach((id) => this.financial.obtenerSolicitud(id).subscribe({
          next: (request) => this.solicitudes.update((items) => ({ ...items, [id]: request })),
          error: () => undefined,
        }));
        this.loading.set(false);
      },
      error: () => { this.loading.set(false); this.toast.error('No se pudieron cargar las cotizaciones.'); },
    });
    this.financial.listarPagos().subscribe({ next: (items) => this.pagos.set(items), error: () => this.toast.error('No se pudo cargar el historial de pagos.') });
    this.profileService.loadMyProfile().subscribe({
      next: (profile) => {
        this.checkoutForm.patchValue({
          numeroDocumento: profile.dni ?? '',
          nombreReceptor: profile.nombre ?? `${profile.nombres ?? ''} ${profile.apellidos ?? ''}`.trim(),
          direccionReceptor: profile.direccion ?? '',
          emailReceptor: profile.emailContacto ?? profile.email ?? '',
        });
        this.requestService.listRequestsByClient(profile.id).subscribe({
          next: (requests) => this.solicitudes.update((items) => ({
            ...items,
            ...Object.fromEntries(requests.map((request) => [request.id, request])),
          })),
          error: () => this.toast.error('No se pudieron cargar tus solicitudes.'),
        });
      },
      error: () => this.toast.error('No se pudo identificar el perfil del cliente.'),
    });
  }

  solicitud(id: number): ServiceRequest | undefined { return this.solicitudes()[id]; }
  quoteTone(estado: string): string { return estado === 'ACEPTADA' ? 'badge-success' : estado === 'RECHAZADA' || estado === 'VENCIDA' ? 'badge-danger' : estado === 'ENVIADA' ? 'badge-warning' : 'badge-neutral'; }
  tienePago(cotizacionId: number, tipo: TipoPago): boolean { return this.pagos().some((pago) => pago.cotizacionId === cotizacionId && pago.tipoPago === tipo && pago.estado !== 'REEMBOLSADO'); }
  pagoCotizacion(quote: Cotizacion): Pago | undefined { return this.pagos().find((pago) => pago.cotizacionId === quote.id && pago.tipoPago === 'TOTAL' && pago.estado !== 'REEMBOLSADO'); }
  pagoPrecioFijo(solicitudId: number): Pago | undefined { return this.pagos().find((pago) => pago.solicitudId === solicitudId && pago.cotizacionId == null && pago.tipoPago === 'TOTAL' && pago.estado !== 'REEMBOLSADO'); }
  esCotizacionActiva(quote: Cotizacion): boolean { return quote.version === Math.max(...this.cotizaciones().filter((item) => item.solicitudId === quote.solicitudId).map((item) => item.version)); }
  puedePagarServicio(request?: ServiceRequest): boolean { return !!request?.tecnicoAsignadoId && ['ASIGNADA', 'EN_CAMINO', 'EN_PROCESO'].includes(request.estado); }
  metodoLegible(metodo: string): string { return metodo === 'YAPE_SIMULADO' ? 'Yape' : metodo === 'TARJETA_SIMULADA' ? 'Tarjeta' : metodo === 'TRANSFERENCIA_SIMULADA' ? 'Transferencia bancaria' : metodo.replace(/_/g, ' '); }
  estadoPagoLegible(estado: string): string { return estado === 'RETENIDO' ? 'Protegido por ServiYa' : estado === 'LIQUIDADO' ? 'Entregado al técnico' : estado.replace(/_/g, ' '); }

  aceptar(quote: Cotizacion): void {
    this.processing.set(quote.id);
    this.financial.aceptarCotizacion(quote.id).subscribe({ next: () => { this.processing.set(null); this.toast.success('Cotización aceptada. El precio quedó congelado.'); this.cargar(); }, error: () => { this.processing.set(null); this.toast.error('No se pudo aceptar la cotización.'); } });
  }

  rechazar(quote: Cotizacion): void {
    this.processing.set(quote.id);
    this.financial.rechazarCotizacion(quote.id).subscribe({ next: () => { this.processing.set(null); this.toast.info('Cotización rechazada.'); this.cargar(); }, error: () => { this.processing.set(null); this.toast.error('No se pudo rechazar la cotización.'); } });
  }

  abrirCheckoutCotizacion(quote: Cotizacion, tipoPago: TipoPago): void {
    const request = this.solicitud(quote.solicitudId);
    if (!request) { this.toast.error('No se pudo verificar el estado de la solicitud.'); return; }
    const monto = tipoPago === 'VISITA' ? quote.tarifaVisita : quote.total;
    this.abrirCheckout({
      request,
      quote,
      monto,
      moneda: quote.moneda,
      tipoPago,
      codigoPago: `SVY-${request.id}-${quote.id}-${tipoPago}`,
    });
  }

  abrirCheckoutPrecioFijo(request: ServiceRequest): void {
    if (!request.tecnicoAsignadoId || request.precioEstimado == null) {
      this.toast.error('La solicitud todavía no está lista para el pago.');
      return;
    }
    this.abrirCheckout({
      request,
      quote: null,
      monto: request.precioEstimado,
      moneda: 'PEN',
      tipoPago: 'TOTAL',
      codigoPago: `SVY-${request.id}-FIJO`,
    });
  }

  cerrarCheckout(): void {
    if (this.processingCheckout()) return;
    this.checkout.set(null);
    this.checkoutError.set(null);
    this.qrDataUrl.set(null);
  }

  seleccionarMetodo(metodo: MetodoPagoSimulado): void {
    this.checkoutForm.controls.metodo.setValue(metodo);
    this.checkoutError.set(null);
    if (metodo === 'YAPE_SIMULADO') this.generarQr();
  }

  seleccionarComprobante(tipo: 'BOLETA' | 'FACTURA'): void {
    this.checkoutForm.controls.tipoComprobante.setValue(tipo);
    this.checkoutForm.controls.numeroDocumento.setValue('');
    this.checkoutError.set(null);
    this.dniLookupMessage.set(null);
  }

  buscarDni(): void {
    const dni = this.checkoutForm.controls.numeroDocumento.value.replace(/\D/g, '');
    if (dni.length !== 8) {
      this.dniLookupMessage.set('Ingresa los 8 dígitos del DNI.');
      return;
    }
    this.consultandoDni.set(true);
    this.dniLookupMessage.set(null);
    this.financial.consultarDni(dni).subscribe({
      next: (identity) => {
        const nombre = [identity.nombres, identity.apellidoPaterno, identity.apellidoMaterno]
          .filter(Boolean).join(' ').trim();
        this.checkoutForm.controls.nombreReceptor.setValue(nombre || identity.nombreCompleto);
        this.consultandoDni.set(false);
        this.dniLookupMessage.set('Datos encontrados. Confirma que el nombre sea correcto.');
      },
      error: (err) => {
        this.consultandoDni.set(false);
        this.dniLookupMessage.set(err?.status === 503
          ? 'La consulta automática no está configurada en MS6. Puedes completar el nombre manualmente.'
          : (err?.error?.message ?? 'No se pudo consultar el DNI. Puedes completar los datos manualmente.'));
      },
    });
  }

  procesarCheckout(): void {
    const order = this.checkout();
    if (!order) return;
    const validationError = this.validarCheckout();
    if (validationError) {
      this.checkoutError.set(validationError);
      this.checkoutForm.markAllAsTouched();
      return;
    }

    const values = this.checkoutForm.getRawValue();
    const paymentReference = this.referenciaMetodo(values.metodo);
    const titular = values.metodo === 'TARJETA_SIMULADA'
      ? values.tarjetaTitular.trim()
      : values.metodo === 'TRANSFERENCIA_SIMULADA'
        ? values.transferenciaTitular.trim()
        : values.yapeTelefono.trim();
    const storageKey = order.quote
      ? `serviya.idempotency.${order.quote.id}.${order.tipoPago}`
      : `serviya.idempotency.request.${order.request.id}.${order.tipoPago}`;
    let idempotencyKey = localStorage.getItem(storageKey);
    if (!idempotencyKey) { idempotencyKey = createIdempotencyKey(); localStorage.setItem(storageKey, idempotencyKey); }

    this.processingCheckout.set(true);
    this.checkoutError.set(null);
    this.financial.crearPago({
      solicitudId: order.request.id,
      clienteId: order.request.clienteId,
      tecnicoId: order.request.tecnicoAsignadoId,
      cotizacionId: order.quote?.id ?? null,
      monto: order.monto,
      metodo: values.metodo,
      idempotencyKey,
      tipoPago: order.tipoPago,
      referenciaMetodo: paymentReference,
      titularMetodo: titular,
      tipoComprobante: values.tipoComprobante,
      tipoDocumento: values.tipoComprobante === 'FACTURA' ? 'RUC' : 'DNI',
      numeroDocumento: values.numeroDocumento.replace(/\D/g, ''),
      nombreReceptor: values.nombreReceptor.trim(),
      direccionReceptor: values.direccionReceptor.trim() || null,
      emailReceptor: values.emailReceptor.trim() || null,
    }).subscribe({
      next: (pago) => {
        this.processingCheckout.set(false);
        this.checkout.set(null);
        this.toast.success(order.tipoPago === 'VISITA' ? 'Pago de visita registrado y comprobante generado.' : 'Pago protegido por ServiYa y comprobante generado.');
        this.cargar();
        this.verComprobante(pago);
      },
      error: (err) => {
        this.processingCheckout.set(false);
        this.checkoutError.set(err?.error?.message ?? 'No se pudo procesar el pago. Revisa los datos ingresados.');
      },
    });
  }

  verComprobante(pago: Pago): void {
    const receiptWindow = window.open('', '_blank', 'width=760,height=900');
    this.financial.obtenerComprobante(pago.id).subscribe({
      next: (receipt) => this.renderComprobante(receiptWindow, receipt, pago),
      error: () => {
        receiptWindow?.close();
        this.toast.error('No se pudo abrir el comprobante.');
      },
    });
  }

  confirmarServicio(pago: Pago): void {
    if (!confirm('Confirma únicamente si el técnico realizó y solucionó el trabajo. La solicitud se completará y un trabajador verificará el desembolso.')) return;
    this.processing.set(pago.id);
    this.financial.confirmarServicio(pago.id).subscribe({
      next: () => { this.processing.set(null); this.toast.success('Trabajo confirmado. El desembolso quedó pendiente de verificación.'); this.cargar(); },
      error: () => { this.processing.set(null); this.toast.error('No se pudo confirmar el trabajo.'); },
    });
  }

  private abrirCheckout(order: CheckoutContext): void {
    this.checkout.set(order);
    this.checkoutError.set(null);
    this.dniLookupMessage.set(null);
    this.checkoutForm.patchValue({
      metodo: 'YAPE_SIMULADO',
      yapeTelefono: '',
      yapeOperacion: '',
      tarjetaTitular: '',
      tarjetaNumero: '',
      tarjetaVencimiento: '',
      tarjetaCvv: '',
      transferenciaBanco: '',
      transferenciaTitular: '',
      transferenciaOperacion: '',
    });
    this.generarQr();
  }

  private generarQr(): void {
    const order = this.checkout();
    if (!order) return;
    const payload = JSON.stringify({
      comercio: 'ServiYa',
      codigo: order.codigoPago,
      solicitudId: order.request.id,
      moneda: order.moneda,
      monto: Number(order.monto.toFixed(2)),
    });
    QRCode.toDataURL(payload, { width: 360, margin: 2, errorCorrectionLevel: 'M' })
      .then((url) => this.qrDataUrl.set(url))
      .catch(() => this.checkoutError.set('No se pudo generar el código QR.'));
  }

  private validarCheckout(): string | null {
    const values = this.checkoutForm.getRawValue();
    if (this.checkoutForm.controls.emailReceptor.invalid) return 'El correo del comprobante no es válido.';
    if (!values.nombreReceptor.trim()) return 'Completa el nombre o razón social del comprobante.';
    const document = values.numeroDocumento.replace(/\D/g, '');
    if (values.tipoComprobante === 'BOLETA' && document.length !== 8) return 'Ingresa un DNI válido de 8 dígitos.';
    if (values.tipoComprobante === 'FACTURA' && document.length !== 11) return 'Ingresa un RUC válido de 11 dígitos.';
    if (values.tipoComprobante === 'FACTURA' && !values.direccionReceptor.trim()) return 'La dirección fiscal es obligatoria para una factura.';

    if (values.metodo === 'YAPE_SIMULADO') {
      if (!/^9\d{8}$/.test(values.yapeTelefono.replace(/\D/g, ''))) return 'Ingresa el celular de 9 dígitos asociado a Yape.';
      if (values.yapeOperacion.trim().length < 3) return 'Ingresa el código de seguridad u operación de Yape.';
    }
    if (values.metodo === 'TARJETA_SIMULADA') {
      const card = values.tarjetaNumero.replace(/\D/g, '');
      if (!values.tarjetaTitular.trim()) return 'Ingresa el nombre del titular de la tarjeta.';
      if (card.length < 13 || card.length > 19 || !luhnValid(card)) return 'El número de tarjeta no es válido.';
      if (!validExpiry(values.tarjetaVencimiento)) return 'La fecha de vencimiento no es válida.';
      if (!/^\d{3,4}$/.test(values.tarjetaCvv)) return 'El CVV debe tener 3 o 4 dígitos.';
    }
    if (values.metodo === 'TRANSFERENCIA_SIMULADA') {
      if (!values.transferenciaBanco) return 'Selecciona el banco de origen.';
      if (!values.transferenciaTitular.trim()) return 'Ingresa el titular de la cuenta.';
      if (values.transferenciaOperacion.trim().length < 4) return 'Ingresa el número de operación de la transferencia.';
    }
    return null;
  }

  private referenciaMetodo(metodo: MetodoPagoSimulado): string {
    const values = this.checkoutForm.getRawValue();
    if (metodo === 'YAPE_SIMULADO') return `YAPE-${values.yapeOperacion.trim()}`;
    if (metodo === 'TARJETA_SIMULADA') {
      const card = values.tarjetaNumero.replace(/\D/g, '');
      return `TARJETA-****${card.slice(-4)}`;
    }
    return `${values.transferenciaBanco.toUpperCase()}-${values.transferenciaOperacion.trim()}`;
  }

  private renderComprobante(receiptWindow: Window | null, receipt: ComprobantePago, pago: Pago): void {
    if (!receiptWindow) {
      this.toast.info('El navegador bloqueó la ventana del comprobante. Habilita las ventanas emergentes.');
      return;
    }
    const html = `<!doctype html><html lang="es"><head><meta charset="utf-8"><title>${escapeHtml(receipt.tipo)} ${escapeHtml(receipt.serie)}-${escapeHtml(receipt.numero)}</title><style>body{font-family:Arial,sans-serif;color:#102a43;margin:0;padding:32px}.sheet{max-width:680px;margin:auto;border:1px solid #d8e2ec;border-radius:18px;padding:30px}.head{display:flex;justify-content:space-between;gap:20px}.brand{font-size:28px;font-weight:800;color:#0967c2}.doc{text-align:right;border:2px solid #0967c2;border-radius:12px;padding:12px}.doc strong{display:block;font-size:20px}.grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin:24px 0}.box{background:#f4f8fc;padding:12px;border-radius:10px}.box small{display:block;color:#627d98}.total{display:flex;justify-content:space-between;font-size:24px;font-weight:800;border-top:2px solid #102a43;padding-top:16px}.note{margin-top:24px;font-size:12px;color:#627d98}.actions{text-align:center;margin:22px}.actions button{padding:11px 20px;background:#0967c2;color:white;border:0;border-radius:9px}@media print{.actions{display:none}.sheet{border:0}}</style></head><body><div class="sheet"><div class="head"><div><div class="brand">ServiYa</div><p>Servicios técnicos protegidos</p></div><div class="doc"><span>${escapeHtml(receipt.tipo)}</span><strong>${escapeHtml(receipt.serie)}-${escapeHtml(receipt.numero)}</strong></div></div><div class="grid"><div class="box"><small>Cliente</small><strong>${escapeHtml(receipt.nombreReceptor)}</strong></div><div class="box"><small>${escapeHtml(receipt.tipoDocumento)}</small><strong>${escapeHtml(receipt.numeroDocumento)}</strong></div><div class="box"><small>Solicitud</small><strong>#${pago.solicitudId}</strong></div><div class="box"><small>Fecha de emisión</small><strong>${new Date(receipt.emitidoAt).toLocaleString('es-PE')}</strong></div><div class="box"><small>Método</small><strong>${escapeHtml(this.metodoLegible(pago.metodo))}</strong></div><div class="box"><small>Operación</small><strong>${escapeHtml(pago.referenciaMetodo ?? '-')}</strong></div></div><p><strong>Servicio técnico ServiYa</strong><br>Pago protegido asociado a la solicitud #${pago.solicitudId}.</p><div class="total"><span>Total</span><span>${escapeHtml(receipt.moneda)} ${receipt.total.toFixed(2)}</span></div><p class="note">Comprobante generado por ServiYa. Su validez tributaria electrónica dependerá de la futura integración del emisor con SUNAT, PSE u OSE.</p></div><div class="actions"><button onclick="window.print()">Imprimir o guardar en PDF</button></div></body></html>`;
    receiptWindow.document.open();
    receiptWindow.document.write(html);
    receiptWindow.document.close();
  }
}

interface CheckoutContext {
  request: ServiceRequest;
  quote: Cotizacion | null;
  monto: number;
  moneda: string;
  tipoPago: TipoPago;
  codigoPago: string;
}

function createIdempotencyKey(): string {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto ? crypto.randomUUID() : `pay-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}

function luhnValid(value: string): boolean {
  let sum = 0;
  let doubleDigit = false;
  for (let index = value.length - 1; index >= 0; index -= 1) {
    let digit = Number(value[index]);
    if (doubleDigit) {
      digit *= 2;
      if (digit > 9) digit -= 9;
    }
    sum += digit;
    doubleDigit = !doubleDigit;
  }
  return sum % 10 === 0;
}

function validExpiry(value: string): boolean {
  const match = /^(0[1-9]|1[0-2])\/(\d{2})$/.exec(value.trim());
  if (!match) return false;
  const month = Number(match[1]);
  const year = 2000 + Number(match[2]);
  const endOfMonth = new Date(year, month, 0, 23, 59, 59);
  return endOfMonth >= new Date();
}

function escapeHtml(value: string): string {
  return value.replace(/[&<>'"]/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;',
  })[character] ?? character);
}

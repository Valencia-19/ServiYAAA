import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { CuentaDesembolso, Pago } from '../../../core/models/financial.models';
import { FinancialService } from '../../../core/services/financial.service';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';

@Component({
  selector: 'app-tecnico-pagos', standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './pagos.component.html', styleUrl: './pagos.component.scss',
})
export class PagosComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly financial = inject(FinancialService);
  private readonly tecnicoService = inject(TecnicoService);
  private readonly toast = inject(ToastService);
  readonly loading = signal(true); readonly saving = signal(false);
  readonly tecnicoId = signal<number | null>(null); readonly cuenta = signal<CuentaDesembolso | null>(null);
  readonly pagos = signal<Pago[]>([]);
  readonly form = this.fb.nonNullable.group({
    metodo: ['YAPE' as 'YAPE' | 'CUENTA_BANCARIA', Validators.required], titular: ['', Validators.required],
    tipoDocumento: ['DNI' as 'DNI' | 'CE', Validators.required], numeroDocumento: ['', Validators.required],
    telefonoYape: [''], banco: [''], numeroCuenta: [''], cci: [''],
  });

  ngOnInit(): void {
    forkJoin({
      tecnico: this.tecnicoService.obtenerMiPerfil(),
      pagos: this.financial.listarPagosTecnico(),
      cuenta: this.financial.obtenerCuentaDesembolso().pipe(catchError(() => of(null))),
    }).subscribe({ next: ({ tecnico, pagos, cuenta }) => {
      this.loading.set(false); this.tecnicoId.set(tecnico.id); this.pagos.set(pagos); this.cuenta.set(cuenta);
      if (cuenta) this.form.patchValue({
        metodo: cuenta.metodo, titular: cuenta.titular, tipoDocumento: cuenta.tipoDocumento,
        numeroDocumento: cuenta.numeroDocumento, telefonoYape: cuenta.telefonoYape ?? '',
        banco: cuenta.banco ?? '', numeroCuenta: cuenta.numeroCuenta ?? '', cci: cuenta.cci ?? '',
      });
    }, error: (err) => { this.loading.set(false); this.toast.error(extractErrorMessage(err, 'No se pudo cargar la información de pagos.')); } });
  }

  guardar(): void {
    const tecnicoId = this.tecnicoId(); if (!tecnicoId) return;
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const value = this.form.getRawValue();
    if (value.metodo === 'YAPE' && !value.telefonoYape.trim()) { this.toast.info('Ingresa el número asociado a Yape.'); return; }
    if (value.metodo === 'CUENTA_BANCARIA' && (!value.banco.trim() || !value.numeroCuenta.trim() || !value.cci.trim())) {
      this.toast.info('Completa banco, número de cuenta y CCI.'); return;
    }
    this.saving.set(true);
    this.financial.guardarCuentaDesembolso({ tecnicoId, ...value }).subscribe({
      next: (cuenta) => { this.saving.set(false); this.cuenta.set(cuenta); this.toast.success('Cuenta de desembolso guardada.'); },
      error: (err) => { this.saving.set(false); this.toast.error(extractErrorMessage(err, 'No se pudo guardar la cuenta.')); },
    });
  }

  descargar(pago: Pago): void {
    const receiptWindow = window.open('', '_blank', 'width=760,height=900');
    this.financial.obtenerComprobanteDesembolso(pago.id).subscribe({ next: (c) => {
      if (!receiptWindow) { this.toast.info('Permite ventanas emergentes para abrir el comprobante.'); return; }
      receiptWindow.document.write(`<!doctype html><html><head><meta charset="utf-8"><title>${safe(c.codigo)}</title><style>body{font-family:Arial,sans-serif;color:#102a43;padding:40px}.head{border-bottom:3px solid #1672c4;padding-bottom:18px}.code{color:#1672c4;font-weight:800}.amount{font-size:32px;color:#08743b;font-weight:800}.grid{display:grid;grid-template-columns:1fr 1fr;gap:18px;margin:28px 0}.box{padding:16px;background:#f4f8fc;border-radius:12px}.box small{display:block;color:#627d98;margin-bottom:6px}.foot{margin-top:35px;color:#627d98;font-size:13px}@media print{button{display:none}}</style></head><body><div class="head"><div class="code">${safe(c.codigo)}</div><h1>Comprobante de desembolso</h1><p>ServiYa · Pago al técnico</p></div><div class="grid"><div class="box"><small>Técnico</small><strong>${safe(c.tecnicoNombre)}</strong><br>ID #${c.tecnicoId}</div><div class="box"><small>Solicitud</small><strong>#${c.solicitudId}</strong><br>Pago #${c.pagoId}</div><div class="box"><small>Destino</small><strong>${safe(c.metodoDestino)}</strong><br>${safe(c.destino)}</div><div class="box"><small>Número de operación</small><strong>${safe(c.numeroOperacion)}</strong></div></div><p>Monto neto depositado</p><div class="amount">S/ ${Number(c.monto).toFixed(2)}</div><p class="foot">Emitido: ${new Date(c.emitidoAt).toLocaleString('es-PE')} · Este comprobante fue generado automáticamente por ServiYa.</p><button onclick="window.print()">Imprimir o guardar en PDF</button></body></html>`);
      receiptWindow.document.close();
    }, error: () => { receiptWindow?.close(); this.toast.error('No se pudo abrir el comprobante.'); } });
  }
}

function safe(value: unknown): string {
  return String(value ?? '').replace(/[&<>'"]/g, (char) => ({ '&':'&amp;', '<':'&lt;', '>':'&gt;', "'":'&#39;', '"':'&quot;' }[char] ?? char));
}

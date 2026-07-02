import { Component, ElementRef, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { DIAS_SEMANA, DisponibilidadResponse } from '../../../core/models/tecnico.models';

@Component({
  selector: 'app-disponibilidad',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './disponibilidad.component.html',
  styleUrl: './disponibilidad.component.scss',
})
export class DisponibilidadComponent implements OnInit {
  @ViewChild('formCard') private formCard?: ElementRef<HTMLElement>;

  private readonly fb = inject(FormBuilder);
  private readonly tecnicoService = inject(TecnicoService);
  private readonly toast = inject(ToastService);
  private readonly diaHoy = this.obtenerDiaActual();

  readonly dias = DIAS_SEMANA;
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly disponibilidad = signal<DisponibilidadResponse[]>([]);
  private tecnicoId: number | null = null;

  readonly disponibleHoy = computed(() => this.horariosDia(this.diaHoy).length > 0);
  readonly diasActivos = computed(() => this.dias.filter((dia) => this.horariosDia(dia.value).length > 0).length);
  readonly bloquesHoy = computed(() => this.horariosDia(this.diaHoy).length);
  readonly horasDisponiblesSemana = computed(() => {
    const minutos = this.disponibilidad().reduce((total, item) => total + this.duracionMinutos(item), 0);
    const horas = minutos / 60;
    return Number.isInteger(horas) ? String(horas) : horas.toFixed(1);
  });
  readonly proximoTurno = computed(() => {
    const turnos = this.disponibilidad()
      .map((item) => ({
        item,
        orden: this.distanciaDia(item.diaSemana) * 1440 + this.minutosDesdeMedianoche(item.horaInicio),
      }))
      .sort((a, b) => a.orden - b.orden);
    return turnos[0]?.item ?? null;
  });
  readonly proximosTurnos = computed(() => {
    return this.disponibilidad()
      .map((item) => ({
        item,
        orden: this.distanciaDia(item.diaSemana) * 1440 + this.minutosDesdeMedianoche(item.horaInicio),
      }))
      .sort((a, b) => a.orden - b.orden)
      .slice(0, 4)
      .map(({ item }) => item);
  });

  readonly form = this.fb.nonNullable.group({
    diaSemana: [this.diaHoy, [Validators.required]],
    horaInicio: ['08:00', [Validators.required]],
    horaFin: ['17:00', [Validators.required]],
  });

  ngOnInit(): void {
    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (t) => {
        this.tecnicoId = t.id;
        this.cargar();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No existe un perfil tecnico para el usuario autenticado'));
      },
    });
  }

  private cargar(): void {
    this.tecnicoService.listarDisponibilidad(this.tecnicoId!).subscribe({
      next: (list) => {
        this.loading.set(false);
        this.disponibilidad.set(list);
        if (list.length === 0) {
          this.mostrarFormulario.set(true);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err));
      },
    });
  }

  diaLabel(value: number): string {
    return this.dias.find((d) => d.value === value)?.label ?? String(value);
  }

  horariosDia(value: number): DisponibilidadResponse[] {
    return this.disponibilidad()
      .filter((item) => item.diaSemana === value)
      .sort((a, b) => this.minutosDesdeMedianoche(a.horaInicio) - this.minutosDesdeMedianoche(b.horaInicio));
  }

  agregar(): void {
    if (this.form.invalid || !this.tecnicoId) {
      this.form.markAllAsTouched();
      return;
    }
    const { horaInicio, horaFin } = this.form.getRawValue();
    if (horaFin <= horaInicio) {
      this.toast.error('La hora de fin debe ser posterior a la hora de inicio.');
      return;
    }
    this.saving.set(true);
    this.tecnicoService.agregarDisponibilidad(this.tecnicoId, this.form.getRawValue()).subscribe({
      next: (d) => {
        this.saving.set(false);
        this.disponibilidad.update((list) => [...list, d]);
        this.mostrarFormulario.set(false);
        this.toast.success('Disponibilidad agregada.');
      },
      error: (err) => {
        this.saving.set(false);
        this.toast.error(extractErrorMessage(err, 'No se pudo agregar la disponibilidad.'));
      },
    });
  }

  abrirFormulario(diaSemana?: number): void {
    if (diaSemana) {
      this.form.patchValue({ diaSemana });
    }
    this.mostrarFormulario.set(true);
    setTimeout(() => this.formCard?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'center' }), 0);
  }

  cerrarFormulario(): void {
    this.mostrarFormulario.set(false);
    this.form.reset({ diaSemana: this.diaHoy, horaInicio: '08:00', horaFin: '17:00' });
  }

  aplicarTurno(diaSemana: number, horaInicio: string, horaFin: string): void {
    this.form.patchValue({ diaSemana, horaInicio, horaFin });
    this.abrirFormulario(diaSemana);
  }

  eliminar(d: DisponibilidadResponse): void {
    if (!this.tecnicoId) return;
    this.tecnicoService.eliminarDisponibilidad(this.tecnicoId, d.id).subscribe({
      next: () => {
        this.disponibilidad.update((list) => list.filter((x) => x.id !== d.id));
        this.toast.success('Disponibilidad eliminada.');
      },
      error: (err) => this.toast.error(extractErrorMessage(err)),
    });
  }

  formatearHora(value: string): string {
    const [h = '00', m = '00'] = value.split(':');
    return `${h.padStart(2, '0')}:${m.padStart(2, '0')}`;
  }

  diaCorto(value: number): string {
    return this.diaLabel(value).slice(0, 3).toUpperCase();
  }

  duracionTexto(item: DisponibilidadResponse): string {
    const minutos = this.duracionMinutos(item);
    const horas = Math.floor(minutos / 60);
    const resto = minutos % 60;
    if (horas && resto) return `${horas}h ${resto}m`;
    if (horas) return `${horas}h`;
    return `${resto}m`;
  }

  private duracionMinutos(item: DisponibilidadResponse): number {
    return Math.max(0, this.minutosDesdeMedianoche(item.horaFin) - this.minutosDesdeMedianoche(item.horaInicio));
  }

  private minutosDesdeMedianoche(value: string): number {
    const [h = '0', m = '0'] = value.split(':');
    return Number(h) * 60 + Number(m);
  }

  private obtenerDiaActual(): number {
    const day = new Date().getDay();
    return day === 0 ? 7 : day;
  }

  private distanciaDia(diaSemana: number): number {
    return (diaSemana - this.diaHoy + 7) % 7;
  }
}

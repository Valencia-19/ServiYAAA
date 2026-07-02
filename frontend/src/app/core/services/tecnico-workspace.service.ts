import { Injectable } from '@angular/core';
import { AsignacionResponse } from '../models/asignacion.models';
import { EstadoTrabajoTecnico, TecnicoProfileProgress } from '../models/tecnico-workspace.models';
import { TecnicoResponse } from '../models/tecnico.models';

@Injectable({ providedIn: 'root' })
export class TecnicoWorkspaceService {
  calcularProgresoPerfil(tecnico: TecnicoResponse | null): TecnicoProfileProgress {
    const checks = [
      { ok: !!tecnico?.nombre, label: 'Nombre publico' },
      { ok: !!tecnico?.telefono, label: 'Telefono' },
      { ok: !!tecnico?.descripcion, label: 'Descripcion profesional' },
      { ok: tecnico?.lat != null && tecnico?.lng != null, label: 'Ubicacion' },
      { ok: !!tecnico?.activo, label: 'Disponibilidad activa' },
    ];
    const completed = checks.filter((item) => item.ok).length;

    return {
      percent: Math.round((completed / checks.length) * 100),
      missing: checks.filter((item) => !item.ok).map((item) => item.label),
    };
  }

  contarTrabajosPorEstado(trabajos: AsignacionResponse[], estado: EstadoTrabajoTecnico): number {
    return trabajos.filter((trabajo) => this.normalizarEstadoTrabajo(trabajo.estado) === estado).length;
  }

  normalizarEstadoTrabajo(estado: string): EstadoTrabajoTecnico {
    if (estado === 'EN_CURSO') return 'EN_CURSO';
    if (estado === 'FINALIZADO' || estado === 'FINALIZADA') return 'FINALIZADO';
    if (estado === 'CANCELADO' || estado === 'CANCELADA') return 'CANCELADO';
    return 'PENDIENTE';
  }
}

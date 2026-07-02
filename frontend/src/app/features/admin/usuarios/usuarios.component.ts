import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { UsuarioAdminResponse } from '../../../core/models/auth.models';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';

@Component({
  selector: 'app-admin-usuarios',
  standalone: true,
  imports: [FormsModule, DatePipe],
  templateUrl: './usuarios.component.html',
  styleUrl: './usuarios.component.scss',
})
export class UsuariosComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly usuarios = signal<UsuarioAdminResponse[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly procesandoId = signal<number | null>(null);
  readonly texto = signal('');
  readonly rol = signal('TODOS');
  readonly estado = signal('TODOS');

  readonly filtrados = computed(() => {
    const query = this.texto().trim().toLowerCase();
    return this.usuarios().filter((usuario) => {
      const coincideTexto = !query || usuario.nombre.toLowerCase().includes(query)
        || usuario.email.toLowerCase().includes(query);
      const coincideRol = this.rol() === 'TODOS' || usuario.roles.includes(this.rol() as never);
      const coincideEstado = this.estado() === 'TODOS'
        || (this.estado() === 'ACTIVOS' ? usuario.enabled : !usuario.enabled);
      return coincideTexto && coincideRol && coincideEstado;
    });
  });

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.loading.set(true);
    this.auth.listarUsuariosAdmin().subscribe({
      next: (usuarios) => { this.usuarios.set(usuarios); this.loading.set(false); },
      error: (err) => {
        this.error.set(extractErrorMessage(err, 'No se pudo cargar el directorio de usuarios.'));
        this.loading.set(false);
      },
    });
  }

  cambiarEstado(usuario: UsuarioAdminResponse): void {
    const accion = usuario.enabled ? 'desactivar' : 'reactivar';
    if (!confirm(`¿Deseas ${accion} la cuenta de ${usuario.nombre}?`)) return;
    this.procesandoId.set(usuario.id);
    this.auth.cambiarEstadoUsuario(usuario.id, !usuario.enabled).subscribe({
      next: (actualizado) => {
        this.usuarios.update((items) => items.map((item) => item.id === actualizado.id ? actualizado : item));
        this.procesandoId.set(null);
        this.toast.success(`Cuenta ${actualizado.enabled ? 'reactivada' : 'desactivada'} correctamente.`);
      },
      error: (err) => {
        this.procesandoId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo cambiar el estado de la cuenta.'));
      },
    });
  }
}

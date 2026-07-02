import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.scss',
})
export class LandingComponent {
  readonly pasos = [
    { titulo: 'Cuéntanos qué necesitas', texto: 'Elige la categoría y describe el servicio que buscas.', icon: '01' },
    { titulo: 'Recibe técnicos cercanos', texto: 'Te conectamos con profesionales calificados cerca de ti.', icon: '02' },
    { titulo: 'Servicio realizado', texto: 'Confirma el trabajo y califica tu experiencia.', icon: '03' },
  ];

  readonly categorias = [
    { nombre: 'Electricidad', icon: 'EL' },
    { nombre: 'Plomería', icon: 'PL' },
    { nombre: 'Gasfitería', icon: 'GA' },
    { nombre: 'Limpieza', icon: 'LI' },
    { nombre: 'Pintura', icon: 'PI' },
    { nombre: 'Carpintería', icon: 'CA' },
  ];

  readonly capacidadesDisponibles = [
    'Registro e inicio de sesión',
    'Postulación y documentos por URL',
    'Perfil, especialidades y disponibilidad',
    'Revisión administrativa de postulaciones',
  ];
}

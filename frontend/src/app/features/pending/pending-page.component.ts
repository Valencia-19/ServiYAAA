import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { PendingFeatureComponent } from '../../shared/ui/pending-feature/pending-feature.component';

@Component({
  selector: 'app-pending-page',
  standalone: true,
  imports: [PendingFeatureComponent],
  template: `
    <app-pending-feature [titulo]="titulo" [descripcion]="descripcion" [endpoint]="endpoint" />
  `,
})
export class PendingPageComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly data = this.route.snapshot.data;

  readonly titulo: string = this.data['titulo'] ?? 'Próximamente';
  readonly descripcion: string =
    this.data['descripcion'] ?? 'Esta sección estará disponible cuando el backend exponga el endpoint correspondiente.';
  readonly endpoint: string | undefined = this.data['endpoint'];
}

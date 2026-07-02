import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="not-found">
      <img src="assets/logo/logo-navy.png" alt="ServiYa" />
      <h1>404</h1>
      <p>No encontramos la página que buscas.</p>
      <a routerLink="/" class="btn btn-primary">Volver al inicio</a>
    </div>
  `,
  styles: [
    `
      .not-found {
        min-height: 100vh;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        gap: var(--sp-3);
        text-align: center;
        padding: var(--sp-5);
      }
      .not-found img { height: 56px; margin-bottom: var(--sp-3); }
      .not-found h1 { font-size: 4rem; margin: 0; color: var(--c-primary-700); }
    `,
  ],
})
export class NotFoundComponent {}

import { Component, Input } from '@angular/core';
import { RouterLink } from '@angular/router';

type AuthVisualMode = 'login' | 'register' | 'recover';

@Component({
  selector: 'app-auth-layout',
  standalone: true,
  imports: [RouterLink],
  template: `
    <main class="auth-page" [class.register]="visualMode === 'register'" [class.recover]="visualMode === 'recover'">
      <section class="auth-stage">
        <aside class="auth-hero" aria-label="ServiYa">
          <div class="hero-overlay"></div>
          <a routerLink="/" class="brand-link" aria-label="Ir al inicio">
            <img src="assets/logo/logo-light.png" alt="ServiYa" />
          </a>

          <div class="hero-copy">
            <span class="eyebrow">{{ eyebrow }}</span>
            <h2>
              {{ brandTitle }}
              @if (accentTitle) {
                <span>{{ accentTitle }}</span>
              }
            </h2>
            <p>{{ brandText }}</p>
          </div>

          @if (visualMode === 'recover') {
            <div class="recover-illustration" aria-hidden="true">
              <span class="mail-phone">
                <i></i>
              </span>
              <span class="mail-check"></span>
              <span class="mail-lock"></span>
            </div>
          }

          <div class="benefits">
            @for (benefit of benefits; track benefit.title; let i = $index) {
              <div class="benefit">
                <span
                  class="benefit-icon"
                  [class.icon-account]="i === 0"
                  [class.icon-shield]="i === 1"
                  [class.icon-bolt]="i === 2"
                  aria-hidden="true"
                >
                  <i></i>
                </span>
                <div>
                  <strong>{{ benefit.title }}</strong>
                  <small>{{ benefit.text }}</small>
                </div>
              </div>
            }
          </div>

          <div class="help-card">
            <span>?</span>
            <div>
              <strong>{{ sceneTitle }}</strong>
              <small>{{ sceneText }}</small>
            </div>
          </div>
        </aside>

        <section class="auth-form-pane">
          <div class="auth-card">
            <ng-content></ng-content>
          </div>
        </section>

        <aside class="register-visual" aria-hidden="true"></aside>
      </section>
    </main>
  `,
  styles: [
    `
      :host {
        display: block;
        height: 100vh;
        overflow: hidden;
        background: #f5f7fb;
      }

      .auth-page {
        height: 100vh;
        display: grid;
        place-items: center;
        padding: 18px;
      }

      .auth-stage {
        width: min(1660px, 100%);
        height: min(760px, calc(100vh - 36px));
        min-height: 0;
        display: grid;
        grid-template-columns: 1.32fr .9fr;
        overflow: hidden;
        border: 1px solid rgba(205,213,227,.92);
        border-radius: 8px;
        background: #fff;
        box-shadow: 0 24px 72px rgba(10,37,64,.16);
      }

      .register .auth-stage {
        grid-template-columns: .72fr .95fr .72fr;
        background:
          radial-gradient(circle at 16% 86%, rgba(30,136,229,.1), transparent 18%),
          radial-gradient(circle at 23% 88%, rgba(30,136,229,.08), transparent 15%),
          linear-gradient(180deg, #f8fbff 0%, #fff 100%);
      }

      .recover .auth-stage {
        grid-template-columns: 1fr 1fr;
        background:
          radial-gradient(circle at 10% 88%, rgba(30,136,229,.12), transparent 22%),
          radial-gradient(circle at 42% 18%, rgba(30,136,229,.08), transparent 24%),
          linear-gradient(135deg, #f7fbff 0%, #ffffff 50%, #eef6ff 100%);
      }

      .auth-hero {
        position: relative;
        overflow: hidden;
        display: grid;
        grid-template-rows: auto minmax(0, 1fr) auto auto;
        gap: clamp(10px, 1.2vh, 14px);
        padding: clamp(22px, 2.35vw, 38px);
        color: #fff;
        background-image: url('/assets/auth/auth-technician-hero.png');
        background-size: cover;
        background-position: 58% center;
      }

      .hero-overlay {
        position: absolute;
        inset: 0;
        background:
          linear-gradient(90deg, rgba(5,28,55,.96) 0%, rgba(7,36,68,.86) 35%, rgba(10,37,64,.42) 62%, rgba(255,109,0,.18) 100%),
          radial-gradient(circle at 78% 82%, rgba(255,109,0,.42), transparent 29%);
      }

      .register .hero-overlay {
        background:
          radial-gradient(circle at 8% 80%, rgba(30,136,229,.1), transparent 18%),
          radial-gradient(circle at 38% 92%, rgba(30,136,229,.08), transparent 18%),
          linear-gradient(180deg, rgba(248,251,255,.98), rgba(255,255,255,.9));
      }

      .recover .hero-overlay {
        display: none;
      }

      .brand-link,
      .hero-copy,
      .benefits,
      .help-card {
        position: relative;
        z-index: 1;
      }

      .brand-link {
        display: inline-flex;
        width: fit-content;
      }

      .brand-link img {
        width: clamp(190px, 15vw, 260px);
        object-fit: contain;
        filter: drop-shadow(0 12px 24px rgba(0,0,0,.18));
      }

      .register .hero-copy,
      .register .help-card {
        display: none;
      }

.register .auth-hero {
  color: var(--c-primary-900);

  background: linear-gradient(
    90deg,
    #fff4e8 0%,
    #ffe7c4 25%,
    #ffd29a 50%,
    #ffb86b 75%,
    #ff8f1f 100%
  );

  padding: clamp(30px, 3.3vw, 48px);
  align-content: center;
  min-height: 0;
  height: 100%;
}
      .recover .auth-hero {
        color: var(--c-primary-900);
        background-image: none;
        grid-template-rows: auto auto 1fr;
        align-content: center;
        padding: clamp(36px, 4.6vw, 74px);
      }

      .register .brand-link {
        align-self: start;
        justify-self: center;
        justify-content: center;
        width: 100%;
        margin-bottom: clamp(26px, 4.6vh, 50px);
      }

      .register .brand-link img {
        width: clamp(180px, 13vw, 220px);
        filter: drop-shadow(0 20px 34px rgba(30,136,229,.2));
      }

      .recover .brand-link {
        justify-self: start;
        margin-left: -10px;
        margin-bottom: clamp(42px, 6.2vh, 72px);
      }

      .recover .brand-link img {
        width: clamp(160px, 12vw, 205px);
        filter: drop-shadow(0 18px 34px rgba(30,136,229,.18));
      }

      .hero-copy {
        align-self: end;
        max-width: 360px;
      }

      .auth-page:not(.register):not(.recover) .brand-link {
        margin-bottom: clamp(28px, 5.5vh, 66px);
      }

      .auth-page:not(.register):not(.recover) .hero-copy {
        padding-top: clamp(34px, 5vh, 58px);
      }

      .auth-page:not(.register):not(.recover) .hero-copy,
      .auth-page:not(.register):not(.recover) .benefits,
      .auth-page:not(.register):not(.recover) .help-card {
        transform: translateY(26px);
      }

      .eyebrow {
        display: block;
        margin-bottom: 10px;
        color: #ffb56d;
        font-size: .74rem;
        font-weight: 900;
        letter-spacing: .08em;
        text-transform: uppercase;
      }

      .hero-copy h2 {
        margin: 0 0 14px;
        color: inherit;
        font-size: clamp(2rem, 3.15vw, 3.25rem);
        line-height: 1.02;
        letter-spacing: 0;
      }

      .hero-copy h2 span {
        display: block;
        color: var(--c-accent-600);
      }

      .hero-copy p {
        max-width: 330px;
        margin: 0;
        color: rgba(255,255,255,.9);
        font-size: .9rem;
        line-height: 1.5;
      }

      .recover .hero-copy,
      .recover .hero-copy h2 {
        color: var(--c-primary-900);
      }

      .recover .hero-copy {
        align-self: start;
        max-width: 470px;
      }

      .recover .hero-copy h2 {
        font-size: clamp(2rem, 3vw, 3.1rem);
      }

      .recover .hero-copy p {
        color: var(--c-text-muted);
        font-size: 1rem;
        max-width: 360px;
      }

      .benefits {
        display: grid;
        gap: 9px;
        max-width: 310px;
      }

      .register .benefits {
        position: relative;
        align-self: center;
        gap: clamp(36px, 5vh, 58px);
        max-width: 310px;
        padding-left: 2px;
      }

      .register .benefits::before {
        content: '';
        position: absolute;
        left: 28px;
        top: 36px;
        bottom: 36px;
        width: 1px;
        background: repeating-linear-gradient(
          to bottom,
          rgba(171,189,214,.48) 0 5px,
          transparent 5px 10px
        );
      }

      .benefit {
        display: grid;
        grid-template-columns: 30px 1fr;
        align-items: center;
        gap: 12px;
      }

      .benefit .benefit-icon {
        width: 30px;
        height: 30px;
        display: grid;
        place-items: center;
        border-radius: 50%;
        background: rgba(30,136,229,.22);
        border: 1px solid rgba(255,255,255,.16);
        color: var(--c-accent-500);
        font-weight: 900;
        font-size: .62rem;
      }

      .benefit .benefit-icon i,
      .benefit .benefit-icon::before,
      .benefit .benefit-icon::after {
        content: '';
        display: block;
        box-sizing: border-box;
      }

      .benefit .icon-account i {
        width: 8px;
        height: 8px;
        border: 2px solid currentColor;
        border-radius: 50%;
        box-shadow: 0 10px 0 -2px currentColor;
      }

      .benefit .icon-shield i {
        width: 14px;
        height: 16px;
        border: 2px solid currentColor;
        border-radius: 8px 8px 10px 10px;
        clip-path: polygon(50% 0, 100% 18%, 86% 82%, 50% 100%, 14% 82%, 0 18%);
      }

      .benefit .icon-bolt i {
        width: 12px;
        height: 18px;
        background: currentColor;
        clip-path: polygon(58% 0, 12% 54%, 45% 54%, 32% 100%, 88% 38%, 56% 38%);
      }

      .register .benefit {
        position: relative;
        z-index: 1;
        grid-template-columns: 56px 1fr;
        gap: 18px;
      }

      .register .benefit span {
        width: 56px;
        height: 56px;
        background: #edf5ff;
        border: 0;
        box-shadow: 0 12px 28px rgba(30,136,229,.12);
        color: var(--c-primary-600);
        font-size: .7rem;
      }

      .register .benefit:nth-child(3) span {
        background: #fff2e6;
        color: var(--c-accent-600);
      }

      .benefit strong {
        display: block;
        font-size: .8rem;
      }

      .register .benefit strong {
        color: var(--c-primary-900);
        font-size: 1rem;
      }

      .benefit small {
        display: block;
        color: rgba(255,255,255,.78);
        font-size: .7rem;
        line-height: 1.28;
      }

      .register .benefit small {
        color: var(--c-text-muted);
        font-size: .82rem;
        line-height: 1.42;
      }

      .recover .benefit span {
        background: var(--c-primary-100);
        border-color: var(--c-border);
        color: var(--c-primary-700);
      }

      .recover .benefits,
      .recover .help-card {
        display: none;
      }

      .recover .benefit small {
        color: var(--c-text-muted);
      }

      .recover-illustration {
        position: relative;
        z-index: 1;
        align-self: end;
        width: min(360px, 86%);
        height: 230px;
        margin-top: 28px;
        margin-left: clamp(10px, 3vw, 48px);
      }

      .recover-illustration::before {
        content: '';
        position: absolute;
        left: -38px;
        right: 22px;
        bottom: 0;
        height: 138px;
        border-radius: 80px 80px 0 0;
        background:
          radial-gradient(circle at 22% 58%, rgba(30,136,229,.12), transparent 26%),
          linear-gradient(180deg, rgba(30,136,229,.08), rgba(30,136,229,.02));
      }

      .mail-phone {
        position: absolute;
        left: 70px;
        bottom: 8px;
        width: 118px;
        height: 174px;
        border: 5px solid #8aa3bd;
        border-bottom: 0;
        border-radius: 18px 18px 0 0;
        background: rgba(255,255,255,.78);
        box-shadow: 0 24px 44px rgba(30,70,110,.12);
      }

      .mail-phone::before {
        content: '';
        position: absolute;
        left: 26px;
        top: 66px;
        width: 66px;
        height: 46px;
        border-radius: 7px;
        background: linear-gradient(180deg, var(--c-primary-500), var(--c-primary-700));
        box-shadow: 0 10px 24px rgba(30,136,229,.22);
      }

      .mail-phone::after {
        content: '';
        position: absolute;
        left: 39px;
        top: 72px;
        width: 40px;
        height: 30px;
        border-left: 4px solid rgba(255,255,255,.9);
        border-bottom: 4px solid rgba(255,255,255,.9);
        transform: rotate(-45deg);
      }

      .mail-phone i {
        position: absolute;
        left: 52px;
        top: 18px;
        width: 14px;
        height: 4px;
        border-radius: 999px;
        background: #bdd0e3;
      }

      .mail-check {
        position: absolute;
        left: 170px;
        bottom: 58px;
        width: 44px;
        height: 44px;
        display: grid;
        place-items: center;
        border-radius: 50%;
        background: #20c46b;
        box-shadow: 0 16px 28px rgba(32,196,107,.24);
      }

      .mail-check::before {
        content: '';
        width: 15px;
        height: 8px;
        border-left: 4px solid #fff;
        border-bottom: 4px solid #fff;
        transform: rotate(-45deg) translate(1px, -1px);
      }

      .mail-lock {
        position: absolute;
        right: 32px;
        bottom: 64px;
        width: 46px;
        height: 42px;
        border-radius: 10px;
        background: rgba(151,174,202,.2);
      }

      .mail-lock::before {
        content: '';
        position: absolute;
        left: 12px;
        top: -18px;
        width: 22px;
        height: 24px;
        border: 6px solid rgba(151,174,202,.26);
        border-bottom: 0;
        border-radius: 18px 18px 0 0;
      }

      .mail-lock::after {
        content: '';
        position: absolute;
        left: 20px;
        top: 16px;
        width: 7px;
        height: 12px;
        border-radius: 999px;
        background: rgba(151,174,202,.46);
      }

      .help-card {
        width: min(300px, 100%);
        align-self: end;
        display: flex;
        align-items: center;
        gap: 12px;
        padding: 12px;
        border: 1px solid rgba(255,255,255,.12);
        border-radius: 8px;
        background: rgba(7,31,56,.54);
        box-shadow: 0 18px 46px rgba(0,0,0,.16);
        backdrop-filter: blur(10px);
      }

      .auth-page:not(.register) .help-card {
        margin-bottom: 10px;
      }

      .help-card span {
        width: 34px;
        height: 34px;
        display: grid;
        place-items: center;
        flex: 0 0 auto;
        border-radius: 50%;
        border: 1px solid rgba(255,143,31,.5);
        color: var(--c-accent-500);
        font-weight: 900;
      }

      .help-card strong {
        display: block;
        font-size: .8rem;
      }

      .help-card small {
        display: block;
        color: rgba(255,255,255,.72);
        font-size: .72rem;
        line-height: 1.35;
      }

      .recover .help-card {
        background: rgba(255,255,255,.85);
        border-color: var(--c-border);
      }

      .recover .help-card small {
        color: var(--c-text-muted);
      }

      .auth-form-pane {
        display: grid;
        place-items: center;
        padding: clamp(24px, 3vw, 42px);
        background:
          radial-gradient(circle at 88% 18%, rgba(30,136,229,.08), transparent 24%),
          linear-gradient(180deg, #fff, #f9fbff);
      }

      .recover .auth-form-pane {
        background:
          radial-gradient(circle at 82% 18%, rgba(30,136,229,.09), transparent 24%),
          linear-gradient(180deg, #fff, #f9fcff);
      }

      .register .auth-form-pane {
        position: relative;
        z-index: 2;
        padding: clamp(18px, 2.2vw, 30px);
        background: transparent;
      }

      .register-visual {
        display: none;
      }

      .register .register-visual {
        display: block;
        min-width: 0;
        min-height: 0;
        height: 100%;
        background-image:
          linear-gradient(90deg, rgba(255,255,255,.94) 0%, rgba(255,255,255,.55) 16%, rgba(255,255,255,0) 42%),
          url('/assets/auth/auth-technician-hero.png');
        background-size: cover;
        background-position: 70% center;
      }

      .auth-card {
        width: min(395px, 100%);
        padding: clamp(26px, 3vw, 36px);
        border: 1px solid rgba(228,232,240,.9);
        border-radius: 8px;
        background: rgba(255,255,255,.96);
        box-shadow: 0 24px 64px rgba(16,24,40,.13);
      }

      :host ::ng-deep .register .auth-card {
        width: min(520px, 100%);
        padding: clamp(18px, 2vw, 28px);
        background: rgba(255,255,255,.94);
        box-shadow: 0 26px 70px rgba(16,24,40,.13);
      }

      :host ::ng-deep .recover .auth-card {
        width: min(500px, 100%);
        padding: clamp(30px, 3vw, 44px);
      }

      :host ::ng-deep .recover .auth-card h1 {
        font-size: clamp(1.8rem, 2.4vw, 2.35rem);
        white-space: nowrap;
      }

      :host ::ng-deep .recover .auth-note {
        background: #eaf6ff;
        border-color: #cfe6fb;
        color: #0c4a7d;
      }

      :host ::ng-deep .register .auth-card h1 {
        font-size: clamp(1.6rem, 2vw, 2.15rem);
      }

      :host ::ng-deep .register .auth-card .auth-form-title {
        margin-bottom: 12px;
      }

      :host ::ng-deep .register .auth-card .muted {
        line-height: 1.35;
      }

      :host ::ng-deep .register .auth-card .field {
        gap: 5px;
        margin-bottom: 8px;
      }

      :host ::ng-deep .register .auth-card .auth-field .input {
        height: 38px;
      }

      :host ::ng-deep .register .auth-card .auth-field-icon,
      :host ::ng-deep .register .auth-card .auth-field-end {
        top: 29px;
      }

      :host ::ng-deep .register .auth-card .auth-check {
        margin-bottom: 12px !important;
        line-height: 1.3;
      }

      :host ::ng-deep .register .auth-card .btn {
        height: 42px;
      }

      :host ::ng-deep .auth-card h1 {
        margin-bottom: 6px;
        font-size: clamp(1.55rem, 2.35vw, 2rem);
        letter-spacing: 0;
      }

      :host ::ng-deep .auth-card .auth-form-title {
        margin-bottom: 20px;
      }

      :host ::ng-deep .auth-card .muted {
        line-height: 1.55;
      }

      :host ::ng-deep .auth-card .field {
        margin-bottom: 13px;
      }

      :host ::ng-deep .auth-card .field label {
        color: var(--c-primary-900);
        font-size: .82rem;
      }

      :host ::ng-deep .auth-card .auth-field {
        position: relative;
      }

      :host ::ng-deep .auth-card .auth-field .input {
        height: 44px;
        padding-left: 40px;
        padding-right: 40px;
        border-radius: 8px;
        background: #fff;
        box-shadow: none;
      }

      :host ::ng-deep .auth-card .auth-field .input:-webkit-autofill,
      :host ::ng-deep .auth-card .auth-field .input:-webkit-autofill:hover,
      :host ::ng-deep .auth-card .auth-field .input:-webkit-autofill:focus {
        -webkit-text-fill-color: var(--c-primary-900);
        -webkit-box-shadow: 0 0 0 1000px #fff inset;
        caret-color: var(--c-primary-900);
        transition: background-color 9999s ease-out 0s;
      }

      :host ::ng-deep .auth-card .auth-field-icon,
      :host ::ng-deep .auth-card .auth-field-end {
        position: absolute;
        top: 34px;
        width: 20px;
        height: 20px;
        display: grid;
        place-items: center;
        border-radius: 6px;
        color: #7a8aa0;
      }

      :host ::ng-deep .auth-card .auth-field-icon {
        left: 12px;
      }

      :host ::ng-deep .auth-card .auth-field-end {
        right: 12px;
      }

      :host ::ng-deep .auth-card .auth-icon-mail::before,
      :host ::ng-deep .auth-card .auth-icon-mail-end::before {
        content: '';
        width: 14px;
        height: 10px;
        border: 2px solid currentColor;
        border-radius: 3px;
      }

      :host ::ng-deep .auth-card .auth-icon-mail::after,
      :host ::ng-deep .auth-card .auth-icon-mail-end::after {
        content: '';
        position: absolute;
        width: 8px;
        height: 8px;
        border-left: 2px solid currentColor;
        border-bottom: 2px solid currentColor;
        transform: translateY(-2px) rotate(-45deg);
      }

      :host ::ng-deep .auth-card .auth-icon-lock::before {
        content: '';
        width: 14px;
        height: 11px;
        margin-top: 7px;
        border: 2px solid currentColor;
        border-radius: 3px;
      }

      :host ::ng-deep .auth-card .auth-icon-lock::after {
        content: '';
        position: absolute;
        top: 0;
        width: 10px;
        height: 10px;
        border: 2px solid currentColor;
        border-bottom: 0;
        border-radius: 8px 8px 0 0;
      }

      :host ::ng-deep .auth-card .auth-icon-user::before {
        content: '';
        width: 8px;
        height: 8px;
        border: 2px solid currentColor;
        border-radius: 50%;
        box-shadow: 0 10px 0 -2px currentColor;
      }

      :host ::ng-deep .auth-card .auth-icon-phone::before {
        content: '';
        width: 11px;
        height: 15px;
        border: 2px solid currentColor;
        border-radius: 5px;
        transform: rotate(-22deg);
      }

      :host ::ng-deep .auth-card .auth-icon-phone::after {
        content: '';
        position: absolute;
        right: 5px;
        bottom: 3px;
        width: 4px;
        height: 2px;
        border-radius: 999px;
        background: currentColor;
        transform: rotate(-22deg);
      }

      :host ::ng-deep .auth-card .auth-icon-code::before {
        content: '';
        width: 14px;
        height: 9px;
        border: 2px solid currentColor;
        border-radius: 3px;
      }

      :host ::ng-deep .auth-card .auth-icon-code::after {
        content: '';
        position: absolute;
        right: 2px;
        width: 7px;
        height: 2px;
        background: currentColor;
        box-shadow: -4px 4px 0 currentColor;
      }

      :host ::ng-deep .auth-card .auth-icon-eye::before {
        content: '';
        width: 16px;
        height: 10px;
        border: 2px solid currentColor;
        border-radius: 999px;
      }

      :host ::ng-deep .auth-card .auth-icon-eye::after {
        content: '';
        position: absolute;
        width: 4px;
        height: 4px;
        border-radius: 50%;
        background: currentColor;
      }

      :host ::ng-deep .auth-card .auth-icon-eye {
        background: transparent !important;
        border: 0 !important;
        padding: 0;
      }

      :host ::ng-deep .auth-card .btn {
        height: 44px;
        border-radius: 8px;
      }

      :host ::ng-deep .auth-card .auth-inline {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 12px;
        margin: 0 0 15px;
        font-size: .82rem;
      }

      :host ::ng-deep .auth-card .auth-check {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        color: var(--c-text-muted);
      }

      :host ::ng-deep .auth-card .auth-check input {
        width: 16px;
        height: 16px;
        accent-color: var(--c-primary-600);
      }

      :host ::ng-deep .auth-card .auth-divider {
        display: grid;
        grid-template-columns: 1fr auto 1fr;
        align-items: center;
        gap: 12px;
        margin: 18px 0;
        color: var(--c-text-faint);
        font-size: .78rem;
      }

      :host ::ng-deep .auth-card .auth-divider::before,
      :host ::ng-deep .auth-card .auth-divider::after {
        content: '';
        height: 1px;
        background: var(--c-border);
      }

      :host ::ng-deep .auth-card .auth-social-row {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 12px;
      }

      :host ::ng-deep .auth-card .auth-social-button {
        height: 38px;
        display: flex;
        align-items: center;
        justify-content: center;
        border: 1px solid var(--c-border);
        border-radius: 8px;
        color: var(--c-primary-900);
        font-weight: 700;
        font-size: .86rem;
      }

      :host ::ng-deep .auth-card .social-mark {
        display: inline-flex;
        margin-right: 7px;
        font-weight: 900;
      }

      :host ::ng-deep .auth-card .social-mark.google {
        color: #ea4335;
      }

      :host ::ng-deep .auth-card .social-mark.facebook {
        width: 18px;
        height: 18px;
        align-items: center;
        justify-content: center;
        border-radius: 50%;
        background: #1877f2;
        color: #fff;
      }

      :host ::ng-deep .auth-card .auth-note {
        margin: 20px 0 0;
        padding: 16px;
        border: 1px solid #cfe6fb;
        border-radius: 8px;
        background: var(--c-info-bg);
        color: #0c4a7d;
        font-weight: 600;
      }

      @media (max-width: 980px) {
        :host {
          min-height: 100vh;
          height: auto;
          overflow: auto;
        }

        .auth-page {
          min-height: 100vh;
          height: auto;
          padding: 0;
        }

        .auth-stage {
          height: auto;
          min-height: 100vh;
          grid-template-columns: 1fr;
          border: none;
          border-radius: 0;
        }

        .register .auth-stage,
        .recover .auth-stage {
          grid-template-columns: 1fr;
        }

        .auth-hero {
          min-height: 390px;
          background-position: center top;
        }

        .register .auth-hero {
          min-height: auto;
          padding: 28px 22px;
        }

        .register .brand-link,
        .recover .brand-link {
          justify-self: center;
          justify-content: center;
          width: 100%;
          margin-left: 0;
        }

        .register .brand-link img,
        .recover .brand-link img {
          width: 160px;
        }

        .register .benefits {
          justify-self: center;
        }

        .recover .auth-hero {
          min-height: 360px;
          padding: 28px 22px;
          text-align: center;
        }

        .recover .brand-link {
          margin-bottom: 22px;
        }

        .recover .hero-copy h2 {
          font-size: 2.25rem;
        }

        .recover .hero-copy {
          justify-self: center;
          max-width: 520px;
        }

        .recover .hero-copy p {
          margin-inline: auto;
        }

        .recover-illustration {
          display: none;
        }

        .register .register-visual {
          display: none;
        }

        .auth-form-pane {
          padding: 26px 18px 38px;
        }
      }

      @media (max-width: 620px) {
        .auth-hero {
          min-height: 330px;
          padding: 24px;
        }

        .brand-link img {
          width: 170px;
        }

        .register .brand-link img,
        .recover .brand-link img {
          width: 145px;
        }

        .hero-copy h2 {
          font-size: 2.35rem;
        }

        .recover .hero-copy h2 {
          font-size: 2rem;
        }

        .recover .hero-copy p {
          font-size: .92rem;
        }

        .hero-copy p,
        .benefits,
        .help-card {
          display: none;
        }

        .register .benefits {
          display: grid;
          gap: 18px;
          transform: none;
        }

        .register .benefit {
          grid-template-columns: 44px 1fr;
          gap: 12px;
        }

        .register .benefit span {
          width: 44px;
          height: 44px;
        }

        .auth-card {
          padding: 24px 20px;
        }

        :host ::ng-deep .recover .auth-card h1 {
          white-space: normal;
        }
      }
    `,
  ],
})
export class AuthLayoutComponent {
  @Input() visualMode: AuthVisualMode = 'login';
  @Input() eyebrow = 'Inicio de sesion';
  @Input() brandTitle = 'Tu hogar,';
  @Input() accentTitle = 'en buenas manos';
  @Input() brandText = 'Conectamos clientes con tecnicos confiables para resolver lo que necesitas, cuando lo necesitas.';
  @Input() sceneTitle = 'Necesitas ayuda?';
  @Input() sceneText = 'Nuestro equipo esta listo para asistirte.';
  @Input() benefits: Array<{ icon: string; title: string; text: string }> = [
    { icon: 'OK', title: 'Tecnicos verificados', text: 'Profesionales revisados para tu tranquilidad.' },
    { icon: '24', title: 'Atencion rapida y segura', text: 'Solicita ayuda en pocos clics.' },
    { icon: 'QA', title: 'Calidad garantizada', text: 'Seguimiento claro desde tu panel.' },
  ];
}

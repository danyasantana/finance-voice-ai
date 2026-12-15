import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class AppStatusService {
  private readonly statusState = signal('Pronto');
  private readonly sessionIdState = signal('default');

  readonly status = this.statusState.asReadonly();
  readonly sessionId = this.sessionIdState.asReadonly();

  setStatus(status: string): void {
    this.statusState.set(status);
  }

  setSessionId(sessionId: string): void {
    this.sessionIdState.set(sessionId);
  }

  reset(): void {
    this.statusState.set('Pronto');
  }
}

import { Injectable, signal } from '@angular/core';

export type CreateAction = 'publish' | 'demand';

/**
 * Coordina la apertura de los formularios de creacion (+ Publicar / + Se busca)
 * desde la navbar hacia la pagina de publicaciones.
 */
@Injectable({ providedIn: 'root' })
export class CreateActionService {
  private readonly _request = signal<{ action: CreateAction; seq: number } | null>(null);
  private seq = 0;

  readonly request = this._request.asReadonly();

  open(action: CreateAction): void {
    this.seq += 1;
    this._request.set({ action, seq: this.seq });
  }
}

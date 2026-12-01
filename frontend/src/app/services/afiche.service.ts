import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface AficheExtraido {
  esAfichePromocional: boolean | null;
  titulo: string | null;
  descripcion: string | null;
  promocion: string | null;
  precio: number | null;
  moneda: string | null;
  categoria: string | null;
  campus: string | null;
  contacto: string | null;
  vigencia: string | null;
  textoVisible: string[];
  confianza: number | null;
  resumen: string | null;
}

export interface BorradorPublicacion {
  titulo: string | null;
  descripcion: string | null;
  precio: number | null;
  categoria: string | null;
  campus: string | null;
}

export interface AficheAnalysisResponse {
  datos: AficheExtraido;
  resumen: string;
  borrador: BorradorPublicacion;
  camposFaltantes: string[];
  advertencias: string[];
  requiereRevision: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class AficheService {
  private readonly http = inject(HttpClient);

  analizar(archivo: File): Observable<AficheAnalysisResponse> {
    const formulario = new FormData();
    formulario.append('archivo', archivo);
    return this.http.post<AficheAnalysisResponse>('/api/afiches/analizar', formulario);
  }
}

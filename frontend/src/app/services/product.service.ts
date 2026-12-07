import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

export interface ProductRequest {
  titulo: string;
  descripcion: string;
  precio: number;
  campus?: string;
}

/**
 * Optional response contract for flash offers; current product responses omit it.
 * The server must provide an ISO-8601 deadline and non-negative available stock.
 */
export interface FlashSaleOffer {
  precioOferta: number;
  cuposDisponibles: number;
  finalizaEn: string;
  estado?: 'ACTIVA' | 'AGOTADA' | 'EXPIRADA' | 'SOBREVENTA';
  mensaje?: string;
}

export interface Product {
  id: number;
  titulo: string;
  descripcion: string | null;
  precio: number;
  categoria?: string | null;
  campus?: string | null;
  estado: string;
  createdAt: string | null;
  usuarioId: number;
  vendedorNombre: string;
  imagenes?: string[];
  ofertaFlash?: FlashSaleOffer;
}

export interface SearchInterpretation {
  palabrasClave: string[];
  categoria: string | null;
  campus: string | null;
  precioMaximo: number | null;
  tags: string[];
  origen: 'LLM' | 'HEURISTICA';
}

export interface SearchResponse {
  consulta: string;
  interpretacion: SearchInterpretation;
  resultados: Product[];
}

@Injectable({
  providedIn: 'root'
})
export class ProductService {
  private readonly http = inject(HttpClient);
  private readonly productsUrl = '/api/productos';
  readonly products = signal<Product[]>([]);

  list(): Observable<Product[]> {
    return this.http.get<Product[]>(this.productsUrl, {
      params: { estado: 'DISPONIBLE' }
    }).pipe(tap(products => this.products.set(products)));
  }

  search(query: string): Observable<SearchResponse> {
    return this.http.get<SearchResponse>(`${this.productsUrl}/buscar`, {
      params: { q: query }
    });
  }

  listMine(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.productsUrl}/mios`);
  }

  create(request: ProductRequest): Observable<Product> {
    return this.http.post<Product>(this.productsUrl, request).pipe(
      tap(product => this.products.update(products => [
        product,
        ...products.filter(existing => existing.id !== product.id)
      ]))
    );
  }

  uploadImage(productId: number, file: File): Observable<{ imagenId: number; estado: string; mensaje: string }> {
    const formData = new FormData();
    formData.append('archivo', file);
    return this.http.post<{ imagenId: number; estado: string; mensaje: string }>(
      `${this.productsUrl}/${productId}/imagen`,
      formData
    );
  }

  publish(productId: number): Observable<{ estado: string; mensaje: string }> {
    return this.http.post<{ estado: string; mensaje: string }>(
      `${this.productsUrl}/${productId}/publicar`,
      {}
    );
  }
}

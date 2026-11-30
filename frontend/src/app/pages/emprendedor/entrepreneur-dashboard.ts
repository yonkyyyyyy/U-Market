import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Product, ProductService } from '../../services/product.service';
import { Navbar } from '../../components/navbar/navbar';

interface ProductStatusMetric {
  key: string;
  label: string;
  color: string;
  count: number;
}

@Component({
  selector: 'app-entrepreneur-dashboard',
  imports: [Navbar, RouterLink],
  templateUrl: './entrepreneur-dashboard.html'
})
export class EntrepreneurDashboard implements OnInit {
  private readonly productService = inject(ProductService);
  readonly products = signal<Product[]>([]);
  readonly isLoading = signal(true);
  readonly pageError = signal('');
  readonly isDemoMode = signal(false);

  private requestVersion = 0;
  private readonly sampleProducts: Product[] = [
    {
      id: 101,
      titulo: 'Calculadora científica',
      descripcion: 'Calculadora para cursos universitarios',
      precio: 75,
      estado: 'ACTIVO',
      createdAt: '2026-11-28T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    },
    {
      id: 102,
      titulo: 'Apuntes de cálculo',
      descripcion: 'Resumen y ejercicios resueltos',
      precio: 20,
      estado: 'ACTIVO',
      createdAt: '2026-11-26T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    },
    {
      id: 103,
      titulo: 'Audífonos bluetooth',
      descripcion: 'Audífonos en buen estado',
      precio: 55,
      estado: 'VENDIDO',
      createdAt: '2026-11-25T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    },
    {
      id: 104,
      titulo: 'Mochila universitaria',
      descripcion: 'Mochila con varios compartimentos',
      precio: 40,
      estado: 'VENDIDO',
      createdAt: '2026-11-21T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    },
    {
      id: 105,
      titulo: 'Lámpara de escritorio',
      descripcion: 'Lámpara LED para estudiar',
      precio: 30,
      estado: 'PAUSADO',
      createdAt: '2026-11-20T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    },
    {
      id: 106,
      titulo: 'Set de marcadores',
      descripcion: 'Marcadores de colores',
      precio: 18,
      estado: 'PENDIENTE',
      createdAt: '2026-11-29T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    },
    {
      id: 107,
      titulo: 'Taza térmica',
      descripcion: 'Taza reutilizable',
      precio: 22,
      estado: 'RECHAZADO',
      createdAt: '2026-11-18T10:00:00',
      usuarioId: 99,
      vendedorNombre: 'Cuenta de demostración'
    }
  ];

  readonly activeCount = computed(() =>
    this.products().filter(product => this.normalizeStatus(product.estado) === 'ACTIVO'
      || this.normalizeStatus(product.estado) === 'DISPONIBLE').length);
  readonly soldCount = computed(() => this.countStatus('VENDIDO'));
  readonly pausedCount = computed(() => this.countStatus('PAUSADO'));
  readonly pendingCount = computed(() => this.countStatus('PENDIENTE'));
  readonly activeValue = computed(() =>
    this.products()
      .filter(product => ['ACTIVO', 'DISPONIBLE'].includes(this.normalizeStatus(product.estado)))
      .reduce((total, product) => total + product.precio, 0));
  readonly statusMetrics = computed<ProductStatusMetric[]>(() => [
    { key: 'ACTIVO', label: 'Activas', color: 'bg-emerald-500', count: this.activeCount() },
    { key: 'VENDIDO', label: 'Vendidas', color: 'bg-blue-500', count: this.soldCount() },
    { key: 'PAUSADO', label: 'Pausadas', color: 'bg-amber-500', count: this.pausedCount() },
    { key: 'PENDIENTE', label: 'En revisión', color: 'bg-violet-500', count: this.pendingCount() },
    { key: 'RECHAZADO', label: 'Rechazadas', color: 'bg-rose-500', count: this.countStatus('RECHAZADO') }
  ]);
  readonly recentProducts = computed(() =>
    [...this.products()]
      .sort((a, b) => this.getTimestamp(b.createdAt) - this.getTimestamp(a.createdAt))
      .slice(0, 5));

  ngOnInit(): void {
    this.loadProducts();
  }

  loadProducts(): void {
    const requestVersion = ++this.requestVersion;
    this.isDemoMode.set(false);
    this.isLoading.set(true);
    this.pageError.set('');

    this.productService.listMine().subscribe({
      next: products => {
        if (requestVersion !== this.requestVersion) {
          return;
        }
        this.products.set(products);
        this.isLoading.set(false);
      },
      error: (error: unknown) => {
        if (requestVersion !== this.requestVersion) {
          return;
        }
        this.isLoading.set(false);
        this.pageError.set(this.getErrorMessage(error));
      }
    });
  }

  showSampleAnalytics(): void {
    this.requestVersion++;
    this.products.set(this.sampleProducts);
    this.isDemoMode.set(true);
    this.isLoading.set(false);
    this.pageError.set('');
  }

  barWidth(count: number): number {
    const total = this.products().length;
    return total === 0 ? 0 : Math.round((count / total) * 100);
  }

  formatCurrency(value: number): string {
    return new Intl.NumberFormat('es-PE', {
      style: 'currency',
      currency: 'PEN'
    }).format(value);
  }

  formatDate(value: string | null): string {
    if (!value) {
      return 'Fecha no disponible';
    }

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return 'Fecha no disponible';
    }

    return new Intl.DateTimeFormat('es-PE', {
      day: 'numeric',
      month: 'short',
      year: 'numeric'
    }).format(date);
  }

  statusLabel(status: string): string {
    const labels: Record<string, string> = {
      ACTIVO: 'Activa',
      DISPONIBLE: 'Activa',
      VENDIDO: 'Vendida',
      PAUSADO: 'Pausada',
      PENDIENTE: 'En revisión',
      RECHAZADO: 'Rechazada'
    };
    return labels[this.normalizeStatus(status)] ?? status;
  }

  private countStatus(status: string): number {
    return this.products().filter(product => this.normalizeStatus(product.estado) === status).length;
  }

  private normalizeStatus(status: string): string {
    return status.trim().toUpperCase();
  }

  private getTimestamp(value: string | null): number {
    if (!value) {
      return 0;
    }

    const timestamp = new Date(value).getTime();
    return Number.isNaN(timestamp) ? 0 : timestamp;
  }

  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      return 'Inicia sesión de nuevo para consultar tus publicaciones.';
    }

    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }

    return 'No se pudieron cargar tus publicaciones. Revisa tu conexión e inténtalo otra vez.';
  }
}

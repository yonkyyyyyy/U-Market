import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Product, ProductService } from '../../services/product.service';
import { EntrepreneurDashboard } from './entrepreneur-dashboard';

describe('EntrepreneurDashboard', () => {
  let component: EntrepreneurDashboard;
  let fixture: ComponentFixture<EntrepreneurDashboard>;
  let productService: { listMine: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    const products: Product[] = [
      {
        id: 1,
        titulo: 'Libro de cálculo',
        descripcion: null,
        precio: 25,
        estado: 'ACTIVO',
        createdAt: '2026-11-20T10:00:00',
        usuarioId: 2,
        vendedorNombre: 'Ana'
      },
      {
        id: 2,
        titulo: 'Cuaderno',
        descripcion: null,
        precio: 10,
        estado: 'VENDIDO',
        createdAt: '2026-11-21T10:00:00',
        usuarioId: 2,
        vendedorNombre: 'Ana'
      },
      {
        id: 3,
        titulo: 'Calculadora',
        descripcion: null,
        precio: 40,
        estado: 'PENDIENTE',
        createdAt: null,
        usuarioId: 2,
        vendedorNombre: 'Ana'
      }
    ];
    productService = { listMine: vi.fn().mockReturnValue(of(products)) };

    await TestBed.configureTestingModule({
      imports: [EntrepreneurDashboard],
      providers: [
        { provide: ProductService, useValue: productService },
        provideRouter([])
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(EntrepreneurDashboard);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('loads the signed-in seller product summary', () => {
    expect(productService.listMine).toHaveBeenCalledOnce();
    expect(component.activeCount()).toBe(1);
    expect(component.soldCount()).toBe(1);
    expect(component.pendingCount()).toBe(1);
    expect(component.activeValue()).toBe(25);
    expect(component.barWidth(1)).toBe(33);
  });

  it('sorts dated publications first and handles missing dates', () => {
    expect(component.recentProducts().map(product => product.id)).toEqual([2, 1, 3]);
    expect(component.formatDate(null)).toBe('Fecha no disponible');
  });

  it('switches to clearly marked sample analytics and can return to real data', () => {
    component.showSampleAnalytics();

    expect(component.isDemoMode()).toBe(true);
    expect(component.products()).toHaveLength(7);
    expect(component.activeCount()).toBe(2);
    expect(component.soldCount()).toBe(2);
    expect(component.activeValue()).toBe(95);
    expect(component.statusMetrics().find(metric => metric.key === 'RECHAZADO')?.count).toBe(1);

    component.loadProducts();

    expect(component.isDemoMode()).toBe(false);
    expect(component.products()).toHaveLength(3);
  });
});

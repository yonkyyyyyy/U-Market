import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { AficheAnalysisResponse, AficheService } from '../../services/afiche.service';
import { CopywritingService } from '../../services/copywriting.service';
import { ProductService } from '../../services/product.service';
import { ToastService } from '../../services/toast.service';
import { CreatePost } from './create-post';

describe('CreatePost', () => {
  let component: CreatePost;
  let fixture: ComponentFixture<CreatePost>;
  let productService: { create: ReturnType<typeof vi.fn> };
  let copywritingService: { generate: ReturnType<typeof vi.fn> };
  let aficheService: { analizar: ReturnType<typeof vi.fn> };
  let toastService: { success: ReturnType<typeof vi.fn> };
  let aficheResponse: AficheAnalysisResponse;

  beforeEach(async () => {
    productService = { create: vi.fn().mockReturnValue(of({ id: 1 })) };
    copywritingService = { generate: vi.fn().mockReturnValue(of({ copys: ['Copy 1', 'Copy 2', 'Copy 3'] })) };
    aficheResponse = {
      datos: {
        esAfichePromocional: true,
        titulo: 'Combo 2x1',
        descripcion: 'Pizzas artesanales',
        promocion: '2x1',
        precio: 25,
        moneda: 'PEN',
        categoria: 'Otros',
        campus: 'Lima Centro',
        contacto: '999888777',
        vigencia: '2026-12-01',
        textoVisible: ['2x1'],
        confianza: 0.9,
        resumen: 'Pizzas 2x1 por S/ 25.'
      },
      resumen: 'Pizzas 2x1 por S/ 25.',
      borrador: {
        titulo: 'Combo 2x1',
        descripcion: 'Pizzas artesanales',
        precio: 25,
        categoria: 'Otros',
        campus: 'Lima Centro'
      },
      camposFaltantes: [],
      advertencias: [],
      requiereRevision: false
    };
    aficheService = { analizar: vi.fn().mockReturnValue(of(aficheResponse)) };
    toastService = { success: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [CreatePost],
      providers: [
        { provide: ProductService, useValue: productService },
        { provide: CopywritingService, useValue: copywritingService },
        { provide: AficheService, useValue: aficheService },
        { provide: ToastService, useValue: toastService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(CreatePost);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('submits a product to the API and clears the form on success', () => {
    component.title = '  Libro de cálculo  ';
    component.description = '  Edición reciente  ';
    component.price = 25;

    component.publish();

    expect(productService.create).toHaveBeenCalledWith({
      titulo: 'Libro de cálculo',
      descripcion: 'Edición reciente',
      precio: 25
    });
    expect(component.title).toBe('');
    expect(component.description).toBe('');
    expect(component.price).toBeNull();
    expect(toastService.success).toHaveBeenCalledOnce();
  });

  it('rejects a missing title or invalid price without calling the API', () => {
    component.title = 'Libro';
    component.price = 0;

    component.publish();

    expect(productService.create).not.toHaveBeenCalled();
    expect(component.publishError).toContain('precio mayor que cero');
  });

  it('generates copy alternatives and only changes the description when one is selected', () => {
    component.title = 'Cuaderno';

    component.generateCopies();

    expect(copywritingService.generate).toHaveBeenCalledWith({
      titulo: 'Cuaderno',
      descripcion: '',
      plataforma: 'Instagram',
      tono: 'Cercano'
    });
    expect(component.generatedCopies).toEqual(['Copy 1', 'Copy 2', 'Copy 3']);
    expect(component.description).toBe('');

    component.useCopy('Copy 2');

    expect(component.description).toBe('Copy 2');
  });

  it('does not request generated copies when the product title is blank', () => {
    component.generateCopies();

    expect(copywritingService.generate).not.toHaveBeenCalled();
    expect(component.copyError).toContain('nombre del producto');
  });

  it('keeps previous copy alternatives when a new generation fails', () => {
    component.title = 'Cuaderno';
    component.generatedCopies = ['Alternativa anterior'];
    copywritingService.generate.mockReturnValue(throwError(() => new Error('offline')));

    component.generateCopies();

    expect(component.generatedCopies).toEqual(['Alternativa anterior']);
    expect(component.copyError).toContain('No se pudieron generar ideas');
    expect(component.isGeneratingCopies).toBe(false);
  });

  it('analyzes a poster and preloads the form with the extracted data', () => {
    component.selectedPoster = new File(['imagen'], 'afiche.jpg', { type: 'image/jpeg' });

    component.analyzePoster();

    expect(aficheService.analizar).toHaveBeenCalledWith(component.selectedPoster);
    expect(component.title).toBe('Combo 2x1');
    expect(component.description).toBe('Pizzas artesanales');
    expect(component.price).toBe(25);
    expect(component.campus).toBe('Lima Centro');
    expect(component.posterSummary).toBe('Pizzas 2x1 por S/ 25.');
    expect(component.posterConfidence).toBe(0.9);
    expect(component.isAnalyzingPoster).toBe(false);
  });

  it('ignores a previous poster analysis after another poster is selected', () => {
    const previousAnalysis = new Subject<AficheAnalysisResponse>();
    const currentAnalysis = new Subject<AficheAnalysisResponse>();
    aficheService.analizar
      .mockReturnValueOnce(previousAnalysis)
      .mockReturnValueOnce(currentAnalysis);
    const previousPoster = new File(['anterior'], 'anterior.jpg', { type: 'image/jpeg' });
    const currentPoster = new File(['actual'], 'actual.jpg', { type: 'image/jpeg' });
    vi.stubGlobal('URL', {
      createObjectURL: vi.fn().mockReturnValue('blob:poster'),
      revokeObjectURL: vi.fn()
    });

    try {
      component.selectedPoster = previousPoster;
      component.analyzePoster();

      const event = new Event('change');
      Object.defineProperty(event, 'target', { value: { files: [currentPoster] } });
      component.onPosterSelected(event);

      previousAnalysis.next({
        ...aficheResponse,
        borrador: { ...aficheResponse.borrador, titulo: 'Afiche anterior' }
      });
      expect(component.title).toBe('');
      expect(component.isAnalyzingPoster).toBe(true);

      currentAnalysis.next({
        ...aficheResponse,
        borrador: { ...aficheResponse.borrador, titulo: 'Afiche actual' }
      });
      expect(component.title).toBe('Afiche actual');
      expect(component.isAnalyzingPoster).toBe(false);
    } finally {
      vi.unstubAllGlobals();
    }
  });

  it('ignores a poster analysis response after the poster is cleared', () => {
    const pendingAnalysis = new Subject<AficheAnalysisResponse>();
    aficheService.analizar.mockReturnValue(pendingAnalysis);
    component.selectedPoster = new File(['imagen'], 'afiche.jpg', { type: 'image/jpeg' });
    component.analyzePoster();

    component.clearPoster();
    pendingAnalysis.next({
      ...aficheResponse,
      borrador: { ...aficheResponse.borrador, titulo: 'Afiche eliminado' }
    });

    expect(component.title).toBe('');
    expect(component.posterSummary).toBe('');
    expect(component.isAnalyzingPoster).toBe(false);
  });

  it('does not send a flash offer to the normal product endpoint', () => {
    component.publicationType = 'flash';
    component.title = 'Libro';
    component.price = 25;

    component.publish();

    expect(productService.create).not.toHaveBeenCalled();
    expect(component.publishError).toContain('ofertas Flash todavía no se pueden guardar');
  });

  it('shows both publication options and explains flash publishing is unavailable', async () => {
    const flashOption: HTMLInputElement = fixture.nativeElement.querySelector('input[value="flash"]');
    flashOption.checked = true;
    flashOption.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Publicación normal');
    expect(fixture.nativeElement.textContent).toContain('Oferta Flash');
    expect(fixture.nativeElement.textContent).toContain('Tus datos no se enviarán como publicación normal.');
  });
});

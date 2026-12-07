import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, inject, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AficheAnalysisResponse, AficheService } from '../../services/afiche.service';
import { CopywritingService } from '../../services/copywriting.service';
import { Product, ProductRequest, ProductService } from '../../services/product.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-create-post',
  imports: [FormsModule],
  templateUrl: './create-post.html',
  styleUrl: './create-post.css'
})
export class CreatePost implements OnDestroy {
  private readonly productService = inject(ProductService);
  private readonly copywritingService = inject(CopywritingService);
  private readonly aficheService = inject(AficheService);
  private readonly toastService = inject(ToastService);
  readonly published = output<void>();

  readonly campuses = [
    'Lima Centro',
    'Lima Este',
    'Lima Norte',
    'Lima Sur',
    'Ate',
    'Callao',
    'Arequipa',
    'Chiclayo',
    'Chimbote',
    'Huancayo',
    'Ica',
    'Piura',
    'Trujillo'
  ];

  publicationType: 'normal' | 'flash' = 'normal';
  title = '';
  description = '';
  price: number | null = null;
  campus = '';
  platform = 'Instagram';
  tone = 'Cercano';
  targetAudience = '';
  generatedCopies: string[] = [];
  isGeneratingCopies = false;
  copyError = '';
  isPublishing = false;
  publishError = '';

  selectedImage: File | null = null;
  imagePreviewUrl: string | null = null;
  imageError = '';

  selectedPoster: File | null = null;
  posterPreviewUrl: string | null = null;
  posterSummary = '';
  posterWarnings: string[] = [];
  posterMissingFields: string[] = [];
  posterConfidence: number | null = null;
  isAnalyzingPoster = false;
  posterError = '';
  private posterAnalysisId = 0;

  onImageSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo) {
      return;
    }
    this.imageError = '';
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(archivo.type)) {
      this.imageError = 'Usa una imagen JPG, PNG o WebP.';
      input.value = '';
      return;
    }
    if (archivo.size > 8 * 1024 * 1024) {
      this.imageError = 'La imagen no debe superar los 8 MB.';
      input.value = '';
      return;
    }
    this.revokeImagePreview();
    this.selectedImage = archivo;
    this.imagePreviewUrl = URL.createObjectURL(archivo);
  }

  clearImage(): void {
    this.revokeImagePreview();
    this.selectedImage = null;
    this.imageError = '';
  }

  onPosterSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo) {
      return;
    }

    this.posterError = '';
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(archivo.type)) {
      this.posterError = 'Usa una imagen JPG, PNG o WebP.';
      input.value = '';
      return;
    }
    if (archivo.size > 8 * 1024 * 1024) {
      this.posterError = 'El afiche no debe superar los 8 MB.';
      input.value = '';
      return;
    }

    this.invalidatePosterAnalysis();
    this.revokePosterPreview();
    this.selectedPoster = archivo;
    this.posterPreviewUrl = URL.createObjectURL(archivo);
    this.posterSummary = '';
    this.posterWarnings = [];
    this.posterMissingFields = [];
    this.posterConfidence = null;
    this.analyzePoster();
  }

  analyzePoster(): void {
    if (!this.selectedPoster || this.isAnalyzingPoster) {
      return;
    }

    const analysisId = ++this.posterAnalysisId;
    this.isAnalyzingPoster = true;
    this.posterError = '';

    this.aficheService.analizar(this.selectedPoster).subscribe({
      next: respuesta => {
        if (analysisId !== this.posterAnalysisId) {
          return;
        }
        this.isAnalyzingPoster = false;
        this.applyAfiche(respuesta);
      },
      error: (error: unknown) => {
        if (analysisId !== this.posterAnalysisId) {
          return;
        }
        this.isAnalyzingPoster = false;
        this.posterError = this.getAficheErrorMessage(error);
      }
    });
  }

  usePosterSummary(): void {
    if (this.posterSummary) {
      this.description = this.posterSummary;
    }
  }

  clearPoster(): void {
    this.invalidatePosterAnalysis();
    this.revokePosterPreview();
    this.selectedPoster = null;
    this.posterSummary = '';
    this.posterWarnings = [];
    this.posterMissingFields = [];
    this.posterConfidence = null;
    this.posterError = '';
  }

  ngOnDestroy(): void {
    this.invalidatePosterAnalysis();
    this.revokePosterPreview();
    this.revokeImagePreview();
  }

  generateCopies(): void {
    const title = this.title.trim();
    if (!title) {
      this.copyError = 'Escribe el nombre del producto para generar ideas.';
      return;
    }

    this.isGeneratingCopies = true;
    this.copyError = '';

    this.copywritingService.generate({
      titulo: title,
      descripcion: this.description.trim(),
      ...(this.price !== null && Number.isFinite(Number(this.price)) && Number(this.price) > 0
        ? { precio: Number(this.price) }
        : {}),
      ...(this.campus ? { campus: this.campus } : {}),
      plataforma: this.platform,
      tono: this.tone,
      ...(this.targetAudience.trim() ? { publicoObjetivo: this.targetAudience.trim() } : {})
    }).subscribe({
      next: response => {
        this.generatedCopies = response.copys;
        this.isGeneratingCopies = false;
      },
      error: (error: unknown) => {
        this.isGeneratingCopies = false;
        this.copyError = error instanceof HttpErrorResponse && error.status === 401
          ? 'Inicia sesión para generar copys.'
          : this.getErrorMessage(error, 'No se pudieron generar ideas. Inténtalo de nuevo.');
      }
    });
  }

  useCopy(copy: string): void {
    this.description = copy;
  }

  selectPublicationType(type: 'normal' | 'flash'): void {
    this.publicationType = type;
    this.publishError = '';
  }

  publish(): void {

    const title = this.title.trim();
    const price = Number(this.price);

    if (!title || this.price === null || !Number.isFinite(price) || price <= 0) {
      this.publishError = 'Escribe un título y un precio mayor que cero.';
      return;
    }

    this.isPublishing = true;
    this.publishError = '';

    const payload: ProductRequest = {
      titulo: title,
      descripcion: this.description.trim(),
      precio: price
    };
    if (this.campus) {
      payload.campus = this.campus;
    }

    this.productService.create(payload).subscribe({
      next: (product) => {
        if (this.selectedImage) {
          this.productService.uploadImage(product.id, this.selectedImage).subscribe({
            next: () => this.finalizePublish(product.id, true),
            error: () => this.finalizePublish(product.id, false, true)
          });
          return;
        }
        this.finalizePublish(product.id, false);
      },
      error: (error: unknown) => {
        this.isPublishing = false;
        this.publishError = this.getErrorMessage(error);
      }
    });
  }

  private finalizePublish(productId: number, withImage: boolean, imageFailed = false): void {
    this.productService.publish(productId).subscribe({
      next: () => this.reloadProducts(withImage, imageFailed),
      error: () => this.reloadProducts(withImage, imageFailed)
    });
  }

  private reloadProducts(withImage: boolean, imageFailed: boolean): void {
    this.productService.list().subscribe({
      next: () => this.finishPublish(withImage, imageFailed),
      error: () => this.finishPublish(withImage, imageFailed)
    });
  }

  private finishPublish(withImage: boolean, imageFailed: boolean): void {
    this.isPublishing = false;
    if (imageFailed) {
      this.toastService.error(
        'Imagen no subida',
        'La imagen supera el tamaño máximo permitido (15 MB). La publicación se creó sin imagen.'
      );
    } else {
      this.toastService.success(
        'Publicación creada',
        withImage ? 'Tu producto se publicó con su imagen.' : 'Tu producto ya aparece en el muro.'
      );
    }
    this.resetForm();
    this.published.emit();
  }

  private resetForm(): void {
    this.publicationType = 'normal';
    this.title = '';
    this.description = '';
    this.price = null;
    this.campus = '';
    this.generatedCopies = [];
    this.copyError = '';
    this.clearImage();
    this.clearPoster();
  }

  private applyAfiche(respuesta: AficheAnalysisResponse): void {
    const borrador = respuesta.borrador;
    if (borrador.titulo) {
      this.title = borrador.titulo;
    }
    if (borrador.descripcion) {
      this.description = borrador.descripcion;
    }
    if (borrador.precio !== null && Number.isFinite(Number(borrador.precio))) {
      this.price = Number(borrador.precio);
    }
    if (borrador.campus) {
      this.campus = borrador.campus;
    }

    this.posterSummary = respuesta.resumen;
    this.posterWarnings = respuesta.advertencias;
    this.posterMissingFields = respuesta.camposFaltantes;
    this.posterConfidence = respuesta.datos?.confianza ?? null;
  }

  private revokePosterPreview(): void {
    if (this.posterPreviewUrl) {
      URL.revokeObjectURL(this.posterPreviewUrl);
      this.posterPreviewUrl = null;
    }
  }

  private revokeImagePreview(): void {
    if (this.imagePreviewUrl) {
      URL.revokeObjectURL(this.imagePreviewUrl);
      this.imagePreviewUrl = null;
    }
  }

  private invalidatePosterAnalysis(): void {
    this.posterAnalysisId++;
    this.isAnalyzingPoster = false;
  }

  private getAficheErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      return 'Inicia sesión para analizar afiches.';
    }
    if (error instanceof HttpErrorResponse && error.status === 422) {
      return 'El afiche contiene contenido que no está permitido.';
    }
    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }
    return 'No se pudo analizar el afiche. Inténtalo de nuevo.';
  }

  private getErrorMessage(
    error: unknown,
    fallback = 'No se pudo publicar el producto. Revisa tu conexión e inténtalo de nuevo.'
  ): string {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      return 'Inicia sesión para publicar un producto.';
    }

    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }

    if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') {
      return error.error.detail;
    }

    return fallback;
  }
}

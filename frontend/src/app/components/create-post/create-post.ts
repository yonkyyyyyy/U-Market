import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProductRequest, ProductService } from '../../services/product.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-create-post',
  imports: [FormsModule],
  templateUrl: './create-post.html',
  styleUrl: './create-post.css'
})
export class CreatePost {
  private readonly productService = inject(ProductService);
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
  isPublishing = false;
  publishError = '';

  selectPublicationType(type: 'normal' | 'flash'): void {
    this.publicationType = type;
    this.publishError = '';
  }

  publish(): void {
    if (this.publicationType === 'flash') {
      this.publishError = 'Las ofertas Flash todavía no se pueden guardar. El servidor aún no admite ese tipo de publicación.';
      return;
    }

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
      next: () => {
        this.publicationType = 'normal';
        this.title = '';
        this.description = '';
        this.price = null;
        this.campus = '';
        this.isPublishing = false;
        this.published.emit();
        this.toastService.success('Publicación creada', 'Tu producto ya aparece en el muro.');
      },
      error: (error: unknown) => {
        this.isPublishing = false;
        this.publishError = this.getErrorMessage(error);
      }
    });
  }

  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      return 'Inicia sesión para publicar un producto.';
    }

    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }

    return 'No se pudo publicar el producto. Revisa tu conexión e inténtalo de nuevo.';
  }
}

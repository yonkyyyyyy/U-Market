import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DemandRequest } from '../../services/demand.service';

export interface DemandDetails {
  request: DemandRequest;
  category: string;
  campus: string;
  validForDays: number;
  imageFile: File | null;
}

@Component({
  selector: 'app-demand-request-form',
  imports: [FormsModule],
  templateUrl: './demand-request-form.html',
  styleUrl: './demand-request-form.css'
})
export class DemandRequestForm {
  @Output() readonly submitted = new EventEmitter<DemandDetails>();
  @Output() readonly cancelled = new EventEmitter<void>();
  @Input() submitting = false;

  readonly categories = [
    'Libros y apuntes',
    'Tecnología',
    'Accesorios',
    'Hogar y dormitorio',
    'Ropa y cuidado personal',
    'Otros'
  ];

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

  readonly validityOptions = [
    { days: 1, label: '24 horas' },
    { days: 3, label: '3 días' },
    { days: 7, label: '1 semana' },
    { days: 14, label: '2 semanas' }
  ];

  titulo = '';
  descripcion = '';
  presupuesto: string | number | null = '';
  categoria = '';
  campus = '';
  tags = '';
  vigencia = 7;
  selectedImage: File | null = null;
  imagePreviewUrl: string | null = null;
  imageError = '';

  onImageSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.imageError = 'Usa una imagen JPG, PNG o WebP.';
      input.value = '';
      return;
    }
    if (file.size > 8 * 1024 * 1024) {
      this.imageError = 'La imagen no debe superar los 8 MB.';
      input.value = '';
      return;
    }
    this.imageError = '';
    if (this.imagePreviewUrl) URL.revokeObjectURL(this.imagePreviewUrl);
    this.selectedImage = file;
    this.imagePreviewUrl = URL.createObjectURL(file);
  }

  clearImage(): void {
    if (this.imagePreviewUrl) URL.revokeObjectURL(this.imagePreviewUrl);
    this.imagePreviewUrl = null;
    this.selectedImage = null;
    this.imageError = '';
  }

  submit(): void {
    if (!this.titulo.trim() || !this.categoria || !this.campus) {
      return;
    }

    const parsedBudget = this.presupuesto === '' || this.presupuesto === null
      ? null
      : Number(this.presupuesto);
    if (parsedBudget !== null && (!Number.isFinite(parsedBudget) || parsedBudget <= 0)) {
      return;
    }

    this.submitted.emit({
      request: {
        titulo: this.titulo.trim(),
        descripcion: this.descripcion.trim(),
        presupuestoEstimado: parsedBudget,
        categoria: this.categoria.toLocaleUpperCase('es'),
        campus: this.campus,
        tags: this.parseTags()
      },
      category: this.categoria,
      campus: this.campus,
      validForDays: this.vigencia,
      imageFile: this.selectedImage
    });
  }

  private parseTags(): string[] {
    const tags = this.tags
      .split(',')
      .map(tag => tag.normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().toLocaleLowerCase('es'))
      .filter(tag => tag.length > 0);

    return [...new Set(tags)].slice(0, 10);
  }

  closeOnBackdrop(event: MouseEvent): void {
    if (event.target === event.currentTarget) {
      this.cancelled.emit();
    }
  }
}

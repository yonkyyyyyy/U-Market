import { Component, effect, inject, viewChild } from '@angular/core';
import { Navbar } from '../../components/navbar/navbar';
import { ProductCarousel } from '../../components/product-carousel/product-carousel';
import { CreatePost } from '../../components/create-post/create-post';
import { DemandWall } from '../../components/demand-wall/demand-wall';
import { FlashSale } from '../../components/flash-sale/flash-sale';
import { SmartSearch } from '../../components/smart-search/smart-search';
import { CreateActionService } from '../../services/create-action.service';

@Component({
  selector: 'app-publicaciones',
  imports: [
    Navbar,
    SmartSearch,
    ProductCarousel,
    FlashSale,
    CreatePost,
    DemandWall
  ],
  templateUrl: './publicaciones.html',
  styleUrl: './publicaciones.css'
})
export class Publicaciones {
  private readonly createActionService = inject(CreateActionService);
  readonly demandWall = viewChild(DemandWall);
  showPublishModal = false;

  constructor() {
    effect(() => {
      const request = this.createActionService.request();
      if (!request) {
        return;
      }
      if (request.action === 'publish') {
        this.showPublishModal = true;
        return;
      }
      this.showPublishModal = false;
      this.demandWall()?.openForm();
    });
  }

  closePublish(): void {
    this.showPublishModal = false;
  }
}

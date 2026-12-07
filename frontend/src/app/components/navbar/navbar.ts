import { Component } from '@angular/core';
import { inject, signal, computed } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { CreateAction, CreateActionService } from '../../services/create-action.service';

@Component({
  imports: [RouterLink, RouterLinkActive],
  selector: 'app-navbar',
  styleUrl: './navbar.css',
  templateUrl: './navbar.html',
})
export class Navbar {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly createActionService = inject(CreateActionService);
  protected readonly isMenuOpen = signal(false);
  protected readonly isAdmin = computed(() => this.authService.isAdmin());

  protected toggleMenu(): void {
    this.isMenuOpen.update((isOpen: boolean) => !isOpen);
  }

  protected closeMenu(): void {
    this.isMenuOpen.set(false);
  }

  protected openCreate(action: CreateAction): void {
    this.createActionService.open(action);
    this.closeMenu();
    void this.router.navigate(['/publicaciones']);
  }
}

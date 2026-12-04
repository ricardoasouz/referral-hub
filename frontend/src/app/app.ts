import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { CurrentUser } from './core/current-user';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly user = inject(CurrentUser);

  protected onNameChange(event: Event): void {
    this.user.set((event.target as HTMLInputElement).value);
  }
}

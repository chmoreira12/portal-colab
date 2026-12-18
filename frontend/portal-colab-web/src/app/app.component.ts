import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';

@Component({
  selector: 'app-root',
  imports: [MatCardModule],
  template: '<main><mat-card><mat-card-header><mat-card-title>Portal Colab</mat-card-title></mat-card-header><mat-card-content>Portal de serviços ao colaborador.</mat-card-content></mat-card></main>',
  styles: ['main { max-width: 560px; margin: 10vh auto; padding: 24px; }']
})
export class AppComponent {}

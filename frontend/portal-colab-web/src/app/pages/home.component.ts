import { Component, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { AuthService } from '../core/auth.service';
@Component({imports:[MatCardModule],template:`<h1>Início</h1><mat-card style="padding:24px"><h2>Bem-vindo ao Portal Colab</h2><p>{{auth.account()?.email}}</p><p>Use o menu lateral para acessar os serviços disponíveis ao seu perfil.</p></mat-card>`})
export class HomeComponent {readonly auth=inject(AuthService);}

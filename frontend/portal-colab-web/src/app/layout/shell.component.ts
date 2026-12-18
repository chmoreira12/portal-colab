import { Component, inject, computed, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { AuthService, Role } from '../core/auth.service';
import { NotificationApi } from '../core/notification-api.service';
import { RequestApi } from '../core/request-api.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

interface MenuItem {label:string; path:string; roles?:Role[];}
@Component({
  imports:[RouterLink,RouterLinkActive,RouterOutlet,MatButtonModule],
  template:`
    <div class="workspace" [class.menu-open]="open()">
      <aside class="sidebar">
        <div class="logo">PORTAL <strong>COLAB</strong></div>
        <nav aria-label="Menu principal">
          @for(item of menu();track item.path) {
            <a [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{exact:item.path==='/'}" (click)="open.set(false)">{{item.label}} @if (item.path === '/notifications' && (notifications.unread() ?? 0) > 0) { <span class="count">{{notifications.unread()}}</span> } @if (item.path === '/received' && (requests.pendingReceived() ?? 0) > 0) { <span class="count">{{requests.pendingReceived()}}</span> }</a>
          }
        </nav>
        <button mat-button (click)="logout()">Sair</button>
      </aside>
      <div class="main-area">
        <header><button mat-button class="mobile-menu" (click)="toggleMenu()" [attr.aria-expanded]="open()">Menu</button><span>Portal do colaborador</span><span class="identity">{{auth.account()?.email}}</span></header>
        <main class="content"><router-outlet /></main>
      </div>
    </div>`,
  styles:[`
    .workspace{display:flex;min-height:100dvh}.sidebar{width:250px;flex-shrink:0;background:#102b48;color:#fff;padding:24px 16px;display:flex;flex-direction:column;gap:20px}
    .logo{padding:12px;letter-spacing:1px}.sidebar nav{display:grid;gap:4px;flex:1}.sidebar a{padding:12px;color:#dae6f3;text-decoration:none;border-radius:8px}.sidebar a.active,.sidebar a:hover{background:#2a5074;color:white}
    .count{margin-left:4px;border-radius:12px;background:#dae6f3;color:#102b48;padding:2px 7px;font-size:12px}.sidebar button{color:white}.main-area{min-width:0;flex:1}header{min-height:64px;background:white;border-bottom:1px solid #dde4eb;display:flex;gap:16px;align-items:center;padding:12px 24px}.identity{margin-left:auto;font-size:13px;overflow-wrap:anywhere}.content{padding:28px;max-width:1400px;margin:auto}.mobile-menu{display:none}
    @media(max-width:760px){.sidebar{display:none;position:fixed;inset:0 auto 0 0;z-index:10;overflow:auto}.menu-open .sidebar{display:flex}.menu-open .main-area{margin-left:0}.mobile-menu{display:inline-flex}.content{padding:16px}header{padding:8px;flex-wrap:wrap}.identity{margin-left:0}}
  `]
})
export class ShellComponent {
  readonly auth=inject(AuthService);
  readonly notifications=inject(NotificationApi);
  readonly requests=inject(RequestApi);
  constructor() {
    this.notifications.clearCount();
    this.requests.clearPending();
    if(this.auth.account()?.role==='MANAGER' || this.auth.account()?.role==='ADMIN') {
      this.requests.receivedSummary().pipe(takeUntilDestroyed()).subscribe({error:()=>this.requests.clearPending()});
    }
    this.notifications.refreshCount().pipe(takeUntilDestroyed()).subscribe({error:()=>{}});
  }
  private readonly router=inject(Router);
  readonly open=signal(false);
  private readonly items:MenuItem[]=[
    {label:'Início',path:'/'},{label:'Meu perfil',path:'/profile'},
    {label:'Requerimentos',path:'/requests',roles:['MANAGER','COLLABORATOR']},
    {label:'Requerimentos recebidos',path:'/received',roles:['MANAGER','ADMIN']},
    {label:'Minha equipe',path:'/team',roles:['MANAGER']},
    {label:'Relatórios',path:'/reports',roles:['MANAGER']},
    {label:'Usuários',path:'/users',roles:['ADMIN']},
    {label:'Setores',path:'/departments',roles:['ADMIN']},
    {label:'Cargos',path:'/positions',roles:['ADMIN']},
    {label:'Documentos',path:'/documents'},{label:'Comunicados',path:'/announcements'},
    {label:'Calendário',path:'/calendar',roles:['MANAGER','COLLABORATOR']},
    {label:'Auditoria',path:'/audit',roles:['ADMIN']},
    {label:'Notificações',path:'/notifications'},
    {label:'Configurações',path:'/settings'}
  ];
  readonly menu=computed(()=>this.items.filter(item=>!item.roles||!!this.auth.account() && item.roles.includes(this.auth.account()!.role)));
  toggleMenu():void {this.open.update(value=>!value);}
  logout():void{this.auth.clear();void this.router.navigateByUrl('/login');}
}

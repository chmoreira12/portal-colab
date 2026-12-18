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
    <div class="workspace" [class.menu-open]="open()" (keydown.escape)="closeMenu(toggle)">
      <button type="button" class="mobile-menu" #toggle aria-controls="portal-menu"
              (click)="toggleMenu()" [attr.aria-expanded]="open()">{{open() ? 'Fechar menu' : 'Menu'}}</button>
      <aside class="sidebar" id="portal-menu">
        <div class="logo">PORTAL <strong>COLAB</strong></div>
        <nav aria-label="Menu principal">
          @for(item of menu();track item.path) {
            <a [routerLink]="item.path" routerLinkActive="active" ariaCurrentWhenActive="page" [routerLinkActiveOptions]="{exact:item.path==='/'}" (click)="closeMenu(toggle)">{{item.label}} @if (item.path === '/notifications' && (notifications.unread() ?? 0) > 0) { <span class="count">{{notifications.unread()}}</span> } @if (item.path === '/received' && (requests.pendingReceived() ?? 0) > 0) { <span class="count">{{requests.pendingReceived()}}</span> }</a>
          }
        </nav>
        <button mat-button (click)="logout()">Sair</button>
      </aside>
      <div class="main-area">
        <header><span class="role">{{roleName()}}</span><span class="identity">{{auth.account()?.email}}</span></header>
        <main class="content"><router-outlet /></main>
      </div>
    </div>`,
  styles:[`
    .workspace{display:grid;grid-template-columns:256px minmax(0,1fr);min-height:100dvh}
    .sidebar{position:sticky;top:0;height:100dvh;overflow:auto;background:#102b48;color:white;padding:20px 14px;display:flex;flex-direction:column;gap:18px}
    .logo{padding:10px 14px 20px;letter-spacing:2px;border-bottom:1px solid #ffffff30}
    .logo strong{color:#8ae4d3}
    nav{display:grid;align-content:start;gap:3px;flex:1}
    nav a{padding:11px 12px;display:flex;align-items:center;justify-content:space-between;gap:6px;color:#dfebfa;font-size:14px;text-decoration:none;border-radius:8px}
    nav a:hover{background:#1b3b5b}
    nav a.active{background:#235073;color:white;font-weight:650;box-shadow:inset 3px 0 #80dfcc}
    .count{border-radius:12px;background:#dbf6ef;color:#103d44;padding:1px 7px;font-size:12px}
    .sidebar button{color:white;flex-shrink:0}
    .sidebar :focus-visible{outline-color:#8ae4d3}
    .main-area{min-width:0}
    header{min-height:64px;background:white;border-bottom:1px solid #dde4eb;display:flex;gap:12px;align-items:center;padding:12px 28px}
    .role{font-size:14px;font-weight:650;color:#165460}
    .identity{margin-left:auto;font-size:14px;color:#445d75;overflow-wrap:anywhere}
    .content{padding:clamp(20px,3vw,44px);max-width:1320px;margin:auto}
    .mobile-menu{display:none}
    @media(max-width:760px){
      .workspace{display:block}
      .mobile-menu{display:block;width:100%;text-align:left;padding:14px 16px;background:#102b48;color:white;border:0;font:inherit;font-weight:600;cursor:pointer}
      .mobile-menu:before{content:'☰';margin-right:10px}
      .mobile-menu:after{content:'PORTAL COLAB';float:right;font-size:13px;letter-spacing:1px;line-height:24px;color:#a2eddf}
      .sidebar{display:none;position:static;height:auto;padding:0 12px 12px;gap:8px}
      .logo{display:none}
      .menu-open .sidebar{display:flex}
      .content{padding:16px}
      header{padding:10px 16px;min-height:48px}
      .identity{text-align:right;font-size:12px}
    }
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
  readonly roleName=computed(()=> {
    const role=this.auth.account()?.role;
    return role==='ADMIN' ? 'Administrador' : role==='MANAGER' ? 'Gerente' : 'Colaborador';
  });
  closeMenu(toggle:HTMLButtonElement):void {
    if(this.open()) { this.open.set(false); toggle.focus(); }
  }
  toggleMenu():void {this.open.update(value=>!value);}
  logout():void{this.auth.clear();void this.router.navigateByUrl('/login');}
}

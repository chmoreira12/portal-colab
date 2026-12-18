import { Routes } from '@angular/router';
import { signedIn, passwordRequired, roleGuard } from './core/auth.guards';
import { LoginComponent } from './auth/login.component';
import { ChangePasswordComponent } from './auth/change-password.component';
import { ShellComponent } from './layout/shell.component';
import { HomeComponent } from './pages/home.component';
import { ProfileComponent } from './pages/profile.component';
import { TeamComponent } from './pages/team.component';
import { CatalogComponent } from './pages/catalog.component';
import { EmployeesComponent } from './pages/employees.component';
import { RequestsComponent } from './pages/requests.component';
import { ReceivedRequestsComponent } from './pages/received-requests.component';
import { NotificationsComponent } from './pages/notifications.component';
import { ReportsComponent } from './pages/reports.component';
import { CalendarComponent } from './pages/calendar.component';
import { AnnouncementsComponent } from './pages/announcements.component';
import { DocumentsComponent } from './pages/documents.component';
import { PlaceholderComponent } from './pages/placeholder.component';
import { Role } from './core/auth.service';

function page(path:string,title:string,roles?:Role[]) {
  return {path,component:PlaceholderComponent,canActivate:[roleGuard],data:{title,roles}};
}
export const routes:Routes=[
  {path:'login',component:LoginComponent},
  {path:'change-password',component:ChangePasswordComponent,canActivate:[passwordRequired]},
  {path:'',component:ShellComponent,canActivate:[signedIn],canActivateChild:[signedIn],children:[
    {path:'',component:HomeComponent},
    {path:'profile',component:ProfileComponent},{path:'requests',component:RequestsComponent,canActivate:[roleGuard],data:{roles:['MANAGER','COLLABORATOR']}},
    {path:'received',component:ReceivedRequestsComponent,canActivate:[roleGuard],data:{roles:['MANAGER','ADMIN']}},
    {path:'team',component:TeamComponent,canActivate:[roleGuard],data:{roles:['MANAGER']}},{path:'reports',component:ReportsComponent,canActivate:[roleGuard],data:{roles:['MANAGER']}},
    {path:'users',component:EmployeesComponent,canActivate:[roleGuard],data:{roles:['ADMIN']}},{path:'departments',component:CatalogComponent,canActivate:[roleGuard],data:{roles:['ADMIN'],kind:'departments'}},
    {path:'positions',component:CatalogComponent,canActivate:[roleGuard],data:{roles:['ADMIN'],kind:'positions'}},
    {path:'documents',component:DocumentsComponent},{path:'announcements',component:AnnouncementsComponent},{path:'calendar',component:CalendarComponent,canActivate:[roleGuard],data:{roles:['MANAGER','COLLABORATOR']}},
    page('audit','Auditoria',['ADMIN']),{path:'notifications',component:NotificationsComponent},{path:'settings',component:ChangePasswordComponent,data:{voluntary:true}}
  ]},
  {path:'**',redirectTo:''}
];

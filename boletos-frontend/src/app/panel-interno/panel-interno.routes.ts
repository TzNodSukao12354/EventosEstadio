import { Routes } from '@angular/router';
import { LoginComponent } from './login/login';
import { AdminComponent } from './admin/admin';
import { PersonalComponent } from './personal/personal';
import { UsuariosComponent } from './usuarios/usuarios';
import { ScannerComponent } from './scanner/scanner';
import { CambiarPasswordComponent } from './cambiar-password/cambiar-password';
import { adminGuard, venueManagementGuard, scannerGuard } from '../shared/guards/admin.guard';

export const routes: Routes = [
  { path: '', redirectTo: '/login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'dashboard', component: AdminComponent, canActivate: [venueManagementGuard] },
  { path: 'admin', component: AdminComponent, canActivate: [venueManagementGuard] },
  { path: 'admin/usuarios', component: UsuariosComponent, canActivate: [adminGuard] },
  { path: 'admin/personal', component: PersonalComponent, canActivate: [adminGuard] },
  { path: 'scanner', component: ScannerComponent, canActivate: [scannerGuard] },
  { path: 'cuenta/seguridad', component: CambiarPasswordComponent },
  { path: '**', redirectTo: '/login' }
];

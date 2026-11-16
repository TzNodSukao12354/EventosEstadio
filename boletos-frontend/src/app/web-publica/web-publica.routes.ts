import { Routes } from '@angular/router';
import { ListaEventosComponent } from './lista-eventos/lista-eventos';
import { MisEntradasComponent } from './mis-entradas/mis-entradas';
import { LoginUsuarioComponent } from './login-usuario/login-usuario';

export const routes: Routes = [
  { path: '', redirectTo: '/eventos', pathMatch: 'full' },
  { path: 'eventos', component: ListaEventosComponent },
  { path: 'login-usuario', component: LoginUsuarioComponent },
  { path: 'mis-entradas', component: MisEntradasComponent },
  { path: '**', redirectTo: '/eventos' }
];

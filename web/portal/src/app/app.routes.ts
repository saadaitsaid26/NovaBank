import { Routes } from '@angular/router';
import { PortalPage } from './pages/portal/portal.page';

export const routes: Routes = [
  { path: '', component: PortalPage },
  { path: '**', redirectTo: '' }
];

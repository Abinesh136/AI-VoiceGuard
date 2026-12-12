import { Routes } from '@angular/router';
import { CustomerComponent } from './features/customer/customer.component';
import { PartnerComponent } from './features/partner/partner.component';
import { OpsConsoleComponent } from './features/ops-console/ops-console.component';
import { SplitDemoComponent } from './features/demo/split-demo.component';
import { UseCasesComponent } from './features/use-cases/use-cases.component';

export const routes: Routes = [
  { path: '', redirectTo: 'customer', pathMatch: 'full' },
  { path: 'customer', component: CustomerComponent },
  { path: 'partner', component: PartnerComponent },
  { path: 'demo', component: SplitDemoComponent },
  { path: 'ops', component: OpsConsoleComponent },
  { path: 'use-cases', component: UseCasesComponent },
  { path: '**', redirectTo: 'customer' }
];

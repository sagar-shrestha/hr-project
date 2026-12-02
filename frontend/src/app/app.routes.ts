import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login.component';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'signup', loadComponent: () => import('./pages/signup.component').then(m => m.SignupComponent) },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    children: [
      { path: '', loadComponent: () => import('./pages/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'attendance', loadComponent: () => import('./pages/attendance.component').then(m => m.AttendanceComponent) },
      { path: 'jobs', loadComponent: () => import('./pages/jobs.component').then(m => m.JobsComponent) },
      { path: 'reports', loadComponent: () => import('./pages/reports.component').then(m => m.ReportsComponent) },
    ]
  },
  { path: 'users', canActivate: [authGuard], loadComponent: () => import('./pages/user-management.component').then(m => m.UserManagementComponent) },
  { path: 'users/new', canActivate: [authGuard], loadComponent: () => import('./pages/user-form.component').then(m => m.UserFormComponent) },
  { path: 'users/:id/edit', canActivate: [authGuard], loadComponent: () => import('./pages/user-form.component').then(m => m.UserFormComponent) },
  { path: 'users/:id', canActivate: [authGuard], loadComponent: () => import('./pages/user-details.component').then(m => m.UserDetailsComponent) },
  { path: 'employees', canActivate: [authGuard], loadComponent: () => import('./pages/employees.component').then(m => m.EmployeesComponent) },
  { path: 'permissions', canActivate: [authGuard], loadComponent: () => import('./pages/permissions.component').then(m => m.PermissionsComponent) },
  { path: 'screens', canActivate: [authGuard], loadComponent: () => import('./pages/screens.component').then(m => m.ScreensComponent) },
  { path: 'privileges', canActivate: [authGuard], loadComponent: () => import('./pages/privileges.component').then(m => m.PrivilegesComponent) },
  { path: 'endpoint-roles', canActivate: [authGuard], loadComponent: () => import('./pages/endpoint-roles.component').then(m => m.EndpointRolesComponent) },
  { path: 'leaves', canActivate: [authGuard], loadComponent: () => import('./pages/leave.component').then(m => m.LeaveComponent) },
  { path: 'payroll', canActivate: [authGuard], loadComponent: () => import('./pages/payroll.component').then(m => m.PayrollComponent) },
  { path: '', loadComponent: () => import('./pages/index.component').then(m => m.IndexComponent) },
  { path: '**', loadComponent: () => import('./pages/not-found.component').then(m => m.NotFoundComponent) }
];

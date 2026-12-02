import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { forkJoin } from 'rxjs';
import { SidebarService } from '../core/services/sidebar.service';
import { PrivilegeService, PrivilegeResponse } from '../core/services/privilege.service';
import { ModuleService, ModuleResponse } from '../core/services/module.service';
import { STATUSES, Status } from '../core/models/status.model';
import { DashboardSidebarComponent } from '../shared/components/dashboard-sidebar.component';
import { DashboardHeaderComponent } from '../shared/components/dashboard-header.component';
import {
  CardComponent,
  CardHeaderComponent,
  CardTitleComponent,
  CardContentComponent
} from '../shared/components/card.component';
import { BadgeComponent } from '../shared/components/badge.component';
import { ButtonComponent } from '../shared/components/button.component';
import { InputComponent } from '../shared/components/input.component';
import {
  LucideAngularModule,
  Key,
  ShieldCheck,
  Layers,
  Search,
  Plus,
  Trash2,
  Pencil,
  Info
} from 'lucide-angular';

@Component({
  selector: 'app-privileges',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterModule,
    DashboardSidebarComponent,
    DashboardHeaderComponent,
    CardComponent,
    CardHeaderComponent,
    CardTitleComponent,
    CardContentComponent,
    BadgeComponent,
    ButtonComponent,
    InputComponent,
    LucideAngularModule
  ],
  template: `
    <div class="min-h-screen bg-background">
      <app-dashboard-sidebar />
      <app-dashboard-header />

      <main
        [class]="'pt-32 pb-12 px-6 lg:px-10 transition-all duration-300 ease-in-out ' +
                 (sidebarService.mobileOpen() ? 'opacity-50 pointer-events-none md:opacity-100 md:pointer-events-auto' : '')"
        [style.margin-left]="sidebarService.collapsed() || sidebarService.isMobile() ? (sidebarService.isMobile() ? '0' : '80px') : '280px'"
      >
        <div class="max-w-7xl mx-auto space-y-8 animate-fade-in-up">
          <div class="mb-2">
            <h1 class="text-3xl md:text-4xl font-display font-bold tracking-tight">Privileges</h1>
            <p class="text-muted-foreground mt-2 flex items-center gap-2">
              <lucide-icon [img]="KeyIcon" class="h-4 w-4 text-sidebar-accent" />
              Actions a role can perform on a module, combined into permissions
            </p>
          </div>

          <!-- Summary -->
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-primary/10 flex items-center justify-center text-primary">
                  <lucide-icon [img]="KeyIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ totalCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Total Privileges</p>
                </div>
              </app-card-content>
            </app-card>
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-emerald-500/10 flex items-center justify-center text-emerald-600">
                  <lucide-icon [img]="ShieldCheckIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ activeCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Active</p>
                </div>
              </app-card-content>
            </app-card>
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-sidebar-accent/10 flex items-center justify-center text-sidebar-accent">
                  <lucide-icon [img]="LayersIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ moduleLinkCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Module Links</p>
                </div>
              </app-card-content>
            </app-card>
          </div>

          @if (modules().length === 0) {
            <div class="rounded-xl border border-amber-500/30 bg-amber-500/5 px-4 py-3 text-sm">
              <div class="flex items-start gap-2 text-amber-800 dark:text-amber-300">
                <lucide-icon [img]="InfoIcon" class="h-4 w-4 mt-0.5 shrink-0" />
                <p>No modules exist yet. Create modules from the <a routerLink="/screens" class="underline font-medium">Screens</a> page, then link privileges to them from the <a routerLink="/permissions" class="underline font-medium">Permissions</a> page.</p>
              </div>
            </div>
          }

          <div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
            <!-- Registry -->
            <div class="lg:col-span-2 space-y-6">
              <app-card class="border-border/50 shadow-soft">
                <app-card-header>
                  <app-card-title>
                    <div class="flex items-center justify-between">
                      <div class="flex items-center gap-2">
                        <lucide-icon [img]="KeyIcon" class="h-5 w-5 text-primary" />
                        <span>Privilege Registry</span>
                      </div>
                      <app-badge variant="secondary" class="rounded-lg">{{ filteredPrivileges().length }} Shown</app-badge>
                    </div>
                  </app-card-title>
                </app-card-header>
                <app-card-content class="space-y-4">
                  <div class="flex flex-col sm:flex-row gap-3">
                    <div class="relative flex-1">
                      <lucide-icon [img]="SearchIcon" class="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground pointer-events-none" />
                      <input
                        type="text"
                        placeholder="Search privileges or modules..."
                        [value]="searchTerm()"
                        (input)="onSearch($event)"
                        class="w-full h-10 pl-10 pr-4 bg-secondary/30 border border-border/50 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-sidebar-accent/10 transition-all"
                      />
                    </div>
                    <select
                      [value]="statusFilter()"
                      (change)="onStatusFilter($event)"
                      class="h-10 rounded-xl border border-border/50 bg-secondary/30 px-3 text-sm focus:outline-none focus:ring-2 focus:ring-sidebar-accent/10"
                    >
                      <option value="">All Statuses</option>
                      @for (status of statuses; track status) {
                        <option [value]="status">{{ status }}</option>
                      }
                    </select>
                  </div>

                  @if (loading()) {
                    <div class="flex justify-center py-12">
                      <div class="h-8 w-8 border-4 border-primary border-t-transparent rounded-full animate-spin"></div>
                    </div>
                  } @else {
                    <div class="divide-y divide-border/30">
                      @for (privilege of filteredPrivileges(); track privilege.id) {
                        <div class="py-4 group">
                          <div class="flex items-start justify-between gap-4">
                            <div class="flex items-start gap-4 min-w-0">
                              <div class="h-10 w-10 rounded-xl bg-primary/10 flex items-center justify-center text-primary shrink-0">
                                <lucide-icon [img]="KeyIcon" class="h-5 w-5" />
                              </div>
                              <div class="min-w-0">
                                <div class="flex items-center gap-2 flex-wrap">
                                  <p class="font-semibold text-sm">{{ privilege.name }}</p>
                                  <app-badge variant="outline" class="font-mono text-[10px] tracking-wider uppercase rounded-md">
                                    {{ privilege.code }}
                                  </app-badge>
                                  <app-badge
                                    [variant]="statusVariant(privilege.status)"
                                    class="rounded-lg px-2.5 py-0.5 text-[9px] font-bold tracking-widest uppercase"
                                  >
                                    {{ privilege.status }}
                                  </app-badge>
                                </div>
                                <div class="flex flex-wrap items-center gap-1.5 mt-2">
                                  @if (modulesUsing(privilege.id).length === 0) {
                                    <span class="text-xs text-muted-foreground italic">Not linked to any module</span>
                                  } @else {
                                    <span class="text-[10px] uppercase tracking-wider text-muted-foreground">Used by</span>
                                    @for (moduleName of modulesUsing(privilege.id); track moduleName) {
                                      <span class="inline-flex items-center gap-1 rounded-md bg-secondary/50 border border-border/50 px-2 py-0.5 text-[11px] text-muted-foreground">
                                        <lucide-icon [img]="LayersIcon" class="h-3 w-3" />
                                        {{ moduleName }}
                                      </span>
                                    }
                                  }
                                </div>
                              </div>
                            </div>
                            <div class="flex items-center gap-1 shrink-0">
                              <app-button
                                variant="ghost"
                                size="icon"
                                class="h-8 w-8 text-muted-foreground hover:bg-sidebar-accent/10 hover:text-sidebar-accent opacity-0 group-hover:opacity-100 transition-all rounded-lg"
                                (click)="startEdit(privilege)"
                                title="Edit privilege"
                              >
                                <lucide-icon [img]="PencilIcon" class="h-4 w-4" />
                              </app-button>
                              <app-button
                                variant="ghost"
                                size="icon"
                                class="h-8 w-8 text-destructive/70 hover:bg-destructive/10 hover:text-destructive opacity-0 group-hover:opacity-100 transition-all rounded-lg"
                                (click)="deactivatePrivilege(privilege)"
                                title="Deactivate privilege"
                              >
                                <lucide-icon [img]="TrashIcon" class="h-4 w-4" />
                              </app-button>
                            </div>
                          </div>
                        </div>
                      }
                      @if (filteredPrivileges().length === 0) {
                        <p class="text-sm text-muted-foreground text-center py-8">
                          {{ searchTerm() || statusFilter() ? 'No privileges match your filters.' : 'No privileges configured yet. Create the first one.' }}
                        </p>
                      }
                    </div>
                  }
                </app-card-content>
              </app-card>
            </div>

            <!-- Create / edit form -->
            <div class="space-y-6">
              <app-card class="border-border/50 shadow-soft sticky top-36">
                <app-card-header>
                  <app-card-title>
                    <div class="flex items-center gap-2">
                      <lucide-icon [img]="editingId() ? PencilIcon : PlusIcon" class="h-5 w-5 text-primary" />
                      <span>{{ editingId() ? 'Edit Privilege' : 'Add New Privilege' }}</span>
                    </div>
                  </app-card-title>
                </app-card-header>
                <app-card-content>
                  <form [formGroup]="form" (ngSubmit)="submit()" class="space-y-5">
                    @if (formError()) {
                      <div class="rounded-xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive">
                        {{ formError() }}
                      </div>
                    }

                    <div class="space-y-2">
                      <label class="text-sm font-medium">Privilege Name</label>
                      <app-input
                        formControlName="name"
                        placeholder="e.g. View"
                        [maxlength]="100"
                        class="block w-full"
                      />
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      <div class="space-y-2">
                        <label class="text-sm font-medium">Code</label>
                        <app-input
                          formControlName="code"
                          placeholder="e.g. VIEW"
                          [maxlength]="20"
                          class="block w-full"
                        />
                      </div>
                      <div class="space-y-2">
                        <label class="text-sm font-medium">Status</label>
                        <select
                          formControlName="status"
                          class="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
                        >
                          @for (status of statuses; track status) {
                            <option [value]="status">{{ status }}</option>
                          }
                        </select>
                      </div>
                    </div>

                    <p class="text-xs text-muted-foreground">
                      Name and code must be unique. Code is limited to 20 characters.
                    </p>

                    <div class="flex gap-3 pt-2">
                      @if (editingId()) {
                        <app-button type="button" variant="outline" class="flex-1" (click)="cancelEdit()">
                          Cancel
                        </app-button>
                      }
                      <app-button type="submit" variant="default" class="flex-1" [loading]="submitting()">
                        {{ editingId() ? 'Update Privilege' : 'Create Privilege' }}
                      </app-button>
                    </div>
                  </form>
                </app-card-content>
              </app-card>
            </div>
          </div>
        </div>
      </main>
    </div>
  `,
  styles: [`
    .animate-fade-in-up { animation: fadeInUp 0.5s ease-out; }
    @keyframes fadeInUp { from { opacity: 0; transform: translateY(15px); } to { opacity: 1; transform: translateY(0); } }
  `]
})
export class PrivilegesComponent implements OnInit {
  private privilegeService = inject(PrivilegeService);
  private moduleService = inject(ModuleService);
  private fb = inject(FormBuilder);
  sidebarService = inject(SidebarService);

  KeyIcon = Key;
  ShieldCheckIcon = ShieldCheck;
  LayersIcon = Layers;
  SearchIcon = Search;
  PlusIcon = Plus;
  TrashIcon = Trash2;
  PencilIcon = Pencil;
  InfoIcon = Info;

  statuses = STATUSES;

  privileges = signal<PrivilegeResponse[]>([]);
  modules = signal<ModuleResponse[]>([]);
  loading = signal(true);
  submitting = signal(false);
  formError = signal<string | null>(null);
  searchTerm = signal('');
  statusFilter = signal<Status | ''>('');
  editingId = signal<number | null>(null);

  form: FormGroup = this.fb.group({
    name: ['', [Validators.required]],
    code: ['', [Validators.required]],
    status: ['ACTIVE', [Validators.required]]
  });

  totalCount = computed(() => this.privileges().length);

  activeCount = computed(() => this.privileges().filter(privilege => privilege.status === 'ACTIVE').length);

  moduleLinkCount = computed(() =>
    this.modules().reduce((total, module) => total + module.privileges.length, 0)
  );

  private moduleUsage = computed(() => {
    const usage = new Map<number, string[]>();
    for (const module of this.modules()) {
      for (const privilege of module.privileges) {
        const modules = usage.get(privilege.id) ?? [];
        modules.push(module.name);
        usage.set(privilege.id, modules);
      }
    }
    return usage;
  });

  filteredPrivileges = computed(() => {
    const term = this.searchTerm().trim().toLowerCase();
    const status = this.statusFilter();
    return this.privileges().filter(privilege => {
      const matchesStatus = !status || privilege.status === status;
      const matchesTerm = !term
        || privilege.name.toLowerCase().includes(term)
        || privilege.code.toLowerCase().includes(term)
        || this.modulesUsing(privilege.id).some(moduleName => moduleName.toLowerCase().includes(term));
      return matchesStatus && matchesTerm;
    });
  });

  ngOnInit() {
    this.loadAll();
  }

  loadAll() {
    this.loading.set(true);
    forkJoin({
      privileges: this.privilegeService.getAll(),
      modules: this.moduleService.getAll()
    }).subscribe({
      next: ({ privileges, modules }) => {
        this.privileges.set(privileges ?? []);
        this.modules.set(modules ?? []);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.formError.set(this.errorMessage(err));
      }
    });
  }

  fetchPrivileges() {
    this.privilegeService.getAll().subscribe({
      next: (privileges) => this.privileges.set(privileges ?? []),
      error: (err) => this.formError.set(this.errorMessage(err))
    });
  }

  modulesUsing(privilegeId: number): string[] {
    return this.moduleUsage().get(privilegeId) ?? [];
  }

  onSearch(event: Event) {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  onStatusFilter(event: Event) {
    this.statusFilter.set((event.target as HTMLSelectElement).value as Status | '');
  }

  statusVariant(status: Status): 'success' | 'secondary' | 'destructive' | 'outline' {
    switch (status) {
      case 'ACTIVE':
        return 'success';
      case 'INACTIVE':
        return 'secondary';
      case 'DISABLED':
        return 'destructive';
      default:
        return 'outline';
    }
  }

  startEdit(privilege: PrivilegeResponse) {
    this.editingId.set(privilege.id);
    this.formError.set(null);
    this.form.patchValue({
      name: privilege.name,
      code: privilege.code,
      status: privilege.status
    });
  }

  cancelEdit() {
    this.editingId.set(null);
    this.resetToCreate();
  }

  submit() {
    this.form.markAllAsTouched();
    this.formError.set(null);

    const name = String(this.form.get('name')?.value ?? '').trim();
    const code = String(this.form.get('code')?.value ?? '').trim().toUpperCase();
    const status = this.form.get('status')?.value as Status;

    if (!name || !code) {
      return;
    }
    if (code.length > 20) {
      this.formError.set('Privilege code must be 20 characters or fewer.');
      return;
    }

    this.submitting.set(true);
    const editingId = this.editingId();

    if (editingId !== null) {
      this.privilegeService.update(editingId, { name, code, status }).subscribe({
        next: () => {
          this.submitting.set(false);
          this.cancelEdit();
          this.fetchPrivileges();
        },
        error: (err) => this.handleError(err)
      });
      return;
    }

    this.privilegeService.create({ name, code, status }).subscribe({
      next: () => {
        this.submitting.set(false);
        this.cancelEdit();
        this.fetchPrivileges();
      },
      error: (err) => this.handleError(err)
    });
  }

  deactivatePrivilege(privilege: PrivilegeResponse) {
    if (!confirm(`Deactivate the "${privilege.name}" privilege? It is soft-deleted (status becomes INACTIVE).`)) {
      return;
    }
    this.privilegeService.delete(privilege.id).subscribe({
      next: () => {
        if (this.editingId() === privilege.id) {
          this.cancelEdit();
        }
        this.fetchPrivileges();
      },
      error: (err) => this.formError.set(this.errorMessage(err))
    });
  }

  private resetToCreate() {
    this.formError.set(null);
    this.form.reset({ name: '', code: '', status: 'ACTIVE' });
    this.form.markAsPristine();
    this.form.markAsUntouched();
  }

  private handleError(err: unknown) {
    this.submitting.set(false);
    this.formError.set(this.errorMessage(err));
  }

  private errorMessage(err: unknown): string {
    const response = err as { error?: { message?: string } };
    return response?.error?.message || 'Something went wrong. Please try again.';
  }
}

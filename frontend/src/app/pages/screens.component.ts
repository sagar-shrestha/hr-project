import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { SidebarService } from '../core/services/sidebar.service';
import {
  ScreenService,
  ScreenResponse,
  ScreenModuleRequest,
  Status
} from '../core/services/screen.service';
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
  Monitor,
  Layers,
  Search,
  Plus,
  Trash2,
  Pencil
} from 'lucide-angular';

const STATUSES: Status[] = ['ACTIVE', 'INACTIVE', 'DISABLED', 'REMOVED'];

@Component({
  selector: 'app-screens',
  standalone: true,
  imports: [
    ReactiveFormsModule,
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
            <h1 class="text-3xl md:text-4xl font-display font-bold tracking-tight">Screens</h1>
            <p class="text-muted-foreground mt-2 flex items-center gap-2">
              <lucide-icon [img]="MonitorIcon" class="h-4 w-4 text-sidebar-accent" />
              Define application screens and the modules each screen exposes
            </p>
          </div>

          <!-- Summary -->
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-primary/10 flex items-center justify-center text-primary">
                  <lucide-icon [img]="MonitorIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ totalCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Total Screens</p>
                </div>
              </app-card-content>
            </app-card>
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-emerald-500/10 flex items-center justify-center text-emerald-600">
                  <lucide-icon [img]="LayersIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ activeCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Active Screens</p>
                </div>
              </app-card-content>
            </app-card>
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-sidebar-accent/10 flex items-center justify-center text-sidebar-accent">
                  <lucide-icon [img]="LayersIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ moduleCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Linked Modules</p>
                </div>
              </app-card-content>
            </app-card>
          </div>

          <div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
            <!-- Screen registry -->
            <div class="lg:col-span-2 space-y-6">
              <app-card class="border-border/50 shadow-soft">
                <app-card-header>
                  <app-card-title>
                    <div class="flex items-center justify-between">
                      <div class="flex items-center gap-2">
                        <lucide-icon [img]="MonitorIcon" class="h-5 w-5 text-primary" />
                        <span>Screen Registry</span>
                      </div>
                      <app-badge variant="secondary" class="rounded-lg">{{ filteredScreens().length }} Shown</app-badge>
                    </div>
                  </app-card-title>
                </app-card-header>
                <app-card-content class="space-y-4">
                  <div class="flex flex-col sm:flex-row gap-3">
                    <div class="relative flex-1">
                      <lucide-icon [img]="SearchIcon" class="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground pointer-events-none" />
                      <input
                        type="text"
                        placeholder="Search screens or modules..."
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
                      @for (screen of filteredScreens(); track screen.id) {
                        <div class="py-4 group">
                          <div class="flex items-start justify-between gap-4">
                            <div class="flex items-start gap-4 min-w-0">
                              <div class="h-10 w-10 rounded-xl bg-primary/10 flex items-center justify-center text-primary shrink-0">
                                <lucide-icon [img]="MonitorIcon" class="h-5 w-5" />
                              </div>
                              <div class="min-w-0">
                                <div class="flex items-center gap-2 flex-wrap">
                                  <p class="font-semibold text-sm">{{ screen.name }}</p>
                                  <app-badge variant="outline" class="font-mono text-[10px] tracking-wider uppercase rounded-md">
                                    {{ screen.code }}
                                  </app-badge>
                                  <app-badge
                                    [variant]="statusVariant(screen.status)"
                                    class="rounded-lg px-2.5 py-0.5 text-[9px] font-bold tracking-widest uppercase"
                                  >
                                    {{ screen.status }}
                                  </app-badge>
                                </div>
                                <div class="flex flex-wrap items-center gap-1.5 mt-2">
                                  @for (module of screen.modules; track module.id) {
                                    <span class="inline-flex items-center gap-1 rounded-md bg-secondary/50 border border-border/50 px-2 py-0.5 text-[11px] text-muted-foreground">
                                      <lucide-icon [img]="LayersIcon" class="h-3 w-3" />
                                      {{ module.name }}
                                      <span class="font-mono text-[9px] opacity-60">{{ module.code }}</span>
                                    </span>
                                  }
                                  @if (screen.modules.length === 0) {
                                    <span class="text-xs text-muted-foreground italic">No modules linked</span>
                                  }
                                </div>
                              </div>
                            </div>
                            <div class="flex items-center gap-1 shrink-0">
                              <app-button
                                variant="ghost"
                                size="icon"
                                class="h-8 w-8 text-muted-foreground hover:bg-sidebar-accent/10 hover:text-sidebar-accent opacity-0 group-hover:opacity-100 transition-all rounded-lg"
                                (click)="startEdit(screen)"
                                title="Edit screen"
                              >
                                <lucide-icon [img]="PencilIcon" class="h-4 w-4" />
                              </app-button>
                              <app-button
                                variant="ghost"
                                size="icon"
                                class="h-8 w-8 text-destructive/70 hover:bg-destructive/10 hover:text-destructive opacity-0 group-hover:opacity-100 transition-all rounded-lg"
                                (click)="deleteScreen(screen)"
                                title="Delete screen"
                              >
                                <lucide-icon [img]="TrashIcon" class="h-4 w-4" />
                              </app-button>
                            </div>
                          </div>
                        </div>
                      }
                      @if (filteredScreens().length === 0) {
                        <p class="text-sm text-muted-foreground text-center py-8">
                          {{ searchTerm() || statusFilter() ? 'No screens match your filters.' : 'No screens configured yet. Create the first one.' }}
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
                      <span>{{ editingId() ? 'Edit Screen' : 'Add New Screen' }}</span>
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
                      <label class="text-sm font-medium">Screen Name</label>
                      <app-input
                        formControlName="name"
                        placeholder="e.g. User Management"
                        class="block w-full"
                      />
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      <div class="space-y-2">
                        <label class="text-sm font-medium">Code</label>
                        <app-input
                          formControlName="code"
                          placeholder="e.g. USER-MGMT"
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

                    <div class="space-y-3">
                      <div class="flex items-center justify-between">
                        <label class="text-sm font-medium">Modules</label>
                        <app-badge variant="secondary" class="rounded-lg">{{ modulesArray.length }} linked</app-badge>
                      </div>
                      <p class="text-xs text-muted-foreground">
                        Every screen needs at least one module. A module name and code must be unique.
                      </p>

                      <div formArrayName="modules" class="space-y-3">
                        @for (group of modulesArray.controls; track $index; let i = $index) {
                          <div [formGroupName]="i" class="rounded-xl border border-border/50 bg-secondary/20 p-3 space-y-3">
                            <div class="flex items-center justify-between">
                              <span class="text-[10px] font-bold uppercase tracking-widest text-muted-foreground">
                                Module {{ i + 1 }}
                              </span>
                              @if (modulesArray.length > 1) {
                                <app-button
                                  type="button"
                                  variant="ghost"
                                  size="icon"
                                  class="h-7 w-7 text-destructive/70 hover:bg-destructive/10 hover:text-destructive rounded-lg"
                                  (click)="removeModule(i)"
                                  title="Remove module"
                                >
                                  <lucide-icon [img]="TrashIcon" class="h-3.5 w-3.5" />
                                </app-button>
                              }
                            </div>
                            <app-input formControlName="name" placeholder="Module name" class="block w-full" />
                            @if (isControlInvalid(i, 'name')) {
                              <p class="text-xs text-destructive">Module name is required.</p>
                            }
                            <div class="grid grid-cols-2 gap-3">
                              <app-input formControlName="code" placeholder="Code" class="block w-full" />
                              <select
                                formControlName="status"
                                class="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                              >
                                @for (status of statuses; track status) {
                                  <option [value]="status">{{ status }}</option>
                                }
                              </select>
                            </div>
                            @if (isControlInvalid(i, 'code')) {
                              <p class="text-xs text-destructive">Module code is required.</p>
                            }
                          </div>
                        }
                      </div>

                      <app-button type="button" variant="outline" class="w-full" (click)="addModule()">
                        <lucide-icon [img]="PlusIcon" class="mr-2 h-4 w-4" />
                        Add Module
                      </app-button>
                    </div>

                    <div class="flex gap-3 pt-2">
                      @if (editingId()) {
                        <app-button type="button" variant="outline" class="flex-1" (click)="cancelEdit()">
                          Cancel
                        </app-button>
                      }
                      <app-button type="submit" variant="default" class="flex-1" [loading]="submitting()">
                        {{ editingId() ? 'Update Screen' : 'Create Screen' }}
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
export class ScreensComponent implements OnInit {
  private screenService = inject(ScreenService);
  private fb = inject(FormBuilder);
  sidebarService = inject(SidebarService);

  MonitorIcon = Monitor;
  LayersIcon = Layers;
  SearchIcon = Search;
  PlusIcon = Plus;
  TrashIcon = Trash2;
  PencilIcon = Pencil;

  statuses = STATUSES;

  screens = signal<ScreenResponse[]>([]);
  loading = signal(true);
  submitting = signal(false);
  formError = signal<string | null>(null);
  searchTerm = signal('');
  statusFilter = signal<Status | ''>('');
  editingId = signal<number | null>(null);

  private modulesSnapshot = '';

  form: FormGroup = this.fb.group({
    name: ['', [Validators.required]],
    code: ['', [Validators.required]],
    status: ['ACTIVE', [Validators.required]],
    modules: this.fb.array([])
  });

  totalCount = computed(() => this.screens().length);

  activeCount = computed(() => this.screens().filter(screen => screen.status === 'ACTIVE').length);

  moduleCount = computed(() =>
    this.screens().reduce((total, screen) => total + screen.modules.length, 0)
  );

  filteredScreens = computed(() => {
    const term = this.searchTerm().trim().toLowerCase();
    const status = this.statusFilter();
    return this.screens().filter(screen => {
      const matchesStatus = !status || screen.status === status;
      const matchesTerm = !term
        || screen.name.toLowerCase().includes(term)
        || screen.code.toLowerCase().includes(term)
        || screen.modules.some(module =>
          module.name.toLowerCase().includes(term) || module.code.toLowerCase().includes(term));
      return matchesStatus && matchesTerm;
    });
  });

  get modulesArray(): FormArray {
    return this.form.get('modules') as FormArray;
  }

  ngOnInit() {
    this.resetToCreate();
    this.fetchScreens();
  }

  fetchScreens() {
    this.loading.set(true);
    this.screenService.getAll().subscribe({
      next: (screens) => {
        this.screens.set(screens ?? []);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.formError.set('Unable to load screens. Please check that the backend is running.');
      }
    });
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

  isControlInvalid(index: number, controlName: string): boolean {
    const control = this.modulesArray.at(index).get(controlName);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  addModule() {
    this.modulesArray.push(this.createModuleGroup());
  }

  removeModule(index: number) {
    this.modulesArray.removeAt(index);
  }

  startEdit(screen: ScreenResponse) {
    this.editingId.set(screen.id);
    this.formError.set(null);
    this.form.patchValue({
      name: screen.name,
      code: screen.code,
      status: screen.status
    });
    this.modulesArray.clear();
    screen.modules.forEach(module => {
      this.modulesArray.push(this.createModuleGroup(module.name, module.code, module.status));
    });
    if (this.modulesArray.length === 0) {
      this.modulesArray.push(this.createModuleGroup());
    }
    this.modulesSnapshot = JSON.stringify(this.collectModules());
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
    const modules = this.collectModules();

    if (!name || !code) {
      return;
    }
    if (modules.some(module => !module.name || !module.code)) {
      this.formError.set('Every module needs both a name and a code.');
      return;
    }
    if (modules.length === 0) {
      this.formError.set('A screen must have at least one module.');
      return;
    }

    this.submitting.set(true);
    const editingId = this.editingId();

    if (editingId !== null) {
      const modulesChanged = JSON.stringify(modules) !== this.modulesSnapshot;
      this.screenService.update(editingId, {
        name,
        code,
        status,
        ...(modulesChanged ? { modules } : {})
      }).subscribe({
        next: () => {
          this.submitting.set(false);
          this.cancelEdit();
          this.fetchScreens();
        },
        error: (err) => this.handleError(err)
      });
      return;
    }

    this.screenService.create({ name, code, status, modules }).subscribe({
      next: () => {
        this.submitting.set(false);
        this.cancelEdit();
        this.fetchScreens();
      },
      error: (err) => this.handleError(err)
    });
  }

  deleteScreen(screen: ScreenResponse) {
    if (!confirm(`Delete the "${screen.name}" screen?`)) {
      return;
    }
    this.screenService.delete(screen.id).subscribe({
      next: () => {
        if (this.editingId() === screen.id) {
          this.cancelEdit();
        }
        this.fetchScreens();
      },
      error: (err) => {
        this.formError.set(this.errorMessage(err));
      }
    });
  }

  private resetToCreate() {
    this.formError.set(null);
    this.form.reset({ name: '', code: '', status: 'ACTIVE' });
    this.modulesArray.clear();
    this.modulesArray.push(this.createModuleGroup());
    this.modulesSnapshot = '';
    this.form.markAsPristine();
    this.form.markAsUntouched();
  }

  private createModuleGroup(name = '', code = '', status: Status = 'ACTIVE'): FormGroup {
    return this.fb.group({
      name: [name, [Validators.required]],
      code: [code, [Validators.required]],
      status: [status]
    });
  }

  private collectModules(): ScreenModuleRequest[] {
    return this.modulesArray.controls.map(control => ({
      name: String(control.get('name')?.value ?? '').trim(),
      code: String(control.get('code')?.value ?? '').trim().toUpperCase(),
      status: control.get('status')?.value as Status
    }));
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

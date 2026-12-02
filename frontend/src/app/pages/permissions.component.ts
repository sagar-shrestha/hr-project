import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { forkJoin } from 'rxjs';
import { SidebarService } from '../core/services/sidebar.service';
import {
  PermissionService,
  PermissionResponse
} from '../core/services/permission.service';
import { ModuleService, ModuleResponse } from '../core/services/module.service';
import { PrivilegeService, PrivilegeResponse } from '../core/services/privilege.service';
import { EndpointService, EndpointResponse } from '../core/services/endpoint.service';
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
  ShieldCheck,
  Key,
  Layers,
  Search,
  Plus,
  Trash2,
  Pencil,
  Info,
  Link2
} from 'lucide-angular';

const ALLOWED_METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'HEAD', 'OPTIONS'];

@Component({
  selector: 'app-permissions',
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
            <h1 class="text-3xl md:text-4xl font-display font-bold tracking-tight">Permissions</h1>
            <p class="text-muted-foreground mt-2 flex items-center gap-2">
              <lucide-icon [img]="ShieldCheckIcon" class="h-4 w-4 text-sidebar-accent" />
              Named permissions built from module + privilege mappings, optionally bound to API endpoints
            </p>
          </div>

          <!-- Summary -->
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-primary/10 flex items-center justify-center text-primary">
                  <lucide-icon [img]="ShieldCheckIcon" class="h-5 w-5" />
                </div>
                <div>
                  <p class="text-2xl font-display font-bold leading-none">{{ totalCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Total Permissions</p>
                </div>
              </app-card-content>
            </app-card>
            <app-card class="border-border/50 shadow-soft">
              <app-card-content class="p-5 flex items-center gap-4">
                <div class="h-11 w-11 rounded-xl bg-emerald-500/10 flex items-center justify-center text-emerald-600">
                  <lucide-icon [img]="KeyIcon" class="h-5 w-5" />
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
                  <p class="text-2xl font-display font-bold leading-none">{{ mappingCount() }}</p>
                  <p class="text-xs text-muted-foreground mt-1 uppercase tracking-wider">Module &#8594; Privilege Mappings</p>
                </div>
              </app-card-content>
            </app-card>
          </div>

          <!-- Setup hints -->
          @if (modules().length === 0 || privileges().length === 0) {
            <div class="rounded-xl border border-amber-500/30 bg-amber-500/5 px-4 py-3 text-sm">
              <div class="flex items-start gap-2">
                <lucide-icon [img]="InfoIcon" class="h-4 w-4 mt-0.5 text-amber-600 shrink-0" />
                <div class="space-y-1 text-amber-800 dark:text-amber-300">
                  @if (modules().length === 0) {
                    <p>No modules exist yet. Create modules from the <a routerLink="/screens" class="underline font-medium">Screens</a> page first.</p>
                  }
                  @if (privileges().length === 0) {
                    <p>No privileges exist yet. Create one in the form on the right, then link it to a module.</p>
                  }
                </div>
              </div>
            </div>
          }

          <div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
            <!-- Permission registry -->
            <div class="lg:col-span-2 space-y-6">
              <app-card class="border-border/50 shadow-soft">
                <app-card-header>
                  <app-card-title>
                    <div class="flex items-center justify-between">
                      <div class="flex items-center gap-2">
                        <lucide-icon [img]="ShieldCheckIcon" class="h-5 w-5 text-primary" />
                        <span>Permission Registry</span>
                      </div>
                      <app-badge variant="secondary" class="rounded-lg">{{ filteredPermissions().length }} Shown</app-badge>
                    </div>
                  </app-card-title>
                </app-card-header>
                <app-card-content class="space-y-4">
                  <div class="flex flex-col sm:flex-row gap-3">
                    <div class="relative flex-1">
                      <lucide-icon [img]="SearchIcon" class="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground pointer-events-none" />
                      <input
                        type="text"
                        placeholder="Search permissions, modules or privileges..."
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
                      @for (permission of filteredPermissions(); track permission.id) {
                        <div class="py-4 group">
                          <div class="flex items-start justify-between gap-4">
                            <div class="flex items-start gap-4 min-w-0">
                              <div class="h-10 w-10 rounded-xl bg-primary/10 flex items-center justify-center text-primary shrink-0">
                                <lucide-icon [img]="ShieldCheckIcon" class="h-5 w-5" />
                              </div>
                              <div class="min-w-0">
                                <div class="flex items-center gap-2 flex-wrap">
                                  <p class="font-semibold text-sm">{{ permission.name }}</p>
                                  <app-badge variant="outline" class="font-mono text-[10px] tracking-wider uppercase rounded-md">
                                    {{ permission.code }}
                                  </app-badge>
                                  <app-badge
                                    [variant]="statusVariant(permission.status)"
                                    class="rounded-lg px-2.5 py-0.5 text-[9px] font-bold tracking-widest uppercase"
                                  >
                                    {{ permission.status }}
                                  </app-badge>
                                </div>

                                <div class="mt-2 space-y-1.5">
                                  @for (mapping of permission.modulePrivileges; track mapping.moduleId + ':' + mapping.privilegeId) {
                                    <div class="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                                      <span class="inline-flex items-center gap-1 rounded-md bg-secondary/50 border border-border/50 px-2 py-0.5">
                                        <lucide-icon [img]="LayersIcon" class="h-3 w-3" />
                                        {{ mapping.moduleName }}
                                        <span class="font-mono text-[9px] opacity-60">{{ mapping.moduleCode }}</span>
                                      </span>
                                      <span class="text-muted-foreground/50">&#8594;</span>
                                      <span class="inline-flex items-center gap-1 rounded-md bg-primary/5 border border-primary/20 px-2 py-0.5 text-primary">
                                        <lucide-icon [img]="KeyIcon" class="h-3 w-3" />
                                        {{ mapping.privilegeName }}
                                        <span class="font-mono text-[9px] opacity-60">{{ mapping.privilegeCode }}</span>
                                      </span>
                                      @if (mapping.endpoints) {
                                        <app-badge variant="secondary" class="rounded-md text-[9px]">
                                          {{ endpointCount(mapping.endpoints) }} endpoint(s)
                                        </app-badge>
                                      }
                                    </div>
                                  }
                                  @if (permission.modulePrivileges.length === 0) {
                                    <span class="text-xs text-muted-foreground italic">No module-privilege mappings</span>
                                  }
                                </div>
                              </div>
                            </div>
                            <div class="flex items-center gap-1 shrink-0">
                              <app-button
                                variant="ghost"
                                size="icon"
                                class="h-8 w-8 text-muted-foreground hover:bg-sidebar-accent/10 hover:text-sidebar-accent opacity-0 group-hover:opacity-100 transition-all rounded-lg"
                                (click)="startEdit(permission)"
                                title="Edit permission"
                              >
                                <lucide-icon [img]="PencilIcon" class="h-4 w-4" />
                              </app-button>
                              <app-button
                                variant="ghost"
                                size="icon"
                                class="h-8 w-8 text-destructive/70 hover:bg-destructive/10 hover:text-destructive opacity-0 group-hover:opacity-100 transition-all rounded-lg"
                                (click)="deletePermission(permission)"
                                title="Delete permission"
                              >
                                <lucide-icon [img]="TrashIcon" class="h-4 w-4" />
                              </app-button>
                            </div>
                          </div>
                        </div>
                      }
                      @if (filteredPermissions().length === 0) {
                        <p class="text-sm text-muted-foreground text-center py-8">
                          {{ searchTerm() || statusFilter() ? 'No permissions match your filters.' : 'No permissions configured yet. Create the first one.' }}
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
                      <span>{{ editingId() ? 'Edit Permission' : 'Add New Permission' }}</span>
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
                      <label class="text-sm font-medium">Permission Name</label>
                      <app-input
                        formControlName="name"
                        placeholder="e.g. View Employee"
                        class="block w-full"
                      />
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      <div class="space-y-2">
                        <label class="text-sm font-medium">Code</label>
                        <app-input
                          formControlName="code"
                          placeholder="e.g. EMPLOYEE_VIEW"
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
                        <label class="text-sm font-medium">Module &#8594; Privilege</label>
                        <app-badge variant="secondary" class="rounded-lg">{{ mappingsArray.length }} mapping(s)</app-badge>
                      </div>
                      <p class="text-xs text-muted-foreground">
                        A permission needs at least one mapping. The privilege must already be linked to the module.
                      </p>

                      <div formArrayName="mappings" class="space-y-3">
                        @for (group of mappingsArray.controls; track $index; let i = $index) {
                          <div [formGroupName]="i" class="rounded-xl border border-border/50 bg-secondary/20 p-3 space-y-3">
                            <div class="flex items-center justify-between">
                              <span class="text-[10px] font-bold uppercase tracking-widest text-muted-foreground">
                                Mapping {{ i + 1 }}
                              </span>
                              @if (mappingsArray.length > 1) {
                                <app-button
                                  type="button"
                                  variant="ghost"
                                  size="icon"
                                  class="h-7 w-7 text-destructive/70 hover:bg-destructive/10 hover:text-destructive rounded-lg"
                                  (click)="removeMapping(i)"
                                  title="Remove mapping"
                                >
                                  <lucide-icon [img]="TrashIcon" class="h-3.5 w-3.5" />
                                </app-button>
                              }
                            </div>

                            <select
                              formControlName="moduleId"
                              (change)="onModuleChange(i)"
                              class="flex h-9 w-full rounded-md border border-input bg-background px-2.5 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                            >
                              <option value="">Select module</option>
                              @for (module of modules(); track module.id) {
                                <option [value]="module.id">{{ module.name }} ({{ module.code }})</option>
                              }
                            </select>
                            @if (isMappingInvalid(i, 'moduleId')) {
                              <p class="text-xs text-destructive">Choose a module.</p>
                            }

                            <select
                              formControlName="privilegeId"
                              [disabled]="!group.value.moduleId || moduleHasNoPrivileges(i)"
                              class="flex h-9 w-full rounded-md border border-input bg-background px-2.5 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-50"
                            >
                              <option value="">
                                {{ moduleHasNoPrivileges(i) ? 'No privileges linked to this module' : 'Select privilege' }}
                              </option>
                              @for (privilege of privilegesFor(i); track privilege.id) {
                                <option [value]="privilege.id">{{ privilege.name }} ({{ privilege.code }})</option>
                              }
                            </select>
                            @if (isMappingInvalid(i, 'privilegeId')) {
                              <p class="text-xs text-destructive">Choose a privilege.</p>
                            }

                            @if (moduleHasNoPrivileges(i)) {
                              <div class="rounded-lg border border-dashed border-amber-500/40 bg-amber-500/5 p-2.5 space-y-2">
                                <p class="text-[11px] text-amber-800 dark:text-amber-300">
                                  &#8220;{{ selectedModule(i)?.name }}&#8221; has no privileges linked yet.
                                </p>
                                @if (privileges().length > 0) {
                                  <div class="flex gap-2">
                                    <select
                                      [value]="linkSelections[i] || ''"
                                      (change)="onLinkSelection(i, $event)"
                                      class="h-8 flex-1 rounded-md border border-input bg-background px-2 text-xs focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                                    >
                                      <option value="">Select privilege to link</option>
                                      @for (privilege of privileges(); track privilege.id) {
                                        <option [value]="privilege.id">{{ privilege.name }} ({{ privilege.code }})</option>
                                      }
                                    </select>
                                    <app-button
                                      type="button"
                                      variant="outline"
                                      size="sm"
                                      class="h-8"
                                      [loading]="linking()"
                                      (click)="linkPrivilege(i)"
                                    >
                                      <lucide-icon [img]="LinkIcon" class="mr-1 h-3.5 w-3.5" />
                                      Link
                                    </app-button>
                                  </div>
                                } @else {
                                  <p class="text-[11px] text-muted-foreground">No privileges exist yet.</p>
                                }
                              </div>
                            }

                            <div class="space-y-1">
                              <label class="text-[11px] font-medium text-muted-foreground">Endpoints (optional)</label>
                              <input
                                type="text"
                                formControlName="endpoints"
                                list="endpoint-options"
                                maxlength="1000"
                                placeholder="GET:/api/v1/employees,POST:/api/v1/employees"
                                class="h-9 w-full rounded-md border border-input bg-background px-2.5 font-mono text-[11px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                              />
                              <p class="text-[10px] text-muted-foreground">Comma-separated METHOD:PATH list.</p>
                            </div>
                          </div>
                        }
                      </div>

                      <datalist id="endpoint-options">
                        @for (endpoint of endpoints(); track endpoint.id) {
                          <option [value]="endpoint.httpMethod + ':' + endpoint.urlPattern"></option>
                        }
                      </datalist>

                      <app-button type="button" variant="outline" class="w-full" (click)="addMapping()">
                        <lucide-icon [img]="PlusIcon" class="mr-2 h-4 w-4" />
                        Add Mapping
                      </app-button>
                    </div>

                    @if (privileges().length === 0) {
                      <div class="rounded-xl border border-amber-500/30 bg-amber-500/5 p-3 space-y-2">
                        <p class="text-xs font-medium text-amber-800 dark:text-amber-300">No privileges exist yet</p>
                        <div class="flex gap-2">
                          <input
                            type="text"
                            placeholder="Privilege name"
                            maxlength="100"
                            [value]="newPrivilegeName()"
                            (input)="onNewPrivilegeName($event)"
                            class="h-9 flex-1 rounded-md border border-input bg-background px-2.5 text-xs focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                          />
                          <input
                            type="text"
                            placeholder="CODE"
                            maxlength="20"
                            [value]="newPrivilegeCode()"
                            (input)="onNewPrivilegeCode($event)"
                            class="h-9 w-28 rounded-md border border-input bg-background px-2.5 font-mono text-xs uppercase focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                          />
                        </div>
                        <app-button
                          type="button"
                          variant="outline"
                          size="sm"
                          class="w-full"
                          [loading]="creatingPrivilege()"
                          (click)="createPrivilege()"
                        >
                          Create Privilege
                        </app-button>
                      </div>
                    }

                    <div class="flex gap-3 pt-2">
                      @if (editingId()) {
                        <app-button type="button" variant="outline" class="flex-1" (click)="cancelEdit()">
                          Cancel
                        </app-button>
                      }
                      <app-button type="submit" variant="default" class="flex-1" [loading]="submitting()">
                        {{ editingId() ? 'Update Permission' : 'Create Permission' }}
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
export class PermissionsComponent implements OnInit {
  private permissionService = inject(PermissionService);
  private moduleService = inject(ModuleService);
  private privilegeService = inject(PrivilegeService);
  private endpointService = inject(EndpointService);
  private fb = inject(FormBuilder);
  sidebarService = inject(SidebarService);

  ShieldCheckIcon = ShieldCheck;
  KeyIcon = Key;
  LayersIcon = Layers;
  SearchIcon = Search;
  PlusIcon = Plus;
  TrashIcon = Trash2;
  PencilIcon = Pencil;
  InfoIcon = Info;
  LinkIcon = Link2;

  statuses = STATUSES;
  linkSelections: string[] = [];

  permissions = signal<PermissionResponse[]>([]);
  modules = signal<ModuleResponse[]>([]);
  privileges = signal<PrivilegeResponse[]>([]);
  endpoints = signal<EndpointResponse[]>([]);

  loading = signal(true);
  submitting = signal(false);
  linking = signal(false);
  creatingPrivilege = signal(false);
  formError = signal<string | null>(null);
  searchTerm = signal('');
  statusFilter = signal<Status | ''>('');
  editingId = signal<number | null>(null);
  newPrivilegeName = signal('');
  newPrivilegeCode = signal('');

  private mappingsSnapshot = '';

  form: FormGroup = this.fb.group({
    name: ['', [Validators.required]],
    code: ['', [Validators.required]],
    status: ['ACTIVE', [Validators.required]],
    mappings: this.fb.array([])
  });

  totalCount = computed(() => this.permissions().length);

  activeCount = computed(() => this.permissions().filter(permission => permission.status === 'ACTIVE').length);

  mappingCount = computed(() =>
    this.permissions().reduce((total, permission) => total + permission.modulePrivileges.length, 0)
  );

  filteredPermissions = computed(() => {
    const term = this.searchTerm().trim().toLowerCase();
    const status = this.statusFilter();
    return this.permissions().filter(permission => {
      const matchesStatus = !status || permission.status === status;
      const matchesTerm = !term
        || permission.name.toLowerCase().includes(term)
        || permission.code.toLowerCase().includes(term)
        || permission.modulePrivileges.some(mapping =>
          mapping.moduleName.toLowerCase().includes(term)
          || mapping.moduleCode.toLowerCase().includes(term)
          || mapping.privilegeName.toLowerCase().includes(term)
          || mapping.privilegeCode.toLowerCase().includes(term));
      return matchesStatus && matchesTerm;
    });
  });

  get mappingsArray(): FormArray {
    return this.form.get('mappings') as FormArray;
  }

  ngOnInit() {
    this.resetToCreate();
    this.loadAll();
  }

  loadAll() {
    this.loading.set(true);
    forkJoin({
      permissions: this.permissionService.getAll(),
      modules: this.moduleService.getAll(),
      privileges: this.privilegeService.getAll()
    }).subscribe({
      next: ({ permissions, modules, privileges }) => {
        this.permissions.set(permissions ?? []);
        this.modules.set(modules ?? []);
        this.privileges.set(privileges ?? []);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.formError.set(this.errorMessage(err));
      }
    });

    this.endpointService.getAll().subscribe({
      next: (endpoints) => this.endpoints.set(endpoints ?? []),
      error: () => this.endpoints.set([])
    });
  }

  fetchPermissions() {
    this.permissionService.getAll().subscribe({
      next: (permissions) => this.permissions.set(permissions ?? []),
      error: (err) => this.formError.set(this.errorMessage(err))
    });
  }

  onSearch(event: Event) {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  onStatusFilter(event: Event) {
    this.statusFilter.set((event.target as HTMLSelectElement).value as Status | '');
  }

  onNewPrivilegeName(event: Event) {
    this.newPrivilegeName.set((event.target as HTMLInputElement).value);
  }

  onNewPrivilegeCode(event: Event) {
    this.newPrivilegeCode.set((event.target as HTMLInputElement).value);
  }

  onLinkSelection(index: number, event: Event) {
    const value = (event.target as HTMLSelectElement).value;
    this.linkSelections[index] = value;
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

  endpointCount(endpoints: string): number {
    return endpoints.split(',').map(token => token.trim()).filter(Boolean).length;
  }

  selectedModule(index: number): ModuleResponse | undefined {
    const moduleId = Number(this.mappingsArray.at(index).get('moduleId')?.value);
    return this.modules().find(module => module.id === moduleId);
  }

  privilegesFor(index: number): { id: number; name: string; code: string }[] {
    return this.selectedModule(index)?.privileges ?? [];
  }

  moduleHasNoPrivileges(index: number): boolean {
    const module = this.selectedModule(index);
    return !!module && module.privileges.length === 0;
  }

  isMappingInvalid(index: number, controlName: string): boolean {
    const control = this.mappingsArray.at(index).get(controlName);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  onModuleChange(index: number) {
    this.mappingsArray.at(index).get('privilegeId')?.setValue('');
    this.linkSelections[index] = '';
  }

  addMapping() {
    this.mappingsArray.push(this.createMapping());
  }

  removeMapping(index: number) {
    this.mappingsArray.removeAt(index);
  }

  linkPrivilege(index: number) {
    const module = this.selectedModule(index);
    const privilegeId = Number(this.linkSelections[index]);
    if (!module || !privilegeId) {
      return;
    }
    if (module.privileges.some(privilege => privilege.id === privilegeId)) {
      this.mappingsArray.at(index).get('privilegeId')?.setValue(String(privilegeId));
      return;
    }

    this.linking.set(true);
    this.formError.set(null);
    this.moduleService.update(module.id, {
      name: module.name,
      code: module.code,
      status: module.status,
      screensId: module.screensId,
      privilegeIds: [...module.privileges.map(privilege => privilege.id), privilegeId]
    }).subscribe({
      next: (updated) => {
        this.modules.update(list => list.map(item => item.id === updated.id ? updated : item));
        this.mappingsArray.at(index).get('privilegeId')?.setValue(String(privilegeId));
        this.linkSelections[index] = '';
        this.linking.set(false);
      },
      error: (err) => {
        this.linking.set(false);
        this.formError.set(this.errorMessage(err));
      }
    });
  }

  createPrivilege() {
    const name = this.newPrivilegeName().trim();
    const code = this.newPrivilegeCode().trim().toUpperCase();
    if (!name || !code) {
      this.formError.set('Privilege name and code are required.');
      return;
    }

    this.creatingPrivilege.set(true);
    this.formError.set(null);
    this.privilegeService.create({ name, code }).subscribe({
      next: () => {
        this.creatingPrivilege.set(false);
        this.newPrivilegeName.set('');
        this.newPrivilegeCode.set('');
        this.privilegeService.getAll().subscribe({
          next: (privileges) => this.privileges.set(privileges ?? []),
          error: (err) => this.formError.set(this.errorMessage(err))
        });
      },
      error: (err) => {
        this.creatingPrivilege.set(false);
        this.formError.set(this.errorMessage(err));
      }
    });
  }

  startEdit(permission: PermissionResponse) {
    this.editingId.set(permission.id);
    this.formError.set(null);
    this.linkSelections = [];
    this.form.patchValue({
      name: permission.name,
      code: permission.code,
      status: permission.status
    });
    this.mappingsArray.clear();
    permission.modulePrivileges.forEach(mapping => {
      this.mappingsArray.push(this.createMapping({
        moduleId: String(mapping.moduleId),
        privilegeId: String(mapping.privilegeId),
        endpoints: mapping.endpoints ?? ''
      }));
    });
    if (this.mappingsArray.length === 0) {
      this.mappingsArray.push(this.createMapping());
    }
    this.mappingsSnapshot = JSON.stringify(this.collectMappings());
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
    const mappings = this.collectMappings();

    if (!name || !code) {
      return;
    }
    if (mappings.length === 0) {
      this.formError.set('A permission must have at least one module-privilege mapping.');
      return;
    }
    if (mappings.some(mapping => !mapping.moduleId || !mapping.privilegeId)) {
      this.formError.set('Choose a module and privilege for every mapping.');
      return;
    }

    const seen = new Set<string>();
    for (const mapping of mappings) {
      const key = `${mapping.moduleId}:${mapping.privilegeId}`;
      if (seen.has(key)) {
        this.formError.set('The same module + privilege pair is used twice.');
        return;
      }
      seen.add(key);
    }

    for (const mapping of mappings) {
      const endpointError = this.validateEndpoints(mapping.endpoints);
      if (endpointError) {
        this.formError.set(endpointError);
        return;
      }
    }

    const payload = mappings.map(mapping => ({
      moduleId: mapping.moduleId,
      privilegeId: mapping.privilegeId,
      ...(mapping.endpoints ? { endpoints: mapping.endpoints } : {})
    }));

    this.submitting.set(true);
    const editingId = this.editingId();

    if (editingId !== null) {
      const mappingsChanged = JSON.stringify(this.collectMappings()) !== this.mappingsSnapshot;
      this.permissionService.update(editingId, {
        name,
        code,
        status,
        ...(mappingsChanged ? { modulePrivileges: payload } : {})
      }).subscribe({
        next: () => {
          this.submitting.set(false);
          this.cancelEdit();
          this.fetchPermissions();
        },
        error: (err) => this.handleError(err)
      });
      return;
    }

    this.permissionService.create({ name, code, status, modulePrivileges: payload }).subscribe({
      next: () => {
        this.submitting.set(false);
        this.cancelEdit();
        this.fetchPermissions();
      },
      error: (err) => this.handleError(err)
    });
  }

  deletePermission(permission: PermissionResponse) {
    if (!confirm(`Delete the "${permission.name}" permission? Its mappings are removed permanently and roles referencing it must be updated first.`)) {
      return;
    }
    this.permissionService.delete(permission.id).subscribe({
      next: () => {
        if (this.editingId() === permission.id) {
          this.cancelEdit();
        }
        this.fetchPermissions();
      },
      error: (err) => this.formError.set(this.errorMessage(err))
    });
  }

  private resetToCreate() {
    this.formError.set(null);
    this.form.reset({ name: '', code: '', status: 'ACTIVE' });
    this.mappingsArray.clear();
    this.mappingsArray.push(this.createMapping());
    this.mappingsSnapshot = '';
    this.linkSelections = [];
    this.form.markAsPristine();
    this.form.markAsUntouched();
  }

  private createMapping(values?: { moduleId?: string; privilegeId?: string; endpoints?: string }): FormGroup {
    return this.fb.group({
      moduleId: [values?.moduleId ?? '', [Validators.required]],
      privilegeId: [values?.privilegeId ?? '', [Validators.required]],
      endpoints: [values?.endpoints ?? '']
    });
  }

  private collectMappings(): { moduleId: number; privilegeId: number; endpoints: string | null }[] {
    return this.mappingsArray.controls.map(control => ({
      moduleId: Number(control.get('moduleId')?.value) || 0,
      privilegeId: Number(control.get('privilegeId')?.value) || 0,
      endpoints: this.normalizeEndpoints(String(control.get('endpoints')?.value ?? ''))
    }));
  }

  private normalizeEndpoints(raw: string): string | null {
    const tokens = raw.split(',').map(token => token.trim()).filter(Boolean);
    if (tokens.length === 0) {
      return null;
    }
    return tokens.map(token => {
      const separator = token.indexOf(':');
      if (separator <= 0) {
        return token;
      }
      const method = token.slice(0, separator).trim().toUpperCase();
      const path = token.slice(separator + 1).trim();
      return `${method}:${path}`;
    }).join(',');
  }

  private validateEndpoints(endpoints: string | null): string | null {
    if (!endpoints) {
      return null;
    }
    for (const token of endpoints.split(',')) {
      const separator = token.indexOf(':');
      if (separator <= 0) {
        return `Invalid endpoint "${token}". Use METHOD:PATH.`;
      }
      const method = token.slice(0, separator).trim();
      const path = token.slice(separator + 1).trim();
      if (!ALLOWED_METHODS.includes(method)) {
        return `Unsupported HTTP method "${method}" in "${token}".`;
      }
      if (!path.startsWith('/')) {
        return `Endpoint path must start with "/" in "${token}".`;
      }
    }
    return null;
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

import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map } from 'rxjs/operators';
import { Observable } from 'rxjs';
import type { Status } from '../models/status.model';

export interface ModulePrivilegeMappingResponse {
  moduleId: number;
  moduleName: string;
  moduleCode: string;
  privilegeId: number;
  privilegeName: string;
  privilegeCode: string;
  endpoints: string | null;
}

export interface PermissionResponse {
  id: number;
  name: string;
  code: string;
  status: Status;
  modulePrivileges: ModulePrivilegeMappingResponse[];
}

export interface ModulePrivilegeMappingRequest {
  moduleId: number;
  privilegeId: number;
  endpoints?: string;
}

export interface CreatePermissionRequest {
  name: string;
  code: string;
  status?: Status;
  modulePrivileges: ModulePrivilegeMappingRequest[];
}

/**
 * `modulePrivileges` is optional on update: omit it to keep the current
 * mappings, send it to replace them (an empty list is rejected).
 */
export interface UpdatePermissionRequest {
  name: string;
  code: string;
  status?: Status;
  modulePrivileges?: ModulePrivilegeMappingRequest[];
}

@Injectable({
  providedIn: 'root'
})
export class PermissionService {
  private http = inject(HttpClient);
  private readonly API_URL = '/api/v1/permissions';

  getAll(): Observable<PermissionResponse[]> {
    return this.http.get<any>(this.API_URL).pipe(map(r => r.data));
  }

  getById(id: number): Observable<PermissionResponse> {
    return this.http.get<any>(`${this.API_URL}/${id}`).pipe(map(r => r.data));
  }

  create(request: CreatePermissionRequest): Observable<PermissionResponse> {
    return this.http.post<any>(this.API_URL, request).pipe(map(r => r.data));
  }

  update(id: number, request: UpdatePermissionRequest): Observable<PermissionResponse> {
    return this.http.put<any>(`${this.API_URL}/${id}`, request).pipe(map(r => r.data));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<any>(`${this.API_URL}/${id}`).pipe(map(() => undefined));
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map } from 'rxjs/operators';
import { Observable } from 'rxjs';
import type { Status } from '../models/status.model';

export interface ModulePrivilegeSummary {
  id: number;
  name: string;
  code: string;
  status: Status;
}

export interface ModuleResponse {
  id: number;
  name: string;
  code: string;
  status: Status;
  screensId: number | null;
  privileges: ModulePrivilegeSummary[];
}

export interface UpdateModuleRequest {
  name: string;
  code: string;
  status?: Status;
  screensId?: number | null;
  privilegeIds?: number[];
}

@Injectable({
  providedIn: 'root'
})
export class ModuleService {
  private http = inject(HttpClient);
  private readonly API_URL = '/api/v1/modules';

  getAll(): Observable<ModuleResponse[]> {
    return this.http.get<any>(this.API_URL).pipe(map(r => r.data));
  }

  update(id: number, request: UpdateModuleRequest): Observable<ModuleResponse> {
    return this.http.put<any>(`${this.API_URL}/${id}`, request).pipe(map(r => r.data));
  }
}

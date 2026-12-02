import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map } from 'rxjs/operators';
import { Observable } from 'rxjs';
import type { Status } from '../models/status.model';

export type { Status };

export interface PrivilegeSummary {
  id: number;
  name: string;
  code: string;
  status: Status;
}

export interface ScreenModule {
  id: number;
  name: string;
  code: string;
  status: Status;
  screensId: number | null;
  privileges: PrivilegeSummary[];
}

export interface ScreenResponse {
  id: number;
  name: string;
  code: string;
  status: Status;
  modules: ScreenModule[];
}

/**
 * A module is created together with its screen. The backend requires at least
 * one module on create and treats an explicit empty list as invalid on update.
 */
export interface ScreenModuleRequest {
  name: string;
  code: string;
  status?: Status;
}

export interface CreateScreenRequest {
  name: string;
  code: string;
  status?: Status;
  modules: ScreenModuleRequest[];
}

/**
 * `modules` is optional on update: omit it to keep the current module links,
 * send it to replace them.
 */
export interface UpdateScreenRequest {
  name: string;
  code: string;
  status?: Status;
  modules?: ScreenModuleRequest[];
}

@Injectable({
  providedIn: 'root'
})
export class ScreenService {
  private http = inject(HttpClient);
  private readonly API_URL = '/api/v1/screens';

  getAll(): Observable<ScreenResponse[]> {
    return this.http.get<any>(this.API_URL).pipe(map(r => r.data));
  }

  getById(id: number): Observable<ScreenResponse> {
    return this.http.get<any>(`${this.API_URL}/${id}`).pipe(map(r => r.data));
  }

  create(request: CreateScreenRequest): Observable<ScreenResponse> {
    return this.http.post<any>(this.API_URL, request).pipe(map(r => r.data));
  }

  update(id: number, request: UpdateScreenRequest): Observable<ScreenResponse> {
    return this.http.put<any>(`${this.API_URL}/${id}`, request).pipe(map(r => r.data));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<any>(`${this.API_URL}/${id}`).pipe(map(() => undefined));
  }
}

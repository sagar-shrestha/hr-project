import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map } from 'rxjs/operators';
import { Observable } from 'rxjs';
import type { Status } from '../models/status.model';

export interface PrivilegeResponse {
  id: number;
  name: string;
  code: string;
  status: Status;
}

export interface CreatePrivilegeRequest {
  name: string;
  code: string;
  status?: Status;
}

/**
 * `status` is always sent by the UI: the backend writes it straight into a
 * NOT NULL column on update.
 */
export interface UpdatePrivilegeRequest {
  name: string;
  code: string;
  status: Status;
}

@Injectable({
  providedIn: 'root'
})
export class PrivilegeService {
  private http = inject(HttpClient);
  private readonly API_URL = '/api/v1/privileges';

  getAll(): Observable<PrivilegeResponse[]> {
    return this.http.get<any>(this.API_URL).pipe(map(r => r.data));
  }

  getById(id: number): Observable<PrivilegeResponse> {
    return this.http.get<any>(`${this.API_URL}/${id}`).pipe(map(r => r.data));
  }

  create(request: CreatePrivilegeRequest): Observable<PrivilegeResponse> {
    return this.http.post<any>(this.API_URL, request).pipe(map(r => r.data));
  }

  update(id: number, request: UpdatePrivilegeRequest): Observable<PrivilegeResponse> {
    return this.http.put<any>(`${this.API_URL}/${id}`, request).pipe(map(r => r.data));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<any>(`${this.API_URL}/${id}`).pipe(map(() => undefined));
  }
}

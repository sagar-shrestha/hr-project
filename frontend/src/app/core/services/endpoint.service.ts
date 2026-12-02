import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map } from 'rxjs/operators';
import { Observable } from 'rxjs';
import type { Status } from '../models/status.model';

export interface EndpointResponse {
  id: number;
  name: string;
  code: string;
  urlPattern: string;
  httpMethod: string;
  status: Status;
}

@Injectable({
  providedIn: 'root'
})
export class EndpointService {
  private http = inject(HttpClient);
  private readonly API_URL = '/api/v1/endpoints';

  getAll(): Observable<EndpointResponse[]> {
    return this.http.get<any>(this.API_URL).pipe(map(r => r.data));
  }
}

import {HttpClient, HttpParams} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {ClientAppointmentRequest, ClientProfile, PagedResult, AdminAppointment, TherapistOption} from '../models/client-portal';

@Injectable({providedIn: 'root'})
export class ClientPortalService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiURL}/api/v1/client`;

  getProfile(): Observable<ClientProfile> {
    return this.http.get<ClientProfile>(`${this.baseUrl}/profile`);
  }

  updateProfile(profile: ClientProfile): Observable<ClientProfile> {
    return this.http.put<ClientProfile>(`${this.baseUrl}/profile`, profile);
  }

  getAppointments(period: 'PAST' | 'FUTURE', page: number, size: number): Observable<PagedResult<AdminAppointment>> {
    return this.http.get<PagedResult<AdminAppointment>>(`${this.baseUrl}/appointments`, {params: {period, page, size}});
  }

  getEligibleTherapists(serviceCodes: string[], startDateTime: string, endDateTime: string): Observable<TherapistOption[]> {
    let params = new HttpParams().set('startDateTime', startDateTime).set('endDateTime', endDateTime);
    serviceCodes.forEach(code => params = params.append('serviceCodes', code));
    return this.http.get<TherapistOption[]>(`${this.baseUrl}/appointments/eligible-therapists`, {params});
  }

  requestAppointment(request: ClientAppointmentRequest): Observable<AdminAppointment> {
    return this.http.post<AdminAppointment>(`${this.baseUrl}/appointments/request`, request);
  }

  updateAppointment(id: string, request: ClientAppointmentRequest): Observable<AdminAppointment> {
    return this.http.put<AdminAppointment>(`${this.baseUrl}/appointments/${encodeURIComponent(id)}`, request);
  }

  cancelAppointment(id: string): Observable<AdminAppointment> {
    return this.http.put<AdminAppointment>(`${this.baseUrl}/appointments/${encodeURIComponent(id)}/cancel`, {});
  }
}

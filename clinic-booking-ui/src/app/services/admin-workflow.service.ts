import {HttpClient, HttpParams} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {
  AdminAppointment,
  ClientAdminView,
  TimeslotAdminView,
  CreateAppointmentRequest,
  PagedResult,
  TherapistOption,
  UpdateAdminTimeslotRequest,
} from '../models/admin-workflow';

const API_URL = environment.apiURL;

@Injectable({providedIn: 'root'})
export class AdminWorkflowService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/api/v1/admin`;

  getAppointments(status: string, page: number, size: number): Observable<PagedResult<AdminAppointment>> {
    return this.http.get<PagedResult<AdminAppointment>>(`${this.baseUrl}/appointments`, {
      params: {status, page, size},
    });
  }

  getTimeslots(status: string, page: number, size: number): Observable<PagedResult<TimeslotAdminView>> {
    return this.http.get<PagedResult<TimeslotAdminView>>(`${this.baseUrl}/timeslots`, {
      params: {status, page, size},
    });
  }

  searchClients(firstName: string, lastName: string, phone: string, page: number, size: number): Observable<PagedResult<ClientAdminView>> {
    return this.http.get<PagedResult<ClientAdminView>>(`${this.baseUrl}/clients`, {
      params: {firstName, lastName, phone, page, size},
    });
  }

  getClientAppointments(client: ClientAdminView, period: 'FUTURE' | 'PAST', page: number, size: number): Observable<PagedResult<AdminAppointment>> {
    return this.http.get<PagedResult<AdminAppointment>>(`${this.baseUrl}/clients/appointments`, {
      params: {email: client.emailAddress ?? '', phone: client.phoneAddress ?? '', name: `${client.firstName} ${client.lastName}`.trim(), period, page, size},
    });
  }

  getEligibleTherapists(
    serviceCodes: string[], startDateTime: string, endDateTime: string,
  ): Observable<TherapistOption[]> {
    let params = new HttpParams().set('startDateTime', startDateTime).set('endDateTime', endDateTime);
    serviceCodes.forEach(code => params = params.append('serviceCodes', code));
    return this.http.get<TherapistOption[]>(`${this.baseUrl}/appointments/eligible-therapists`, {params});
  }

  assignAppointment(id: string, therapistSubject: string): Observable<AdminAppointment> {
    return this.http.put<AdminAppointment>(`${this.baseUrl}/appointments/${id}/assignment`, {therapistSubject});
  }

  createAppointment(request: CreateAppointmentRequest): Observable<AdminAppointment> {
    return this.http.post<AdminAppointment>(`${this.baseUrl}/appointments`, request);
  }

  updateAppointmentStatus(id: string, status: 'COMPLETED' | 'UNATTENDED'): Observable<AdminAppointment> {
    return this.http.put<AdminAppointment>(`${this.baseUrl}/appointments/${id}/status`, {status});
  }

  decideTimeslot(id: string, decision: 'ACCEPTED' | 'REJECTED', serviceCodes?: string[]): Observable<TimeslotAdminView> {
    return this.http.put<TimeslotAdminView>(`${this.baseUrl}/timeslots/${id}/decision`, {decision, serviceCodes});
  }

  updateTimeslot(id: string, changes: UpdateAdminTimeslotRequest): Observable<TimeslotAdminView> {
    return this.http.put<TimeslotAdminView>(`${this.baseUrl}/timeslots/${id}`, changes);
  }
}

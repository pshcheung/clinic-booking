import {HttpClient, HttpParams} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {ManagerBusinessReport, ManagerClient, ManagerEmployee, ManagerEmployeePage, ManagerEmployeeUpdate} from '../models/manager';

@Injectable({providedIn: 'root'})
export class ManagerService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiURL}/api/v1/manager`;

  getEmployees(firstName: string, lastName: string, page: number, size: number): Observable<ManagerEmployeePage> {
    return this.http.get<ManagerEmployeePage>(`${this.baseUrl}/employees`, {params: {firstName, lastName, page, size}});
  }
  getClients(firstName: string, lastName: string, phone: string, email: string, page: number, size: number): Observable<{content: ManagerClient[]; number: number; totalPages: number; totalElements: number; size: number}> {
    return this.http.get<{content: ManagerClient[]; number: number; totalPages: number; totalElements: number; size: number}>(`${this.baseUrl}/clients`, {params: {firstName, lastName, phone, email, page, size}});
  }
  setEmployeeAccess(id: string, enabled: boolean, comment: string): Observable<ManagerEmployee> {
    return this.http.put<ManagerEmployee>(`${this.baseUrl}/employees/${encodeURIComponent(id)}/access`, {enabled, comment});
  }
  setClientAccess(id: string, enabled: boolean, comment: string): Observable<ManagerClient> {
    return this.http.put<ManagerClient>(`${this.baseUrl}/clients/${encodeURIComponent(id)}/access`, {enabled, comment});
  }
  updateEmployee(id: string, changes: ManagerEmployeeUpdate): Observable<ManagerEmployee> {
    return this.http.put<ManagerEmployee>(`${this.baseUrl}/employees/${encodeURIComponent(id)}`, changes);
  }
  getBusinessReport(startDate: string, endDate: string): Observable<ManagerBusinessReport> {
    const params = new HttpParams().set('startDate', startDate).set('endDate', endDate);
    return this.http.get<ManagerBusinessReport>(`${this.baseUrl}/reports/business`, {params});
  }
}

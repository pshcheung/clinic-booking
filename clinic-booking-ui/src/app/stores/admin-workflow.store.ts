import {inject} from '@angular/core';
import {patchState, signalStore, withMethods, withState} from '@ngrx/signals';
import {defer, finalize, Observable} from 'rxjs';
import {AdminAppointment, ClientAdminView, TimeslotAdminView, CreateAppointmentRequest, PagedResult, TherapistOption, UpdateAdminTimeslotRequest} from '../models/admin-workflow';
import {AdminWorkflowService} from '../services/admin-workflow.service';

export const AdminWorkflowStore = signalStore(
  {providedIn: 'root'},
  withState({pendingRequests: 0}),
  withMethods((store, api = inject(AdminWorkflowService)) => {
    let pending = 0;
    const track = <T>(request: Observable<T>) => defer(() => {
      patchState(store, {pendingRequests: ++pending});
      return request.pipe(finalize(() => patchState(store, {pendingRequests: --pending})));
    });
    return {
      getAppointments: (status: string, page: number, size: number): Observable<PagedResult<AdminAppointment>> => track(api.getAppointments(status, page, size)),
      getTimeslots: (status: string, page: number, size: number): Observable<PagedResult<TimeslotAdminView>> => track(api.getTimeslots(status, page, size)),
      searchClients: (first: string, last: string, phone: string, page: number, size: number): Observable<PagedResult<ClientAdminView>> => track(api.searchClients(first, last, phone, page, size)),
      getClientAppointments: (client: ClientAdminView, period: 'FUTURE' | 'PAST', page: number, size: number): Observable<PagedResult<AdminAppointment>> => track(api.getClientAppointments(client, period, page, size)),
      getEligibleTherapists: (codes: string[], start: string, end: string): Observable<TherapistOption[]> => track(api.getEligibleTherapists(codes, start, end)),
      assignAppointment: (id: string, subject: string) => track(api.assignAppointment(id, subject)),
      createAppointment: (request: CreateAppointmentRequest) => track(api.createAppointment(request)),
      updateAppointmentStatus: (id: string, status: 'COMPLETED' | 'UNATTENDED') => track(api.updateAppointmentStatus(id, status)),
      decideTimeslot: (id: string, decision: 'ACCEPTED' | 'REJECTED', serviceCodes?: string[]) => track(api.decideTimeslot(id, decision, serviceCodes)),
      updateTimeslot: (id: string, changes: UpdateAdminTimeslotRequest) => track(api.updateTimeslot(id, changes)),
    };
  }),
);

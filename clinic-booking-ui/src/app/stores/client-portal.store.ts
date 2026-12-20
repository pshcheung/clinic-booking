import {inject} from '@angular/core';
import {patchState, signalStore, withMethods, withState} from '@ngrx/signals';
import {defer, finalize, Observable} from 'rxjs';
import {ClientAppointmentRequest, ClientProfile, PagedResult, AdminAppointment, TherapistOption} from '../models/client-portal';
import {ClientPortalService} from '../services/client-portal.service';

export const ClientPortalStore = signalStore(
  {providedIn: 'root'},
  withState({pendingRequests: 0}),
  withMethods((store, api = inject(ClientPortalService)) => {
    let pending = 0;
    const track = <T>(request: Observable<T>) => defer(() => {
      patchState(store, {pendingRequests: ++pending});
      return request.pipe(finalize(() => patchState(store, {pendingRequests: --pending})));
    });
    return {
      getProfile: () => track(api.getProfile()),
      updateProfile: (profile: ClientProfile) => track(api.updateProfile(profile)),
      getAppointments: (period: 'PAST' | 'FUTURE', page: number, size: number): Observable<PagedResult<AdminAppointment>> => track(api.getAppointments(period, page, size)),
      getEligibleTherapists: (codes: string[], start: string, end: string): Observable<TherapistOption[]> => track(api.getEligibleTherapists(codes, start, end)),
      requestAppointment: (request: ClientAppointmentRequest) => track(api.requestAppointment(request)),
      updateAppointment: (id: string, request: ClientAppointmentRequest) => track(api.updateAppointment(id, request)),
      cancelAppointment: (id: string) => track(api.cancelAppointment(id)),
    };
  }),
);

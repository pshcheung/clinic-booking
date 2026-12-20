import {inject} from '@angular/core';
import {patchState, signalStore, withMethods, withState} from '@ngrx/signals';
import {defer, finalize, Observable} from 'rxjs';
import {ManagerBusinessReport, ManagerEmployeeUpdate} from '../models/manager';
import {ManagerService} from '../services/manager.service';

export const ManagerStore = signalStore(
  {providedIn: 'root'},
  withState({pendingRequests: 0}),
  withMethods((store, api = inject(ManagerService)) => {
    let pending = 0;
    const track = <T>(request: Observable<T>) => defer(() => {
      patchState(store, {pendingRequests: ++pending});
      return request.pipe(finalize(() => patchState(store, {pendingRequests: --pending})));
    });
    return {
      getEmployees: (first: string, last: string, page: number, size: number) => track(api.getEmployees(first, last, page, size)),
      getClients: (first: string, last: string, phone: string, email: string, page: number, size: number) => track(api.getClients(first, last, phone, email, page, size)),
      setEmployeeAccess: (id: string, enabled: boolean, comment: string) => track(api.setEmployeeAccess(id, enabled, comment)),
      setClientAccess: (id: string, enabled: boolean, comment: string) => track(api.setClientAccess(id, enabled, comment)),
      updateEmployee: (id: string, changes: ManagerEmployeeUpdate) => track(api.updateEmployee(id, changes)),
      getBusinessReport: (start: string, end: string): Observable<ManagerBusinessReport> => track(api.getBusinessReport(start, end)),
    };
  }),
);

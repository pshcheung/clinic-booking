import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {TestBed} from '@angular/core/testing';
import {environment} from '../../environments/environment';
import {AdminWorkflowService} from './admin-workflow.service';

describe('AdminWorkflowService timeslot decisions', () => {
  let service: AdminWorkflowService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({providers: [provideHttpClient(), provideHttpClientTesting()]});
    service = TestBed.inject(AdminWorkflowService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('sends the selected services with approval', () => {
    service.decideTimeslot('123', 'ACCEPTED', ['B']).subscribe();
    const request = http.expectOne(`${environment.apiURL}/api/v1/admin/timeslots/123/decision`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({decision: 'ACCEPTED', serviceCodes: ['B']});
    request.flush({});
  });

  it('sends rejection without service changes', () => {
    service.decideTimeslot('123', 'REJECTED').subscribe();
    const request = http.expectOne(`${environment.apiURL}/api/v1/admin/timeslots/123/decision`);
    expect(JSON.parse(request.request.serializeBody() as string)).toEqual({decision: 'REJECTED'});
    request.flush({});
  });
});

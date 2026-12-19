import {signal} from '@angular/core';
import {TestBed} from '@angular/core/testing';
import {provideTranslateService} from '@ngx-translate/core';
import {of} from 'rxjs';
import {LanguageService} from '../../../services/language.service';
import {ApplicationDataStore} from '../../../stores/application-data.store';
import {ClientPortalStore} from '../../../stores/client-portal.store';
import {ClientDashboard} from './client-dashboard';

describe('ClientDashboard booking', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ClientDashboard],
      providers: [provideTranslateService(),
        {provide: LanguageService, useValue: {setPageTitle: vi.fn()}},
        {provide: ClientPortalStore, useValue: {getProfile: () => of({}), getAppointments: () => of({content: []})}},
        {provide: ApplicationDataStore, useValue: {applicationData: signal({availableServices: [
          {code: 'A', minimumDuration: 30}, {code: 'B', minimumDuration: 45},
        ]})}},
      ],
    }).compileComponents();
  });

  it('calculates the end time from the selected services', () => {
    const component = TestBed.createComponent(ClientDashboard).componentInstance;
    component.selectedServices.set(['A', 'B']);
    component.startDateTime.set('2026-12-20T09:00');
    expect(component.durationMinutes).toBe(75);
    expect(component.endDateTime).toBe('2026-12-20T10:15:00');
    expect(component.canFindTherapists()).toBe(true);
  });

  it('clears the selected therapist when services change', () => {
    const component = TestBed.createComponent(ClientDashboard).componentInstance;
    component.chosenTherapist.set('therapist');
    component.therapistLookupComplete.set(true);
    component.toggleService({target: {checked: true}} as unknown as Event, 'A');
    expect(component.selectedServices()).toEqual(['A']);
    expect(component.chosenTherapist()).toBe('');
    expect(component.therapistLookupComplete()).toBe(false);
  });
});

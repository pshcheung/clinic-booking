import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideTranslateService} from '@ngx-translate/core';
import {TherapistDashboard} from './therapist-dashboard';

describe('TherapistDashboard', () => {
  it('provides navigation to the calendar and availability editor', async () => {
    await TestBed.configureTestingModule({
      imports: [TherapistDashboard],
      providers: [provideRouter([]), provideTranslateService()],
    }).compileComponents();
    const fixture = TestBed.createComponent(TherapistDashboard);
    fixture.detectChanges();
    const root = fixture.nativeElement as HTMLElement;
    expect(root.querySelector('a[href="/therapist"]')).toBeTruthy();
    expect(root.querySelector('a[href="/therapist/add-timeslot"]')).toBeTruthy();
    expect(root.querySelector('router-outlet')).toBeTruthy();
  });
});

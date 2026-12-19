import {signal} from '@angular/core';
import {TestBed} from '@angular/core/testing';
import {provideTranslateService} from '@ngx-translate/core';
import {of, throwError} from 'rxjs';
import {TimeslotAdminView} from '../../../models/admin-workflow';
import {LanguageService} from '../../../services/language.service';
import {AdminWorkflowStore} from '../../../stores/admin-workflow.store';
import {ApplicationDataStore} from '../../../stores/application-data.store';
import {AdminDashboard} from './admin-dashboard';

describe('AdminDashboard timeslot review', () => {
  const slot: TimeslotAdminView = {
    id: 'slot-1', serviceCodes: ['A'], status: 'PROPOSED',
    startDateTime: '2026-12-20T09:00:00', endDateTime: '2026-12-20T10:00:00',
  };
  const api = {
    getAppointments: vi.fn(() => of({content: [], number: 0, size: 25, totalElements: 0, totalPages: 0})),
    getTimeslots: vi.fn(() => of({content: [], number: 0, size: 25, totalElements: 0, totalPages: 0})),
    decideTimeslot: vi.fn(() => of(slot)),
  };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [AdminDashboard],
      providers: [
        provideTranslateService(),
        {provide: LanguageService, useValue: {setPageTitle: vi.fn()}},
        {provide: AdminWorkflowStore, useValue: api},
        {provide: ApplicationDataStore, useValue: {applicationData: signal({
          availableServices: [{code: 'A', name: 'A'}, {code: 'B', name: 'B'}],
        })}},
      ],
    }).compileComponents();
  });

  it('submits the edited services when approving from the dialog', () => {
    const fixture = TestBed.createComponent(AdminDashboard);
    const component = fixture.componentInstance;
    component.section.set('timeslots');
    component.openTimeslot(slot);
    fixture.detectChanges();
    const boxes = fixture.nativeElement.querySelectorAll('fieldset.service-picker input') as NodeListOf<HTMLInputElement>;
    boxes[0].click();
    boxes[1].click();
    fixture.detectChanges();
    const approve = fixture.nativeElement.querySelector('.dialog-actions .primary') as HTMLButtonElement;
    approve.click();
    expect(api.decideTimeslot).toHaveBeenCalledWith('slot-1', 'ACCEPTED', ['B']);
    expect(component.selectedTimeslot()).toBeNull();
  });

  it('prevents approval without services and rejects without changing services', () => {
    const fixture = TestBed.createComponent(AdminDashboard);
    const component = fixture.componentInstance;
    component.openTimeslot(slot);
    component.timeslotEdit.update(edit => ({...edit, serviceCodes: []}));
    component.decideTimeslot(slot, 'ACCEPTED');
    expect(api.decideTimeslot).not.toHaveBeenCalled();
    component.decideTimeslot(slot, 'REJECTED');
    expect(api.decideTimeslot).toHaveBeenCalledWith('slot-1', 'REJECTED', undefined);
  });

  it('keeps the edit open if approval fails', () => {
    api.decideTimeslot.mockImplementationOnce(() => throwError(() => new Error('failed')));
    const component = TestBed.createComponent(AdminDashboard).componentInstance;
    component.openTimeslot(slot);
    component.decideTimeslot(slot, 'ACCEPTED');
    expect(component.selectedTimeslot()).toEqual(slot);
    expect(component.error()).toBe('admin.errors.decideTimeslot');
    expect(component.busyId()).toBe('');
  });
});

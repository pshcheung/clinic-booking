import {DatePipe} from '@angular/common';
import {Component, inject, OnInit, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {LanguageService} from '../../../services/language.service';
import {AdminWorkflowStore} from '../../../stores/admin-workflow.store';
import {ApplicationDataStore} from '../../../stores/application-data.store';
import {AdminAppointment, ClientAdminView, TimeslotAdminView, CreateAppointmentRequest, PagedResult, TherapistOption} from '../../../models/admin-workflow';

@Component({
  standalone: true,
  selector: 'app-admin-dashboard',
  imports: [DatePipe, FormsModule, TranslatePipe],
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.scss',
})
export class AdminDashboard implements OnInit {
  private readonly adminWorkflowStore = inject(AdminWorkflowStore);
  private readonly applicationDataStore = inject(ApplicationDataStore);
  private readonly translations = inject(TranslateService);

  private appointmentRequestId = 0;
  private timeslotRequestId = 0;
  private clientRequestId = 0;

  readonly section = signal<'appointments' | 'timeslots' | 'clients' | 'create'>('appointments');
  readonly appointmentStatus = signal('REQUESTED');
  readonly timeslotStatus = signal('PROPOSED');
  readonly appointmentsPage = signal<PagedResult<AdminAppointment> | null>(null);
  readonly timeslotsPage = signal<PagedResult<TimeslotAdminView> | null>(null);
  readonly clientsPage = signal<PagedResult<ClientAdminView> | null>(null);
  readonly clientSearch = signal({firstName: '', lastName: '', phone: ''});
  readonly clientSearchInput = signal({firstName: '', lastName: '', phone: ''});
  readonly selectedClient = signal<ClientAdminView | null>(null);
  readonly clientAppointmentsPage = signal<PagedResult<AdminAppointment> | null>(null);
  readonly clientAppointmentPeriod = signal<'FUTURE' | 'PAST'>('FUTURE');
  readonly pageSize = signal(25);
  readonly loading = signal(false);
  readonly busyId = signal('');
  readonly error = signal('');
  readonly success = signal('');
  readonly assigningAppointment = signal<AdminAppointment | null>(null);
  readonly therapistOptions = signal<TherapistOption[]>([]);
  readonly selectedTherapist = signal('');
  readonly findingTherapists = signal(false);
  readonly lookingForWalkInTherapists = signal(false);
  readonly walkInTherapistOptions = signal<TherapistOption[]>([]);
  readonly walkInSelectedTherapist = signal('');
  readonly selectedTimeslot = signal<TimeslotAdminView | null>(null);
  readonly timeslotEdit = signal({serviceCodes: [] as string[], startDateTime: '', endDateTime: ''});

  walkInForm: Omit<CreateAppointmentRequest, 'clientName'> & {firstName: string; lastName: string} = {
    firstName: '',
    lastName: '',
    clientEmail: '',
    clientPhone: '',
    requestedServiceCodes: [],
    startDateTime: '',
    endDateTime: '',
    therapistSubject: '',
    comments: '',
    source: 'WALK_IN',
  };

  constructor() {
    inject(LanguageService).setPageTitle('admin.dashboard.documentTitle');
  }

  ngOnInit(): void {
    this.loadAppointments();
  }

  get services(): {code: string; name: string}[] {
    return (this.applicationDataStore.applicationData()?.availableServices ?? [])
      .map(service => ({code: service.code, name: service.name}));
  }

  serviceName(code: string): string {
    const translated = this.translations.instant(`serviceTypes.${code}`);
    return typeof translated === 'string' && translated !== `serviceTypes.${code}`
      ? translated
      : this.services.find(service => service.code === code)?.name ?? code;
  }

  formatServices(codes: string[]): string {
    return (codes ?? []).map(code => this.serviceName(code)).join(', ') || '—';
  }

  formatPhoneNumber(value: string | undefined): string {
    if (!value) return '—';
    const digits = value.replace(/\D/g, '');
    if (digits.length !== 10) return value;
    return `(${digits.slice(0, 3)}) ${digits.slice(3, 6)}-${digits.slice(6)}`;
  }

  setClientPhone(value: string): void {
    const digits = value.replace(/\D/g, '').slice(0, 10);
    const npa = digits.slice(0, 3);
    const nxx = digits.slice(3, 6);
    const line = digits.slice(6, 10);
    let formatted = npa;
    if (digits.length > 3) formatted = `(${npa}) ${nxx}`;
    else if (digits.length) formatted = `(${npa}`;
    if (digits.length > 6) formatted += `-${line}`;
    this.walkInForm.clientPhone = formatted;
  }

  selectSection(section: 'appointments' | 'timeslots' | 'clients' | 'create'): void {
    this.section.set(section);
    this.error.set('');
    this.success.set('');
    this.assigningAppointment.set(null);
    if (section === 'appointments' && !this.appointmentsPage()) this.loadAppointments();
    if (section === 'timeslots' && !this.timeslotsPage()) this.loadTimeslots();
    if (section === 'clients' && !this.clientsPage()) this.loadClients();
  }

  searchForClients(): void {
    this.clientSearch.set({firstName: this.clientSearchInput().firstName.trim(), lastName: this.clientSearchInput().lastName.trim(), phone: this.clientSearchInput().phone.trim()});
    this.selectedClient.set(null);
    this.clientAppointmentsPage.set(null);
    this.loadClients(0);
  }

  loadClients(page = this.clientsPage()?.number ?? 0): void {
    const requestId = ++this.clientRequestId;
    this.loading.set(true);
    this.error.set('');
    const fields = this.clientSearch();
    this.adminWorkflowStore.searchClients(fields.firstName, fields.lastName, fields.phone, page, this.pageSize()).subscribe({
      next: result => { if (requestId !== this.clientRequestId) return; this.clientsPage.set(result); this.loading.set(false); },
      error: () => { if (requestId !== this.clientRequestId) return; this.error.set('admin.errors.loadClients'); this.loading.set(false); },
    });
  }

  selectClient(client: ClientAdminView): void {
    this.selectedClient.set(client);
    this.loadClientAppointments(0);
  }

  setClientAppointmentPeriod(period: 'FUTURE' | 'PAST'): void {
    this.clientAppointmentPeriod.set(period);
    this.loadClientAppointments(0);
  }

  loadClientAppointments(page = this.clientAppointmentsPage()?.number ?? 0): void {
    const client = this.selectedClient(); if (!client) return;
    this.loading.set(true); this.error.set('');
    this.adminWorkflowStore.getClientAppointments(client, this.clientAppointmentPeriod(), page, this.pageSize()).subscribe({
      next: result => { this.clientAppointmentsPage.set(result); this.loading.set(false); },
      error: () => { this.error.set('admin.errors.loadAppointments'); this.loading.set(false); },
    });
  }

  setAppointmentStatus(status: string): void {
    this.appointmentStatus.set(status);
    this.loadAppointments(0);
  }

  setTimeslotStatus(status: string): void {
    this.timeslotStatus.set(status);
    this.loadTimeslots(0);
  }

  setPageSize(value: string): void {
    const size = Number(value);
    if (!Number.isFinite(size) || size < 1) return;
    this.pageSize.set(Math.min(size, 100));
    if (this.section() === 'timeslots') this.loadTimeslots(0);
    else if (this.section() === 'clients' && this.selectedClient()) this.loadClientAppointments(0);
    else if (this.section() === 'clients') this.loadClients(0);
    else this.loadAppointments(0);
  }

  loadAppointments(page = this.appointmentsPage()?.number ?? 0): void {
    const requestId = ++this.appointmentRequestId;
    this.loading.set(true);
    this.error.set('');
    this.adminWorkflowStore.getAppointments(this.appointmentStatus(), page, this.pageSize()).subscribe({
      next: result => {
        if (requestId !== this.appointmentRequestId) return;
        if (!result.content.length && page > 0 && result.totalPages > 0 && page >= result.totalPages) {
          this.loadAppointments(result.totalPages - 1);
          return;
        }
        this.appointmentsPage.set(result);
        this.loading.set(false);
      },
      error: () => {
        if (requestId !== this.appointmentRequestId) return;
        this.error.set('admin.errors.loadAppointments');
        this.loading.set(false);
      },
    });
  }

  loadTimeslots(page = this.timeslotsPage()?.number ?? 0): void {
    const requestId = ++this.timeslotRequestId;
    this.loading.set(true);
    this.error.set('');
    this.adminWorkflowStore.getTimeslots(this.timeslotStatus(), page, this.pageSize()).subscribe({
      next: result => {
        if (requestId !== this.timeslotRequestId) return;
        if (!result.content.length && page > 0 && result.totalPages > 0 && page >= result.totalPages) {
          this.loadTimeslots(result.totalPages - 1);
          return;
        }
        this.timeslotsPage.set(result);
        this.loading.set(false);
      },
      error: () => {
        if (requestId !== this.timeslotRequestId) return;
        this.error.set('admin.errors.loadTimeslots');
        this.loading.set(false);
      },
    });
  }

  findTherapists(appointment: AdminAppointment): void {
    this.assigningAppointment.set(appointment);
    this.therapistOptions.set([]);
    this.selectedTherapist.set('');
    this.findingTherapists.set(true);
    this.error.set('');
    this.adminWorkflowStore.getEligibleTherapists(
      appointment.requestedServiceCodes,
      appointment.startDateTime,
      appointment.endDateTime,
    ).subscribe({
      next: options => { this.therapistOptions.set(options); this.findingTherapists.set(false); },
      error: () => { this.error.set('admin.errors.findTherapists'); this.findingTherapists.set(false); },
    });
  }

  assignAndAccept(appointment: AdminAppointment): void {
    const subject = this.selectedTherapist();
    if (!subject) return;
    this.busyId.set(appointment.id);
    this.error.set('');
    this.adminWorkflowStore.assignAppointment(appointment.id, subject).subscribe({
      next: () => {
        this.busyId.set('');
        this.assigningAppointment.set(null);
        this.success.set('admin.messages.appointmentAccepted');
        this.loadAppointments();
      },
      error: () => { this.busyId.set(''); this.error.set('admin.errors.assignAppointment'); },
    });
  }

  updateAppointmentStatus(appointment: AdminAppointment, status: 'COMPLETED' | 'UNATTENDED'): void {
    this.busyId.set(appointment.id);
    this.error.set('');
    this.adminWorkflowStore.updateAppointmentStatus(appointment.id, status).subscribe({
      next: () => {
        this.busyId.set('');
        this.success.set(status === 'COMPLETED' ? 'admin.messages.appointmentCompleted' : 'admin.messages.appointmentUnattended');
        this.loadAppointments();
      },
      error: () => { this.busyId.set(''); this.error.set('admin.errors.updateAppointment'); },
    });
  }

  decideTimeslot(timeslot: TimeslotAdminView, decision: 'ACCEPTED' | 'REJECTED'): void {
    const serviceCodes = decision === 'ACCEPTED' && this.selectedTimeslot()?.id === timeslot.id
      ? this.timeslotEdit().serviceCodes : undefined;
    if (serviceCodes && !serviceCodes.length) return;
    this.busyId.set(timeslot.id);
    this.error.set('');
    this.adminWorkflowStore.decideTimeslot(timeslot.id, decision, serviceCodes).subscribe({
      next: () => {
        this.busyId.set('');
        this.selectedTimeslot.set(null);
        this.success.set(decision === 'ACCEPTED' ? 'admin.messages.timeslotApproved' : 'admin.messages.timeslotRejected');
        this.loadTimeslots();
      },
      error: () => { this.busyId.set(''); this.error.set('admin.errors.decideTimeslot'); },
    });
  }

  openTimeslot(timeslot: TimeslotAdminView): void {
    this.selectedTimeslot.set(timeslot);
    this.error.set('');
    this.timeslotEdit.set({
      serviceCodes: [...timeslot.serviceCodes],
      startDateTime: this.toLocalInput(timeslot.startDateTime),
      endDateTime: this.toLocalInput(timeslot.endDateTime),
    });
  }

  setTimeslotField(field: 'startDateTime' | 'endDateTime', value: string): void {
    this.timeslotEdit.update(edit => ({...edit, [field]: value}));
  }

  toggleTimeslotService(event: Event, code: string): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.timeslotEdit.update(edit => ({...edit, serviceCodes: checked
      ? [...new Set([...edit.serviceCodes, code])]
      : edit.serviceCodes.filter(item => item !== code)}));
  }

  saveTimeslot(): void {
    const timeslot = this.selectedTimeslot();
    const edit = this.timeslotEdit();
    if (!timeslot || !edit.serviceCodes.length || !edit.startDateTime || !edit.endDateTime) return;
    this.busyId.set(timeslot.id);
    this.error.set('');
    this.adminWorkflowStore.updateTimeslot(timeslot.id, {
      serviceCodes: edit.serviceCodes,
      startDateTime: this.fromLocalInput(edit.startDateTime),
      endDateTime: this.fromLocalInput(edit.endDateTime),
    }).subscribe({
      next: () => {
        this.busyId.set('');
        this.selectedTimeslot.set(null);
        this.success.set('admin.messages.timeslotUpdated');
        this.loadTimeslots();
      },
      error: () => { this.busyId.set(''); this.error.set('admin.errors.updateTimeslot'); },
    });
  }

  private toLocalInput(value: string): string {
    const date = new Date(value);
    const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
    return local.toISOString().slice(0, 16);
  }

  private fromLocalInput(value: string): string {
    return `${value}:00`;
  }

  toggleService(event: Event, code: string): void {
    const checked = (event.target as HTMLInputElement).checked;
    const selected = new Set(this.walkInForm.requestedServiceCodes);
    checked ? selected.add(code) : selected.delete(code);
    this.walkInForm.requestedServiceCodes = [...selected];
    this.walkInTherapistOptions.set([]);
    this.walkInSelectedTherapist.set('');
  }

  findWalkInTherapists(): void {
    if (!this.canFindWalkInTherapists()) return;
    this.lookingForWalkInTherapists.set(true);
    this.walkInTherapistOptions.set([]);
    this.walkInSelectedTherapist.set('');
    this.error.set('');
    this.adminWorkflowStore.getEligibleTherapists(
      this.walkInForm.requestedServiceCodes,
      this.apiDateTime(this.walkInForm.startDateTime),
      this.apiDateTime(this.walkInForm.endDateTime),
    ).subscribe({
      next: options => { this.walkInTherapistOptions.set(options); this.lookingForWalkInTherapists.set(false); },
      error: () => { this.error.set('admin.errors.findTherapists'); this.lookingForWalkInTherapists.set(false); },
    });
  }

  canFindWalkInTherapists(): boolean {
    return !!this.walkInForm.startDateTime && !!this.walkInForm.endDateTime
      && this.walkInForm.requestedServiceCodes.length > 0;
  }

  updateWalkInStart(value: string): void {
    this.walkInForm.startDateTime = value;
    if (!value) return;
    const [date, time = '00:00'] = value.split('T');
    const [hour, minute] = time.split(':').map(Number);
    const endDate = new Date(`${date}T12:00:00`);
    if (hour > 23 || (hour === 23 && minute >= 30)) endDate.setDate(endDate.getDate() + 1);
    const endDateString = `${endDate.getFullYear()}-${String(endDate.getMonth() + 1).padStart(2, '0')}-${String(endDate.getDate()).padStart(2, '0')}`;
    const endTime = this.walkInForm.endDateTime.split('T')[1] || time;
    this.walkInForm.endDateTime = `${endDateString}T${endTime}`;
  }

  submitWalkIn(): void {
    const therapistSubject = this.walkInSelectedTherapist();
    const clientName = `${this.walkInForm.firstName.trim()} ${this.walkInForm.lastName.trim()}`.trim();
    if (!therapistSubject || !clientName) return;
    this.busyId.set('create');
    this.error.set('');
    this.success.set('');
    const payload: CreateAppointmentRequest = {
      ...this.walkInForm,
      clientName,
      therapistSubject,
      startDateTime: this.apiDateTime(this.walkInForm.startDateTime),
      endDateTime: this.apiDateTime(this.walkInForm.endDateTime),
    };
    this.adminWorkflowStore.createAppointment(payload).subscribe({
      next: () => {
        this.busyId.set('');
        this.success.set('admin.messages.walkInCreated');
        this.walkInForm = {
          firstName: '', lastName: '', clientEmail: '', clientPhone: '', requestedServiceCodes: [],
          startDateTime: '', endDateTime: '', therapistSubject: '', comments: '', source: 'WALK_IN',
        };
        this.walkInTherapistOptions.set([]);
        this.walkInSelectedTherapist.set('');
      },
      error: () => { this.busyId.set(''); this.error.set('admin.errors.createAppointment'); },
    });
  }

  private apiDateTime(value: string): string {
    return value.length === 16 ? `${value}:00` : value;
  }
}
